package com.aiworldengine.modules.review.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Text rules shared by everything a learner recalls: corrected sentences and saved words. */
public final class AnswerText {
    private static final String BLANK = "____";

    private AnswerText() {
    }

    /** Case, punctuation, hyphens and spacing do not matter. Wording and apostrophes do. */
    public static boolean same(String left, String right) {
        return normalize(left).equals(normalize(right));
    }

    private static String normalize(String text) {
        return text == null ? "" : text.replace('’', '\'').replace('‘', '\'').toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}']+", " ").strip();
    }

    /** Hides the word, including simple endings such as "reserved", so the example does not reveal it. */
    public static String hideWord(String example, String word) {
        if (example == null || example.isBlank()) {
            return null;
        }
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\w*", Pattern.CASE_INSENSITIVE)
                .matcher(example).replaceAll(Matcher.quoteReplacement(BLANK));
    }
}
