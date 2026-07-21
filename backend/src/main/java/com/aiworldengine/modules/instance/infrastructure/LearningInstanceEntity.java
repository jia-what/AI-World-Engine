package com.aiworldengine.modules.instance.infrastructure;

import java.time.LocalDateTime;

public class LearningInstanceEntity {
    private Long id;
    private Long userId;
    private Long scenarioId;
    private Long scenarioVersionId;
    private String lifecycleStatus;
    private LocalDateTime startedAt;
    private LocalDateTime lastInteractedAt;
    private LocalDateTime completedAt;
    private LocalDateTime abandonedAt;

    public Long getId() {
        return this.id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return this.userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getScenarioId() {
        return this.scenarioId;
    }

    public void setScenarioId(Long scenarioId) {
        this.scenarioId = scenarioId;
    }

    public Long getScenarioVersionId() {
        return this.scenarioVersionId;
    }

    public void setScenarioVersionId(Long scenarioVersionId) {
        this.scenarioVersionId = scenarioVersionId;
    }

    public String getLifecycleStatus() {
        return this.lifecycleStatus;
    }

    public void setLifecycleStatus(String lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }

    public LocalDateTime getStartedAt() {
        return this.startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getLastInteractedAt() {
        return this.lastInteractedAt;
    }

    public void setLastInteractedAt(LocalDateTime lastInteractedAt) {
        this.lastInteractedAt = lastInteractedAt;
    }

    public LocalDateTime getCompletedAt() {
        return this.completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getAbandonedAt() {
        return this.abandonedAt;
    }

    public void setAbandonedAt(LocalDateTime abandonedAt) {
        this.abandonedAt = abandonedAt;
    }
}

