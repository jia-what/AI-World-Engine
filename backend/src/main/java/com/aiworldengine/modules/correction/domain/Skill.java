package com.aiworldengine.modules.correction.domain;

import java.util.Locale;

/** The four things a conversation is judged by. Stored and sent in lower case. */
public enum Skill {
    GRAMMAR("语法"), WORDS("用词"), TONE("得体"), TASKS("任务完成");

    private final String label;

    Skill(String label) {
        this.label = label;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String label() {
        return this.label;
    }
}
