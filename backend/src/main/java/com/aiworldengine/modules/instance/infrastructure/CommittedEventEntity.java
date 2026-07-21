package com.aiworldengine.modules.instance.infrastructure;

import java.time.LocalDateTime;

public class CommittedEventEntity {
    private Long id;
    private Long instanceId;
    private Long turnId;
    private Integer sequenceNo;
    private String eventType;
    private String inputText;
    private String presentationText;
    private String acceptedEffectsJson;
    private Integer stateVersionAfter;
    private LocalDateTime createdAt;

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

    public Long getTurnId() {
        return this.turnId;
    }

    public void setTurnId(Long turnId) {
        this.turnId = turnId;
    }

    public Integer getSequenceNo() {
        return this.sequenceNo;
    }

    public void setSequenceNo(Integer sequenceNo) {
        this.sequenceNo = sequenceNo;
    }

    public String getEventType() {
        return this.eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getInputText() {
        return this.inputText;
    }

    public void setInputText(String inputText) {
        this.inputText = inputText;
    }

    public String getPresentationText() {
        return this.presentationText;
    }

    public void setPresentationText(String presentationText) {
        this.presentationText = presentationText;
    }

    public String getAcceptedEffectsJson() {
        return this.acceptedEffectsJson;
    }

    public void setAcceptedEffectsJson(String acceptedEffectsJson) {
        this.acceptedEffectsJson = acceptedEffectsJson;
    }

    public Integer getStateVersionAfter() {
        return this.stateVersionAfter;
    }

    public void setStateVersionAfter(Integer stateVersionAfter) {
        this.stateVersionAfter = stateVersionAfter;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

