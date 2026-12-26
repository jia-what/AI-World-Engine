package com.aiworldengine.modules.runtime.domain;

import java.util.Arrays;
import java.util.List;

/**
 * The difficulty a learner chooses for one practice. It decides which English the AI speaks, how it leads the
 * conversation and how much help a passed practice may use. The scenario and its tasks stay the same.
 */
public enum DialogueLevel {
    A1(10, 25,
            "Use only very common everyday words and short main clauses, mostly in the present tense.",
            """
            Ask for one thing at a time. When the learner does not understand or misses the point, say it again in \
            simpler words or offer two choices. Accept single words and broken sentences when the meaning is clear."""),
    A2(14, 40,
            "Use common everyday words and simple sentences, joined with and, but or because at most.",
            """
            Ask one simple question at a time and be patient. When the learner misses the point, rephrase it. \
            Accept short answers when the meaning is clear."""),
    B1(20, 60,
            "Use everyday vocabulary. Subordinate clauses are fine. Avoid idioms.",
            """
            Ask open questions. Where it is natural, ask for a reason or a detail before you move on. \
            Set a task to true only when the learner expressed it in an understandable sentence."""),
    B2(28, 80,
            "Use varied vocabulary, common phrasal verbs and sentences of normal length.",
            """
            Talk as you would to a fluent foreigner. Ask follow-up questions, show doubts, and bring in one small \
            complication that fits the scenario. Set a task to true only when the learner explained it clearly."""),
    C1(40, 120,
            "Speak natural, idiomatic and precise English, as you would to a native speaker. Do not simplify.",
            """
            Push back, raise objections and bring in one unexpected problem that fits the scenario, so that the learner \
            has to react politely and precisely. Set a task to true only when the learner handled it convincingly.""");

    /** Opening lines and preparation are written once per band, which is little enough to be checked by hand. */
    public static final List<String> BANDS = List.of("basic", "middle", "high");

    private final int sentenceWords;
    private final int replyWords;
    private final String language;
    private final String manner;

    DialogueLevel(int sentenceWords, int replyWords, String language, String manner) {
        this.sentenceWords = sentenceWords;
        this.replyWords = replyWords;
        this.language = language;
        this.manner = manner;
    }

    /** C1 stands for everything from there on. */
    public static DialogueLevel of(String level) {
        return "C2".equals(level) ? C1 : valueOf(level);
    }

    /** basic: A1 and A2, middle: B1 and B2, high: C1. */
    public String band() {
        return BANDS.get(ordinal() / 2);
    }

    /** What the model is told about this level. */
    public String rules() {
        StringBuilder text = new StringBuilder("The learner chose CEFR level ").append(this)
                .append(". Keep to it in every reply, even when earlier lines were easier or harder:\n- ")
                .append(this.language).append('\n');
        if (this != C1) {
            text.append("- Now and then use one word of level ").append(values()[ordinal() + 1])
                    .append(", at most one in a reply, when the situation makes its meaning clear.\n");
        }
        return text.append("- ").append(this.manner).append("\n- ").append(limits())
                .append("\nThe level never changes the facts or the tasks. A complication must be solvable within two turns.\n")
                .toString();
    }

    public String limits() {
        return "At most " + this.sentenceWords + " words in a sentence and " + this.replyWords + " words in a reply.";
    }

    /** Words above the limits, in the longest sentence or in the whole reply. Zero or less is fine. */
    public int excess(String reply) {
        int longest = Arrays.stream(reply.split("(?<=[.!?…])[\"'”’)]*\\s+|\\n+")).mapToInt(DialogueLevel::words).max().orElse(0);
        return Math.max(longest - this.sentenceWords, words(reply) - this.replyWords);
    }

    /** A word or two too many is no reason to keep the learner waiting for another answer. */
    public boolean tooHard(String reply) {
        return excess(reply) > this.sentenceWords / 5;
    }

    private static int words(String text) {
        return (int) Arrays.stream(text.split("\\s+")).filter(word -> word.chars().anyMatch(Character::isLetterOrDigit)).count();
    }
}
