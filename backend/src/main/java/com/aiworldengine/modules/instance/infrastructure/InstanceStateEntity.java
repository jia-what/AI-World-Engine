package com.aiworldengine.modules.instance.infrastructure;

public class InstanceStateEntity {
    private Long instanceId;
    private Integer stateVersion;
    private String taskProgressJson;
    private String factsJson;
    private String completionStatus;

    public Long getInstanceId() {
        return this.instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public Integer getStateVersion() {
        return this.stateVersion;
    }

    public void setStateVersion(Integer stateVersion) {
        this.stateVersion = stateVersion;
    }

    public String getTaskProgressJson() {
        return this.taskProgressJson;
    }

    public void setTaskProgressJson(String taskProgressJson) {
        this.taskProgressJson = taskProgressJson;
    }

    public String getFactsJson() {
        return this.factsJson;
    }

    public void setFactsJson(String factsJson) {
        this.factsJson = factsJson;
    }

    public String getCompletionStatus() {
        return this.completionStatus;
    }

    public void setCompletionStatus(String completionStatus) {
        this.completionStatus = completionStatus;
    }
}

