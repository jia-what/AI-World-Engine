package com.aiworldengine.modules.instance.infrastructure;

import java.time.LocalDateTime;

public class InteractionTurnEntity {
    private Long id;
    private Long instanceId;
    private Long userId;
    private String clientTurnKey;
    private String status;
    private String inputText;
    private String failureCode;
    private String failureMessage;
    private Long committedEventId;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;
    private String attemptToken;

    public String getAttemptToken() { return attemptToken; }
    public void setAttemptToken(String attemptToken) { this.attemptToken = attemptToken; }

    public Long getId() {
        return this.id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInstanceId() {
        return this.instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public Long getUserId() {
        return this.userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getClientTurnKey() {
        return this.clientTurnKey;
    }

    public void setClientTurnKey(String clientTurnKey) {
        this.clientTurnKey = clientTurnKey;
    }

    public String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getInputText() {
        return this.inputText;
    }

    public void setInputText(String inputText) {
        this.inputText = inputText;
    }

    public String getFailureCode() {
        return this.failureCode;
    }

    public void setFailureCode(String failureCode) {
        this.failureCode = failureCode;
    }

    public String getFailureMessage() {
        return this.failureMessage;
    }

    public void setFailureMessage(String failureMessage) {
        this.failureMessage = failureMessage;
    }

    public Long getCommittedEventId() {
        return this.committedEventId;
    }

    public void setCommittedEventId(Long committedEventId) {
        this.committedEventId = committedEventId;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getFinishedAt() {
        return this.finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}

