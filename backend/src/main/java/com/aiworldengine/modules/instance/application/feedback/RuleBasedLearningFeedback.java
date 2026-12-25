package com.aiworldengine.modules.instance.application.feedback;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Honest fallback: every improvement quotes a real learner utterance.
 * Used for mock demos and when the LLM call fails or invents quotes.
 */
public final class RuleBasedLearningFeedback {
    private static final Pattern THANKS_SLANG = Pattern.compile("\\b(ths|thx|ty|u)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern FIRST_TIME_TO_HERE = Pattern.compile("first time to here", Pattern.CASE_INSENSITIVE);
    private static final Pattern INFORMATION_ARE = Pattern.compile("information are", Pattern.CASE_INSENSITIVE);
    /** One sentence that asks for something bluntly. Group 1 is what the learner asks for. */
    private static final Pattern WANT_REQUEST = Pattern.compile(
            "(?:oh,?\\s*)?(?:sorry,?\\s*)?(?:i (?:want|need)(?: to)?\\s+|give me\\s+|(?=change\\s))([^.?!]+)[.?!]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern STARTS_WITH_VERB = Pattern.compile(
            "(order|pay|book|buy|see|get|change|ask|take|try|go|know|speak|talk|make|use|have)\\b.*", Pattern.CASE_INSENSITIVE);

    private RuleBasedLearningFeedback() {
    }

    public static LearningFeedbackDraft fromTranscript(String title, String communicationGoal, List<String> learnerLines) {
        List<String> lines = learnerLines == null ? List.of() : learnerLines.stream()
                .filter(line -> line != null && !line.isBlank())
                .map(String::trim)
                .toList();
        String scenario = (title == null || title.isBlank()) ? "this scenario" : title.trim();
        String goal = (communicationGoal == null || communicationGoal.isBlank())
                ? "the communication goal"
                : communicationGoal.trim();
        String summary = "You completed \"" + scenario + "\". " + goal;
        if (!summary.endsWith(".")) {
            summary = summary + ".";
        }

        LinkedHashSet<String> strengths = new LinkedHashSet<>();
        strengths.add("You stayed in the scenario and reached the communication goal.");
        if (lines.stream().anyMatch(line -> containsAny(line, "hello", "hi", "good morning", "check in", "check-in"))) {
            strengths.add("You opened the conversation and stated why you were there.");
        }
        if (lines.stream().anyMatch(line -> containsAny(line, "name", "i'm", "i am", "it's") || looksLikeNameOffer(line))) {
            strengths.add("You provided identifying information so the clerk could help you.");
        }
        if (lines.stream().anyMatch(line -> containsAny(line, "please", "thank"))) {
            strengths.add("You used polite language in at least one turn.");
        }

        List<LearningFeedbackDraft.Improvement> improvements = new ArrayList<>();
        for (String line : lines) {
            if (improvements.size() >= 3) {
                break;
            }
            String suggestion = suggest(line);
            if (suggestion != null && LearningFeedbackSanitizer.isMeaningfulRevision(line, suggestion)) {
                improvements.add(new LearningFeedbackDraft.Improvement(line, suggestion));
            }
        }
        return new LearningFeedbackDraft(summary, List.copyOf(strengths), List.copyOf(improvements), "rules");
    }

    static String suggest(String line) {
        String trimmed = line.trim();
        if (FIRST_TIME_TO_HERE.matcher(trimmed).find()) {
            return trimmed.replaceAll("(?i)first time to here", "first time here");
        }
        if (INFORMATION_ARE.matcher(trimmed).find()) {
            return "My information is on the ID card. You can copy it from there.";
        }
        if (THANKS_SLANG.matcher(trimmed).find() && trimmed.length() < 40) {
            if (containsAny(trimmed, "no ths", "no thx", "no u")) {
                return "No thanks, that's all.";
            }
            return "Thank you very much.";
        }
        Matcher request = WANT_REQUEST.matcher(trimmed);
        if (request.matches()
                && !containsAny(trimmed, "please")
                && !containsAny(trimmed, "check in", "check-in")) {
            String wish = request.group(1).trim();
            return (STARTS_WITH_VERB.matcher(wish).matches() ? "Could I " : "Could I have ") + wish + ", please?";
        }
        return null;
    }

    private static boolean looksLikeNameOffer(String line) {
        return line.matches("(?i).*(it's|its)\\s+[A-Z][a-z]+.*") || line.matches("(?i)my name is\\s+.+");
    }

    private static boolean containsAny(String line, String... needles) {
        String lower = line.toLowerCase(Locale.ROOT);
        for (String needle : needles) {
            if (lower.contains(needle.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
