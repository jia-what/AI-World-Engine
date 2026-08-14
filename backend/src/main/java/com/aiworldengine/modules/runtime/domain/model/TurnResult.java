package com.aiworldengine.modules.runtime.domain.model;

public record TurnResult(
        Long turnId,
        String status,
        Integer stateVersion,
        String presentationText,
        String taskProgressJson,
        String factsJson,
        String completionStatus,
        String lightweightHintsJson,
        Integer extraTurnsRemaining,
        Boolean canContinue
) {
}
