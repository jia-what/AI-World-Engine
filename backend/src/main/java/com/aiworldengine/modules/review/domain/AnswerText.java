package com.aiworldengine.modules.review.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Text rules shared by everything a learner recalls: corrected sentences and saved words. */
public final class AnswerText {
    private static final String BLANK = "____";
    /**
     * Written out in this order. "'s" is only opened after words where it cannot be a possessive. The pages have the same
     * list in compareWords.ts.
     */
    private static final String[][] SHORT_FORMS = {
            {"\\bwon't\\b", "will not"}, {"\\bcan't\\b|\\bcannot\\b", "can not"}, {"\\bshan't\\b", "shall not"},
            {"n't\\b", " not"}, {"'ll\\b", " will"}, {"'re\\b", " are"}, {"'ve\\b", " have"}, {"\\bi'm\\b", "i am"},
            {"'d better\\b", " had better"}, {"'d\\b", " would"}, {"\\blet's\\b", "let us"},
            {"\\b(it|he|she|that|there|here|what|where|who|how)'s\\b", "$1 is"},
    };

    private AnswerText() {
    }

    /** Case, punctuation, hyphens, spacing and short forms such as "I'll" do not matter. Wording does. */
    public static boolean same(String left, String right) {
        return normalize(left).equals(normalize(right));
    }

    private static String normalize(String text) {
        String plain = text == null ? "" : text.replace('’', '\'').replace('‘', '\'').toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}']+", " ").strip();
        for (String[] form : SHORT_FORMS) {
            plain = plain.replaceAll(form[0], form[1]);
        }
        return plain;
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
