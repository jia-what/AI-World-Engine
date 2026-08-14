package com.aiworldengine.modules.instance.application.feedback;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LearningFeedbackSanitizer {
    private LearningFeedbackSanitizer() {
    }

    /**
     * Drop invented quotes. An improvement is kept only if {@code original}
     * matches (or is contained in) a real learner utterance.
     */
    public static LearningFeedbackDraft retainQuotedLearnerLines(LearningFeedbackDraft draft, List<String> learnerLines) {
        if (draft == null) {
            return null;
        }
        List<String> lines = learnerLines == null ? List.of() : learnerLines;
        List<LearningFeedbackDraft.Improvement> kept = new ArrayList<>();
        if (draft.improvements() != null) {
            for (LearningFeedbackDraft.Improvement item : draft.improvements()) {
                if (item == null || item.original() == null || item.original().isBlank()) {
                    continue;
                }
                if (item.suggestion() == null || item.suggestion().isBlank()) {
                    continue;
                }
                String matched = matchLearnerLine(item.original(), lines);
                if (matched != null && isMeaningfulRevision(matched, item.suggestion().trim())) {
                    kept.add(new LearningFeedbackDraft.Improvement(matched, item.suggestion().trim()));
                }
                if (kept.size() >= 3) {
                    break;
                }
            }
        }
        List<String> strengths = new ArrayList<>();
        if (draft.strengths() != null) {
            for (String strength : draft.strengths()) {
                if (strength != null && !strength.isBlank()) {
                    strengths.add(strength.trim());
                }
                if (strengths.size() >= 3) {
                    break;
                }
            }
        }
        String summary = draft.goalCompletionSummary() == null ? "" : draft.goalCompletionSummary().trim();
        if (summary.isBlank() || strengths.isEmpty()) {
            return null;
        }
        return new LearningFeedbackDraft(summary, List.copyOf(strengths), List.copyOf(kept), draft.source());
    }

    static String matchLearnerLine(String original, List<String> learnerLines) {
        String needle = original.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (needle.length() < 3) {
            return null;
        }
        for (String line : learnerLines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            String haystack = line.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (haystack.equals(needle) || haystack.contains(needle) || needle.contains(haystack)) {
                return line.trim();
            }
        }
        return null;
    }

    /**
     * A2 feedback should not nibble at trailing periods or capitalization-only diffs.
     */
    static boolean isMeaningfulRevision(String original, String suggestion) {
        if (original == null || suggestion == null) {
            return false;
        }
        String left = normalizeForCompare(original);
        String right = normalizeForCompare(suggestion);
        return !left.isBlank() && !right.isBlank() && !left.equals(right);
    }

    static String normalizeForCompare(String text) {
        return text.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .replaceAll("[\\p{Punct}]+$", "")
                .trim();
    }
}
