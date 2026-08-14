package com.aiworldengine.modules.instance.application.feedback;

import java.util.List;

public record LearningFeedbackDraft(
        String goalCompletionSummary,
        List<String> strengths,
        List<Improvement> improvements,
        String source
) {
    public record Improvement(String original, String suggestion) {
    }
}
