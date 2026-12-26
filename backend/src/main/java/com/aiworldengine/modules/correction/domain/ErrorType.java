package com.aiworldengine.modules.correction.domain;

import java.util.Arrays;
import java.util.Locale;

/** What kind of mistake a corrected sentence is about. Stored and sent in lower case; the pages know the names. */
public enum ErrorType {
    TENSE(Skill.GRAMMAR), AGREEMENT(Skill.GRAMMAR), NUMBER(Skill.GRAMMAR), ARTICLE(Skill.GRAMMAR),
    PREPOSITION(Skill.GRAMMAR), STRUCTURE(Skill.GRAMMAR), WORD(Skill.WORDS), SPELLING(Skill.WORDS), TONE(Skill.TONE);

    /** For the model, which has to choose one of them. */
    public static final String GUIDE = """
            tense (wrong tense or verb form), agreement (subject and verb do not match), number (singular, plural or
            uncountable), article (a, an, the), preposition, structure (word order, a missing or extra word),
            word (a word that does not fit), spelling, tone (correct, but too blunt or too casual)""";

    private final Skill skill;

    ErrorType(Skill skill) {
        this.skill = skill;
    }

    public Skill skill() {
        return this.skill;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Null for anything unknown: a sentence without a type is still worth keeping. */
    public static ErrorType of(String key) {
        return Arrays.stream(values()).filter(type -> type.key().equals(key)).findFirst().orElse(null);
    }
}
