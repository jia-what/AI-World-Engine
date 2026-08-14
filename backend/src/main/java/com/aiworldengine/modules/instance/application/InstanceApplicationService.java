package com.aiworldengine.modules.instance.application;

import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningFeedbackMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceEntity;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackService;
import com.aiworldengine.modules.runtime.domain.ProposalValidator;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class InstanceApplicationService {
    private static final Logger log = LoggerFactory.getLogger(InstanceApplicationService.class);
    private final LearningInstanceMapper learningInstanceMapper;
    private final InstanceStateMapper instanceStateMapper;
    private final CommittedEventMapper committedEventMapper;
    private final LearningFeedbackMapper learningFeedbackMapper;
    private final ScenarioMapper scenarioMapper;
    private final ProposalValidator proposalValidator;
    private final LearningFeedbackService learningFeedbackService;
    private final JsonSupport jsonSupport;
    private final TransactionTemplate transactionTemplate;

    public InstanceApplicationService(
            LearningInstanceMapper learningInstanceMapper,
            InstanceStateMapper instanceStateMapper,
            CommittedEventMapper committedEventMapper,
            LearningFeedbackMapper learningFeedbackMapper,
            ScenarioMapper scenarioMapper,
            ProposalValidator proposalValidator,
            LearningFeedbackService learningFeedbackService,
            JsonSupport jsonSupport,
            PlatformTransactionManager transactionManager
    ) {
        this.learningInstanceMapper = learningInstanceMapper;
        this.instanceStateMapper = instanceStateMapper;
        this.committedEventMapper = committedEventMapper;
        this.learningFeedbackMapper = learningFeedbackMapper;
        this.scenarioMapper = scenarioMapper;
        this.proposalValidator = proposalValidator;
        this.learningFeedbackService = learningFeedbackService;
        this.jsonSupport = jsonSupport;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public Map<String, Object> create(Long scenarioId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        Map<String, Object> bundle = this.scenarioMapper.findCurrentVersionBundle(scenarioId);
        if (bundle == null || bundle.isEmpty()) {
            throw new BusinessException("NOT_FOUND", "\u60c5\u666f\u4e0d\u5b58\u5728");
        }
        if (!"published".equals(String.valueOf(bundle.get("publishStatus")))) {
            throw new BusinessException("SCENARIO_NOT_PUBLISHED", "\u60c5\u666f\u672a\u53d1\u5e03");
        }
        if (bundle.get("currentVersionId") == null) {
            throw new BusinessException("SCENARIO_NOT_PUBLISHED", "\u60c5\u666f\u7f3a\u5c11\u5df2\u53d1\u5e03\u7248\u672c");
        }
        JsonNode initial = this.jsonSupport.readTree(String.valueOf(bundle.get("initialStateJson")));
        String taskProgressJson = this.jsonSupport.write(initial.path("taskProgress"));
        String factsJson = this.jsonSupport.write(initial.path("facts"));
        String completionStatus = initial.path("completionStatus").asText("in_progress");
        LearningInstanceEntity instance = new LearningInstanceEntity();
        instance.setUserId(userId);
        instance.setScenarioId(((Number)bundle.get("scenarioId")).longValue());
        instance.setScenarioVersionId(((Number)bundle.get("versionId")).longValue());
        instance.setLifecycleStatus("active");
        this.learningInstanceMapper.insert(instance);
        InstanceStateEntity state = new InstanceStateEntity();
        state.setInstanceId(instance.getId());
        state.setStateVersion(0);
        state.setTaskProgressJson(taskProgressJson);
        state.setFactsJson(factsJson);
        state.setCompletionStatus(completionStatus);
        this.instanceStateMapper.insert(state);
        CommittedEventEntity opening = new CommittedEventEntity();
        opening.setInstanceId(instance.getId());
        opening.setTurnId(null);
        opening.setSequenceNo(0);
        opening.setEventType("OPENING");
        opening.setInputText(null);
        opening.setPresentationText(String.valueOf(bundle.get("openingText")));
        opening.setAcceptedEffectsJson("{}");
        opening.setStateVersionAfter(0);
        this.committedEventMapper.insert(opening);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("instanceId", instance.getId());
        data.put("scenarioId", instance.getScenarioId());
        data.put("scenarioVersionId", instance.getScenarioVersionId());
        data.put("lifecycleStatus", instance.getLifecycleStatus());
        data.put("stateVersion", 0);
        data.put("openingText", bundle.get("openingText"));
        data.put("communicationGoal", bundle.get("communicationGoal"));
        data.put("taskProgress", this.jsonSupport.toMap(taskProgressJson));
        data.put("facts", this.jsonSupport.toMap(factsJson));
        return data;
    }

    public Map<String, Object> list(String status) {
        Long userId = SecurityUtils.currentUser().getUserId();
        List<Map<String, Object>> items = this.learningInstanceMapper.listByUser(userId, status);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("items", items);
        return data;
    }

    public Map<String, Object> getDetail(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(instanceId);
        if (state == null) {
            throw new BusinessException("NOT_FOUND", "\u5b9e\u4f8b\u72b6\u6001\u4e0d\u5b58\u5728");
        }
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        List<CommittedEventEntity> events = this.committedEventMapper.listByInstance(instanceId, 50);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("instanceId", instance.getId());
        data.put("scenarioId", instance.getScenarioId());
        data.put("title", version == null ? null : version.get("title"));
        data.put("lifecycleStatus", instance.getLifecycleStatus());
        data.put("stateVersion", state.getStateVersion());
        data.put("communicationGoal", version == null ? null : version.get("communicationGoal"));
        data.put("learnerRole", version == null ? null : version.get("learnerRole"));
        data.put("aiRole", version == null ? null : version.get("aiRole"));
        data.put("taskProgress", this.jsonSupport.toMap(state.getTaskProgressJson()));
        data.put("facts", this.jsonSupport.toMap(state.getFactsJson()));
        data.put("completionStatus", state.getCompletionStatus());
        String completionRulesJson = version == null || version.get("completionRulesJson") == null
                ? null
                : String.valueOf(version.get("completionRulesJson"));
        boolean goalReached = this.proposalValidator.requiredFlagsSatisfied(state.getTaskProgressJson(), completionRulesJson);
        ProposalValidator.EpilogueLimit epilogue = this.proposalValidator.evaluateEpilogue(
                goalReached,
                events.stream().map(CommittedEventEntity::getAcceptedEffectsJson).toList(),
                completionRulesJson
        );
        data.put("maxExtraTurns", epilogue.maxExtraTurns());
        data.put("extraTurnsUsed", epilogue.extraTurnsUsed());
        data.put("extraTurnsRemaining", epilogue.extraTurnsRemaining());
        data.put("canContinue", "active".equals(instance.getLifecycleStatus()) && epilogue.canContinue());
        data.put("recentEvents", this.toEventViews(events));
        return data;
    }

    public Map<String, Object> listEvents(Long instanceId, Integer limit) {
        Long userId = SecurityUtils.currentUser().getUserId();
        this.requireOwned(instanceId, userId);
        int safeLimit = limit == null || limit <= 0 ? 20 : Math.min(limit, 100);
        List<CommittedEventEntity> events = this.committedEventMapper.listByInstance(instanceId, safeLimit);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("items", this.toEventViews(events));
        return data;
    }

    @Transactional
    public Map<String, Object> pause(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        if (!"active".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "\u4ec5\u8fdb\u884c\u4e2d\u7684\u5b9e\u4f8b\u53ef\u6682\u505c");
        }
        instance.setLifecycleStatus("paused");
        this.learningInstanceMapper.updateLifecycleStatus(instance.getId(), "paused");
        return Map.of("instanceId", instanceId, "lifecycleStatus", "paused");
    }

    @Transactional
    public Map<String, Object> resume(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        if (!"paused".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "\u4ec5\u6682\u505c\u4e2d\u7684\u5b9e\u4f8b\u53ef\u6062\u590d");
        }
        instance.setLifecycleStatus("active");
        this.learningInstanceMapper.updateLifecycleStatus(instance.getId(), "active");
        return Map.of("instanceId", instanceId, "lifecycleStatus", "active");
    }

    public Map<String, Object> complete(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        this.transactionTemplate.executeWithoutResult(status -> this.markInstanceCompleted(instanceId, userId));
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        List<CommittedEventEntity> events = this.committedEventMapper.listByInstance(instanceId, 200);
        String title = version == null ? "this scenario" : String.valueOf(version.get("title"));
        String goal = version == null || version.get("communicationGoal") == null
                ? ""
                : String.valueOf(version.get("communicationGoal"));
        try {
            this.learningFeedbackService.generateAfterComplete(instanceId, title, goal, events);
        } catch (RuntimeException ex) {
            log.warn("Learning feedback generation failed after complete instanceId={}: {}", instanceId, ex.getMessage());
        }
        return this.getFeedback(instanceId);
    }

    private void markInstanceCompleted(Long instanceId, Long userId) {
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        if ("completed".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "实例已完成");
        }
        if (!"active".equals(instance.getLifecycleStatus()) && !"paused".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "当前生命周期不可完成");
        }
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(instanceId);
        if (state == null) {
            throw new BusinessException("NOT_FOUND", "实例状态不存在");
        }
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        String completionRulesJson = version == null || version.get("completionRulesJson") == null
                ? null
                : String.valueOf(version.get("completionRulesJson"));
        boolean snapshotReady = "ready_to_complete".equals(state.getCompletionStatus())
                || "completed".equals(state.getCompletionStatus());
        boolean rulesReady = this.proposalValidator.requiredFlagsSatisfied(state.getTaskProgressJson(), completionRulesJson);
        if (!snapshotReady && !rulesReady) {
            throw new BusinessException("CONFLICT", "任务尚未满足完成条件");
        }
        this.learningInstanceMapper.markCompleted(instance.getId());
        this.instanceStateMapper.updateIfVersionMatch(
                instanceId,
                state.getStateVersion(),
                state.getStateVersion(),
                state.getTaskProgressJson(),
                state.getFactsJson(),
                "completed"
        );
    }

    public Map<String, Object> getFeedback(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        this.requireOwned(instanceId, userId);
        Map<String, Object> row = this.learningFeedbackMapper.findByInstanceId(instanceId);
        if (row == null || row.isEmpty()) {
            return Map.of("status", "pending");
        }
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        Object strengths = row.get("strengthsJson");
        Object improvements = row.get("improvementsJson");
        data.put("status", row.get("status"));
        data.put("goalCompletionSummary", row.get("goalCompletionSummary"));
        data.put("strengths", strengths == null ? List.of() : this.jsonSupport.toList(String.valueOf(strengths)));
        data.put("improvements", improvements == null ? List.of() : this.jsonSupport.toList(String.valueOf(improvements)));
        data.put("helpfulMark", row.get("helpfulMark"));
        data.put("disclaimer", LearningFeedbackService.disclaimer());
        return data;
    }

    private LearningInstanceEntity requireOwned(Long instanceId, Long userId) {
        LearningInstanceEntity instance = this.learningInstanceMapper.findById(instanceId);
        if (instance == null) {
            throw new BusinessException("NOT_FOUND", "\u5b9e\u4f8b\u4e0d\u5b58\u5728");
        }
        if (!instance.getUserId().equals(userId)) {
            throw new BusinessException("FORBIDDEN", "\u65e0\u6743\u8bbf\u95ee\u8be5\u5b9e\u4f8b");
        }
        return instance;
    }

    private List<Map<String, Object>> toEventViews(List<CommittedEventEntity> events) {
        ArrayList<Map<String, Object>> views = new ArrayList<Map<String, Object>>();
        for (CommittedEventEntity event : events) {
            LinkedHashMap<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("sequenceNo", event.getSequenceNo());
            row.put("eventType", event.getEventType());
            row.put("inputText", event.getInputText());
            row.put("presentationText", event.getPresentationText());
            row.put("stateVersionAfter", event.getStateVersionAfter());
            row.put("createdAt", event.getCreatedAt());
            views.add(row);
        }
        return views;
    }
}

