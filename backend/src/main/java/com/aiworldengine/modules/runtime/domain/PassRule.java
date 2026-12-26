package com.aiworldengine.modules.runtime.domain;

import com.fasterxml.jackson.databind.JsonNode;

/** Reading a model answer is help. A practice that should count as passed may use it for some of its tasks only. */
public final class PassRule {
    private PassRule() {
    }

    /** The easier the level, the more help. One task is always left for the learner alone. */
    public static int exampleLimit(JsonNode taskProgress, DialogueLevel level) {
        int tasks = taskProgress.size();
        return switch (level) {
            case A1 -> Math.max(0, Math.min(tasks - 1, tasks / 2 + 1));
            case A2, B1 -> tasks / 2;
            case B2 -> tasks / 4;
            case C1 -> 0;
        };
    }
}
