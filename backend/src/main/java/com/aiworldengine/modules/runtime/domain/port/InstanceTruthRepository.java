package com.aiworldengine.modules.runtime.domain.port;

public interface InstanceTruthRepository {
    public CommitResult commit(CommitCommand var1);

    public record CommitResult(Long eventId, int sequenceNo, int stateVersion) {
    }

    public record CommitCommand(Long instanceId, Long turnId, int expectedStateVersion, int newStateVersion, String taskProgressJson, String factsJson, String completionStatus, String eventType, String inputText, String presentationText, String acceptedEffectsJson) {
    }
}

