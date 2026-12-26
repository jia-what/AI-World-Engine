package com.aiworldengine.modules.instance.application.feedback;

import com.aiworldengine.modules.correction.domain.ErrorType;
import com.aiworldengine.modules.correction.domain.Skill;
import java.util.List;
import java.util.Map;

/** @param source "llm", or "rules" when no model was used */
public record LearningFeedbackDraft(
        String goalCompletionSummary,
        List<String> strengths,
        List<Mistake> mistakes,
        Map<Skill, Score> scores,
        String source
) {
    /** One line of the learner. {@code number} is its place in the conversation. */
    public record Line(int number, String text) {
    }

    /** @param type null when the model named none that is known */
    public record Mistake(Line line, String corrected, ErrorType type, String explanation) {
    }

    /** @param stars 1 to 5 */
    public record Score(int stars, String reason) {
    }

    /** @param withExample tasks for which the learner read the model answer */
    public record Tasks(int total, int done, int withExample) {
    }
}
