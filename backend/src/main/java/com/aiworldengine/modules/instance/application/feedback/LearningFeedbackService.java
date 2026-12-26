package com.aiworldengine.modules.instance.application.feedback;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.instance.infrastructure.AiCallLogMapper;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import com.aiworldengine.modules.instance.infrastructure.LearningFeedbackMapper;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LearningFeedbackService {
    private static final Logger log = LoggerFactory.getLogger(LearningFeedbackService.class);
    private static final String DISCLAIMER = "本反馈由系统辅助生成，仅供练习参考，不作为正式考试成绩或教师评价。";

    private final AiProperties aiProperties;
    private final OpenAiCompatibleChatClient chatClient;
    private final LearningFeedbackMapper learningFeedbackMapper;
    private final AiCallLogMapper aiCallLogMapper;
    private final JsonSupport jsonSupport;

    public LearningFeedbackService(
            AiProperties aiProperties,
            OpenAiCompatibleChatClient chatClient,
            LearningFeedbackMapper learningFeedbackMapper,
            AiCallLogMapper aiCallLogMapper,
            JsonSupport jsonSupport
    ) {
        this.aiProperties = aiProperties;
        this.chatClient = chatClient;
        this.learningFeedbackMapper = learningFeedbackMapper;
        this.aiCallLogMapper = aiCallLogMapper;
        this.jsonSupport = jsonSupport;
    }

    public void generateAfterComplete(
            Long instanceId,
            String title,
            String communicationGoal,
            String level,
            List<CommittedEventEntity> events
    ) {
        this.learningFeedbackMapper.ensurePending(instanceId);
        String token = java.util.UUID.randomUUID().toString();
        int lease = (int) Math.min(Integer.MAX_VALUE, Math.max(180L, (long) this.aiProperties.getTimeoutMs() / 1000 * 2 + 30));
        if (this.learningFeedbackMapper.claimGeneration(instanceId, token, lease) != 1) return;
        try {
            generateClaimed(instanceId, title, communicationGoal, level, events, token);
        } catch (RuntimeException ex) {
            try {
                this.learningFeedbackMapper.markGenerationFailed(instanceId, token);
            } catch (RuntimeException unavailable) {
                log.warn("Feedback failure status unavailable for instance {}", instanceId);
            }
            throw ex;
        }
    }

    private void generateClaimed(Long instanceId, String title, String communicationGoal, String level,
                                 List<CommittedEventEntity> events, String token) {
        List<String> learnerLines = extractLearnerLines(events);
        LearningFeedbackDraft fallback = RuleBasedLearningFeedback.fromTranscript(title, communicationGoal, learnerLines);
        LearningFeedbackDraft draft = fallback;
        if ("llm".equalsIgnoreCase(this.aiProperties.getProvider())) {
            long started = System.currentTimeMillis();
            try {
                LearningFeedbackDraft fromModel = this.askModel(title, communicationGoal, level, events, learnerLines);
                LearningFeedbackDraft sanitized = LearningFeedbackSanitizer.retainQuotedLearnerLines(fromModel, learnerLines);
                if (sanitized != null && !sanitized.improvements().isEmpty()) {
                    draft = sanitized;
                } else if (sanitized != null) {
                    draft = new LearningFeedbackDraft(
                            sanitized.goalCompletionSummary(),
                            sanitized.strengths(),
                            fallback.improvements(),
                            "llm+rules"
                    );
                }
                this.recordCall(
                        null,
                        instanceId,
                        "LearningFeedback",
                        "success",
                        (int) (System.currentTimeMillis() - started),
                        null
                );
            } catch (RuntimeException ex) {
                log.warn("Learning feedback LLM failed, using rule-based fallback: {}", ex.getMessage());
                this.recordCall(
                        null,
                        instanceId,
                        "LearningFeedback",
                        "failed",
                        (int) (System.currentTimeMillis() - started),
                        "FEEDBACK_AI_FAILED"
                );
                draft = fallback;
            }
        }
        LearningFeedbackDraft toSave = LearningFeedbackSanitizer.retainQuotedLearnerLines(draft, learnerLines);
        this.persist(instanceId, title, toSave != null ? toSave : fallback, token);
    }

    public static String disclaimer() {
        return DISCLAIMER;
    }

    private LearningFeedbackDraft askModel(
            String title,
            String communicationGoal,
            String level,
            List<CommittedEventEntity> events,
            List<String> learnerLines
    ) {
        String raw = this.chatClient.completeJson(systemPrompt(level), userPrompt(title, communicationGoal, events, learnerLines));
        String json = extractJson(raw);
        JsonNode root = this.jsonSupport.readTree(json);
        String summary = root.path("goalCompletionSummary").asText("");
        List<String> strengths = new ArrayList<>();
        if (root.path("strengths").isArray()) {
            root.get("strengths").forEach(node -> {
                if (node.isTextual() && !node.asText().isBlank()) {
                    strengths.add(node.asText().trim());
                }
            });
        }
        List<LearningFeedbackDraft.Improvement> improvements = new ArrayList<>();
        if (root.path("improvements").isArray()) {
            root.get("improvements").forEach(node -> {
                String original = node.path("original").asText("");
                String suggestion = node.path("suggestion").asText("");
                if (!original.isBlank() && !suggestion.isBlank()) {
                    improvements.add(new LearningFeedbackDraft.Improvement(original.trim(), suggestion.trim()));
                }
            });
        }
        return new LearningFeedbackDraft(summary, strengths, improvements, "llm");
    }

    private void recordCall(Long turnId, Long instanceId, String provider, String status, int elapsed, String error) {
        try {
            this.aiCallLogMapper.insert(turnId, instanceId, provider, status, elapsed, error);
        } catch (RuntimeException unavailable) {
            log.warn("Feedback call log unavailable for instance {}", instanceId);
        }
    }

    private void persist(Long instanceId, String title, LearningFeedbackDraft draft, String token) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("scenarioTitle", title);
        detail.put("source", draft.source());
        detail.put("disclaimer", DISCLAIMER);
        int saved = this.learningFeedbackMapper.saveGenerated(
                instanceId,
                draft.goalCompletionSummary(),
                this.jsonSupport.write(draft.strengths()),
                this.jsonSupport.write(draft.improvements()),
                this.jsonSupport.write(detail),
                token
        );
        if (saved != 1) throw new com.aiworldengine.shared.error.BusinessException("FEEDBACK_PROCESSING", "反馈已由另一次请求接管，请刷新查看");
    }

    private static List<String> extractLearnerLines(List<CommittedEventEntity> events) {
        if (events == null) {
            return List.of();
        }
        return events.stream()
                .map(CommittedEventEntity::getInputText)
                .filter(text -> text != null && !text.isBlank())
                .map(String::trim)
                .toList();
    }

    private static String systemPrompt(String level) {
        return """
                You are an English tutor reviewing a finished role-play of a learner at CEFR level %s.
                Suggest alternatives this learner can use, at most one level higher.
                Output a single JSON object only, no markdown.
                Shape:
                {
                  "goalCompletionSummary": "1-2 sentences about whether the communication goal was reached",
                  "strengths": ["short praise based on what the learner actually did"],
                  "improvements": [
                    {"original": "exact learner utterance", "suggestion": "more natural alternative"}
                  ]
                }
                Rules:
                - original MUST be copied from a learner line; never invent a sentence the learner did not say
                - 1-3 strengths, 1-3 improvements
                - Only flag issues that affect meaning, politeness, or task success
                - Do NOT comment on missing periods, commas, or capitalization-only differences
                - If a learner line is already clear, skip it
                - Focus on politeness, clarity, and task-related English
                - Do not mention pronunciation
                - This is practice advice, not a test score
                """.formatted(level);
    }

    private static String userPrompt(
            String title,
            String communicationGoal,
            List<CommittedEventEntity> events,
            List<String> learnerLines
    ) {
        StringBuilder transcript = new StringBuilder();
        if (events != null) {
            for (CommittedEventEntity event : events) {
                if (event.getInputText() != null && !event.getInputText().isBlank()) {
                    transcript.append("Learner: ").append(event.getInputText().trim()).append('\n');
                }
                if (event.getPresentationText() != null && !event.getPresentationText().isBlank()) {
                    transcript.append("Role: ").append(event.getPresentationText().trim()).append('\n');
                }
            }
        }
        return """
                Scenario title: %s
                Communication goal: %s

                Allowed learner quotes (improvements.original MUST be one of these):
                %s

                Transcript:
                %s
                """.formatted(
                nullToEmpty(title),
                nullToEmpty(communicationGoal),
                learnerLines.isEmpty() ? "(none)" : String.join("\n", learnerLines),
                transcript
        );
    }

    private static String extractJson(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNl = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                trimmed = trimmed.substring(firstNl + 1, lastFence).trim();
                if (trimmed.startsWith("json")) {
                    trimmed = trimmed.substring(4).trim();
                }
            }
        }
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
