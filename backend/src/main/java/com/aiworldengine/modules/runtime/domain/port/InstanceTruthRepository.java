package com.aiworldengine.modules.runtime.domain.port;

public interface InstanceTruthRepository {
    public CommitResult commit(CommitCommand var1);

    CommitResult complete(CompletionCommand command);

    record CompletionCommand(Long instanceId, int expectedStateVersion, String taskProgressJson,
                             String factsJson, String acceptedEffectsJson, boolean passed) {
    }

    public record CommitResult(Long eventId, int sequenceNo, int stateVersion) {
    }

    public record CommitCommand(Long instanceId, Long turnId, int expectedStateVersion, int newStateVersion, String taskProgressJson, String factsJson, String completionStatus, String eventType, String inputText, String presentationText, String acceptedEffectsJson, String attemptToken) {
    }
}

