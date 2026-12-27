package com.aiworldengine.shared.text;

import java.util.regex.Pattern;

/** Tells whether something was said in English. A name or a word in another language does not change that. */
public final class EnglishText {
    private static final Pattern WORD = Pattern.compile("[a-zA-Z]+(?:['’][a-zA-Z]+)*");

    private EnglishText() {
    }

    /**
     * Languages with the same alphabet cannot be told apart here; the model has to notice those. Numbers alone are
     * fine: "28" is a normal answer to "Which day?".
     */
    public static boolean isEnglish(String text) {
        long foreign = text.codePoints().filter(point -> Character.isLetter(point)
                && Character.UnicodeScript.of(point) != Character.UnicodeScript.LATIN).count();
        long words = WORD.matcher(text).results().count();
        return foreign == 0 || words > 0 && foreign <= words + 1;
    }
}
