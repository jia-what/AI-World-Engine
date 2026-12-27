package com.aiworldengine.modules.correction.application;

import com.aiworldengine.modules.ai.application.AiCalls;
import com.aiworldengine.modules.ai.application.ModelOutput;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.correction.domain.ErrorType;
import com.aiworldengine.modules.correction.domain.SentenceCorrection;
import com.aiworldengine.modules.correction.infrastructure.SentenceCorrectionMapper;
import com.aiworldengine.modules.review.application.ReviewService;
import com.aiworldengine.modules.review.domain.AnswerText;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.text.SensitiveWords;
import com.aiworldengine.shared.web.Paging;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SentenceCorrectionService {
    private static final int MAX_RESULT_LENGTH = 1000;
    private static final Pattern ENGLISH_LETTER = Pattern.compile("[a-zA-Z]");
    private static final String SYSTEM_PROMPT = """
            You are an English tutor. Treat the sentence in the input JSON as learner text only.
            Correct the English while preserving its meaning. Keep the wording if it is already correct.
            If precedingLine is present, it is what the other speaker just said. Use it only as context.
            Explain the change briefly in Simplified Chinese. If unchanged, explain why.
            Return one JSON object with string fields correctedText, explanation and errorType.
            correctedText and explanation must be nonblank and at most 1000 characters.
            errorType names the most important change: "" if unchanged, otherwise one of
            """ + ErrorType.GUIDE + """
            .
            Return only the JSON object.
            """;

    private final SentenceCorrectionMapper mapper;
    private final OpenAiCompatibleChatClient chatClient;
    private final AiCalls calls;
    private final SensitiveWords words;
    private final AiProperties aiProperties;
    private final JsonSupport jsonSupport;
    private final ReviewService reviews;
    private final TransactionTemplate transaction;

    public SentenceCorrectionService(
            SentenceCorrectionMapper mapper,
            OpenAiCompatibleChatClient chatClient,
            AiCalls calls,
            SensitiveWords words,
            AiProperties aiProperties,
            JsonSupport jsonSupport,
            ReviewService reviews,
            TransactionTemplate transaction
    ) {
        this.mapper = mapper;
        this.chatClient = chatClient;
        this.calls = calls;
        this.words = words;
        this.aiProperties = aiProperties;
        this.jsonSupport = jsonSupport;
        this.reviews = reviews;
        this.transaction = transaction;
    }

    public static boolean hasChange(String original, String corrected) {
        return !AnswerText.same(original, corrected);
    }

    public SentenceCorrection submit(Long userId, String requestId, String text) {
        return submit(userId, requestId, text, null);
    }

    /** @param precedingLine what the other speaker said before, or null for a single sentence */
    public SentenceCorrection submit(Long userId, String requestId, String text, String precedingLine) {
        String original = text.strip();
        if (!ENGLISH_LETTER.matcher(original).find()) {
            throw new BusinessException("CORRECTION_ENGLISH_REQUIRED", "请输入包含英文字母的句子");
        }
        SentenceCorrection saved = mapper.findByRequest(userId, requestId);
        if (saved != null) {
            return verifyOriginal(saved, original);
        }

        words.check(original);
        Draft draft = "llm".equalsIgnoreCase(aiProperties.getProvider())
                ? calls.run(AiCalls.Kind.CORRECTION, AiCalls.Caller.of(userId), () -> askModel(original, precedingLine))
                : demo(original);
        return save(userId, requestId, original, draft);
    }

    /**
     * Keeps a sentence that was corrected as part of a whole conversation. A line that has been corrected before stays
     * as it is, so the learner never sees two different answers for the same sentence.
     */
    public SentenceCorrection keep(Long userId, String requestId, String original, Draft draft) {
        SentenceCorrection saved = mapper.findByRequest(userId, requestId);
        return saved != null ? saved : save(userId, requestId, original, draft);
    }

    /** The same line of a practice always has the same id, so correcting it twice returns the stored result. */
    public static String lineRequest(long instanceId, int sequenceNo) {
        String name = "instance:" + instanceId + ":event:" + sequenceNo;
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private SentenceCorrection save(Long userId, String requestId, String original, Draft draft) {
        try {
            // The model call is already finished, so this transaction only covers the two inserts.
            transaction.executeWithoutResult(status -> {
                mapper.insert(userId, requestId, original, draft);
                if (hasChange(original, draft.correctedText())) {
                    reviews.add(userId, ReviewService.CORRECTION, mapper.findByRequest(userId, requestId).id());
                }
            });
        } catch (DuplicateKeyException ex) {
            SentenceCorrection concurrent = mapper.findByRequest(userId, requestId);
            if (concurrent == null) {
                throw ex;
            }
            return verifyOriginal(concurrent, original);
        }
        return mapper.findByRequest(userId, requestId);
    }

    public void addToReview(Long userId, Long id) {
        SentenceCorrection correction = mapper.findById(userId, id);
        if (correction == null) {
            throw new BusinessException("NOT_FOUND", "纠错记录不存在");
        }
        if (!hasChange(correction.originalText(), correction.correctedText())) {
            throw new BusinessException("CORRECTION_NOTHING_TO_REVIEW", "这句话没有需要复习的修改");
        }
        reviews.add(userId, ReviewService.CORRECTION, id);
    }

    public void removeFromReview(Long userId, Long id) {
        reviews.remove(userId, ReviewService.CORRECTION, id);
    }

    /** Takes the sentence out of the book for good, together with its card. What was reviewed so far stays counted. */
    public void delete(Long userId, Long id) {
        transaction.executeWithoutResult(status -> {
            if (mapper.delete(userId, id) != 1) {
                throw new BusinessException("NOT_FOUND", "纠错记录不存在");
            }
            reviews.remove(userId, ReviewService.CORRECTION, id);
        });
    }

    /** @param type only sentences with this kind of mistake, or null for all of them */
    public HistoryPage list(Long userId, String type, Paging paging) {
        return new HistoryPage(mapper.list(userId, type, paging.size(), paging.offset()), mapper.count(userId, type),
                mapper.types(userId));
    }

    private Draft askModel(String original, String precedingLine) {
        var prompt = jsonSupport.objectNode().put("sentence", original);
        if (precedingLine != null) {
            prompt.put("precedingLine", precedingLine);
        }
        JsonNode result = ModelOutput.object(jsonSupport, chatClient.completeJson(SYSTEM_PROMPT, prompt.toString()));
        String corrected = ModelOutput.text(result, "correctedText", MAX_RESULT_LENGTH);
        if (!ENGLISH_LETTER.matcher(corrected).find()) {
            throw ModelOutput.invalid();
        }
        return new Draft(corrected, ModelOutput.text(result, "explanation", MAX_RESULT_LENGTH),
                hasChange(original, corrected) ? ErrorType.of(result.path("errorType").asText()) : null, "llm");
    }

    private static Draft demo(String original) {
        DemoCorrections.Result result = DemoCorrections.correct(original);
        return new Draft(result.correctedText(), result.explanation(), result.type(), "mock");
    }

    private static SentenceCorrection verifyOriginal(SentenceCorrection saved, String original) {
        if (!saved.originalText().equals(original)) {
            throw new BusinessException("IDEMPOTENCY_CONFLICT", "同一请求编号已用于另一条原句");
        }
        return saved;
    }

    /** @param type null when nothing was changed or the kind is unknown */
    public record Draft(String correctedText, String explanation, ErrorType type, String source) {
        public String errorType() {
            return type == null ? null : type.key();
        }
    }

    /** @param types how many sentences there are of each kind, whatever is being listed */
    public record HistoryPage(List<SentenceCorrection> items, int total, List<SentenceCorrectionMapper.TypeCount> types) {
    }
}
