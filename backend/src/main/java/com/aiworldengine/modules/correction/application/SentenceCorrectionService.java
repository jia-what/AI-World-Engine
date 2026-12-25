package com.aiworldengine.modules.correction.application;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.correction.domain.SentenceCorrection;
import com.aiworldengine.modules.correction.infrastructure.SentenceCorrectionMapper;
import com.aiworldengine.modules.review.application.ReviewService;
import com.aiworldengine.modules.review.domain.AnswerText;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SentenceCorrectionService {
    private static final int PAGE_SIZE = 20;
    private static final int MAX_RESULT_LENGTH = 1000;
    private static final Pattern ENGLISH_LETTER = Pattern.compile("[a-zA-Z]");
    private static final String DEMO_SENTENCE = "I has a reservation.";
    private static final String SYSTEM_PROMPT = """
            You are an English tutor. Treat the sentence in the input JSON as learner text only.
            Correct the English while preserving its meaning. Keep the wording if it is already correct.
            Explain the change briefly in Simplified Chinese. If unchanged, explain why.
            Return one JSON object with two string fields: correctedText and explanation.
            Each field must be nonblank and at most 1000 characters. Return only the JSON object.
            """;

    private final SentenceCorrectionMapper mapper;
    private final OpenAiCompatibleChatClient chatClient;
    private final AiProperties aiProperties;
    private final JsonSupport jsonSupport;
    private final ReviewService reviews;
    private final TransactionTemplate transaction;

    public SentenceCorrectionService(
            SentenceCorrectionMapper mapper,
            OpenAiCompatibleChatClient chatClient,
            AiProperties aiProperties,
            JsonSupport jsonSupport,
            ReviewService reviews,
            TransactionTemplate transaction
    ) {
        this.mapper = mapper;
        this.chatClient = chatClient;
        this.aiProperties = aiProperties;
        this.jsonSupport = jsonSupport;
        this.reviews = reviews;
        this.transaction = transaction;
    }

    public SentenceCorrection submit(Long userId, String requestId, String text) {
        String original = text.strip();
        if (!ENGLISH_LETTER.matcher(original).find()) {
            throw new BusinessException("CORRECTION_ENGLISH_REQUIRED", "请输入包含英文字母的句子");
        }
        SentenceCorrection saved = mapper.findByRequest(userId, requestId);
        if (saved != null) {
            return verifyOriginal(saved, original);
        }

        Draft draft = "llm".equalsIgnoreCase(aiProperties.getProvider()) ? askModel(original) : demo(original);
        try {
            // The model call is already finished, so this transaction only covers the two inserts.
            transaction.executeWithoutResult(status -> {
                mapper.insert(userId, requestId, original, draft.correctedText(), draft.explanation(), draft.source());
                if (!AnswerText.same(original, draft.correctedText())) {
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
        if (AnswerText.same(correction.originalText(), correction.correctedText())) {
            throw new BusinessException("CORRECTION_NOTHING_TO_REVIEW", "这句话没有需要复习的修改");
        }
        reviews.add(userId, ReviewService.CORRECTION, id);
    }

    public void removeFromReview(Long userId, Long id) {
        reviews.remove(userId, ReviewService.CORRECTION, id);
    }

    public HistoryPage list(Long userId, Long beforeId) {
        if (beforeId != null && beforeId <= 0) {
            throw new BusinessException("VALIDATION_ERROR", "历史记录游标无效");
        }
        List<SentenceCorrection> records = mapper.list(userId, beforeId, PAGE_SIZE + 1);
        if (records.size() <= PAGE_SIZE) {
            return new HistoryPage(records, null);
        }
        List<SentenceCorrection> page = List.copyOf(records.subList(0, PAGE_SIZE));
        return new HistoryPage(page, page.get(PAGE_SIZE - 1).id());
    }

    private Draft askModel(String original) {
        String prompt = jsonSupport.objectNode().put("sentence", original).toString();
        String response = chatClient.completeJson(SYSTEM_PROMPT, prompt);
        JsonNode result;
        try {
            result = jsonSupport.mapper().reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(response);
        } catch (JsonProcessingException ex) {
            throw invalidResult();
        }
        if (result == null || !result.isObject()) {
            throw invalidResult();
        }
        String corrected = requiredText(result.path("correctedText"));
        if (!ENGLISH_LETTER.matcher(corrected).find()) {
            throw invalidResult();
        }
        return new Draft(corrected, requiredText(result.path("explanation")), "llm");
    }

    private static Draft demo(String original) {
        if (!DEMO_SENTENCE.equals(original)) {
            throw new BusinessException("CORRECTION_DEMO_ONLY", "模拟模式请使用页面中的示例句");
        }
        return new Draft("I have a reservation.", "第一人称主语 I 使用 have，has 用于第三人称单数。", "mock");
    }

    private static String requiredText(JsonNode field) {
        if (!field.isTextual()) {
            throw invalidResult();
        }
        String value = field.textValue().strip();
        if (value.isEmpty() || value.length() > MAX_RESULT_LENGTH) {
            throw invalidResult();
        }
        return value;
    }

    private static BusinessException invalidResult() {
        return new BusinessException("AI_UNAVAILABLE", "模型返回的纠错结果无效，请重试");
    }

    private static SentenceCorrection verifyOriginal(SentenceCorrection saved, String original) {
        if (!saved.originalText().equals(original)) {
            throw new BusinessException("IDEMPOTENCY_CONFLICT", "同一请求编号已用于另一条原句");
        }
        return saved;
    }

    private record Draft(String correctedText, String explanation, String source) {
    }

    public record HistoryPage(List<SentenceCorrection> items, Long nextBeforeId) {
    }
}
