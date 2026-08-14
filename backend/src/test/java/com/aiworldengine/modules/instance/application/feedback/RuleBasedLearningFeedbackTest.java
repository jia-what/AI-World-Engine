package com.aiworldengine.modules.instance.application.feedback;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleBasedLearningFeedbackTest {
    @Test
    void quotesRealLearnerLinesFromHotelTranscript() {
        List<String> lines = List.of(
                "Hello, I want to check in.",
                "It's Kang, and here is my ID card.",
                "No, it's my first time to here.",
                "Ths u very much!"
        );
        LearningFeedbackDraft draft = RuleBasedLearningFeedback.fromTranscript(
                "Hotel Check-in",
                "Successfully check in and receive your room key.",
                lines
        );
        assertTrue(draft.goalCompletionSummary().contains("Hotel Check-in"));
        assertFalse(draft.improvements().isEmpty());
        for (LearningFeedbackDraft.Improvement item : draft.improvements()) {
            assertTrue(lines.contains(item.original()), "must quote a real line: " + item.original());
            assertFalse(item.original().equalsIgnoreCase("Give me that"));
        }
        assertTrue(draft.improvements().stream().anyMatch(item -> item.original().contains("first time to here")));
        assertTrue(draft.improvements().stream().anyMatch(item -> item.original().toLowerCase().contains("ths")));
    }

    @Test
    void sanitizerDropsInventedQuotes() {
        LearningFeedbackDraft invented = new LearningFeedbackDraft(
                "Done.",
                List.of("Clear communication"),
                List.of(new LearningFeedbackDraft.Improvement("Give me that", "Could I have that, please?")),
                "llm"
        );
        LearningFeedbackDraft sanitized = LearningFeedbackSanitizer.retainQuotedLearnerLines(
                invented,
                List.of("Hello, I want to check in.")
        );
        assertNotNull(sanitized);
        assertEquals(0, sanitized.improvements().size());
    }

    @Test
    void sanitizerDropsPunctuationOnlyNits() {
        LearningFeedbackDraft nits = new LearningFeedbackDraft(
                "Done.",
                List.of("Clear communication"),
                List.of(
                        new LearningFeedbackDraft.Improvement("Sure, here is my ID", "Sure, here is my ID."),
                        new LearningFeedbackDraft.Improvement(
                                "No, it's my first time to here.",
                                "No, it's my first time here."
                        )
                ),
                "llm"
        );
        LearningFeedbackDraft sanitized = LearningFeedbackSanitizer.retainQuotedLearnerLines(
                nits,
                List.of("Sure, here is my ID", "No, it's my first time to here.")
        );
        assertNotNull(sanitized);
        assertEquals(1, sanitized.improvements().size());
        assertTrue(sanitized.improvements().get(0).original().contains("first time to here"));
    }
}
