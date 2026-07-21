package com.aiworldengine.modules.runtime.domain.model;

public record TurnCommand(Long instanceId, Long userId, String clientTurnKey, String inputText) {
}

