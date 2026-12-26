package com.aiworldengine.modules.instance.application;

import com.aiworldengine.modules.instance.domain.LearningStatistics;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningFeedbackMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceEntity;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackService;
import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.runtime.domain.ProposalValidator;
import com.aiworldengine.modules.runtime.domain.WorldRuntime;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.Paging;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstanceApplicationService {
    private static final int HISTORY_PAGE_SIZE = 20;
    private static final Logger log = LoggerFactory.getLogger(InstanceApplicationService.class);
    private final LearningInstanceMapper learningInstanceMapper;
    private final InstanceStateMapper instanceStateMapper;
    private final CommittedEventMapper committedEventMapper;
    private final LearningFeedbackMapper learningFeedbackMapper;
    private final ScenarioMapper scenarioMapper;
    private final ProposalValidator proposalValidator;
    private final LearningFeedbackService learningFeedbackService;
    private final JsonSupport jsonSupport;
    private final WorldRuntime worldRuntime;

    public InstanceApplicationService(
            LearningInstanceMapper learningInstanceMapper,
            InstanceStateMapper instanceStateMapper,
            CommittedEventMapper committedEventMapper,
            LearningFeedbackMapper learningFeedbackMapper,
            ScenarioMapper scenarioMapper,
            ProposalValidator proposalValidator,
            LearningFeedbackService learningFeedbackService,
            JsonSupport jsonSupport,
            WorldRuntime worldRuntime
    ) {
        this.learningInstanceMapper = learningInstanceMapper;
        this.instanceStateMapper = instanceStateMapper;
        this.committedEventMapper = committedEventMapper;
        this.learningFeedbackMapper = learningFeedbackMapper;
        this.scenarioMapper = scenarioMapper;
        this.proposalValidator = proposalValidator;
        this.learningFeedbackService = learningFeedbackService;
        this.jsonSupport = jsonSupport;
        this.worldRuntime = worldRuntime;
    }

    /** @param level the difficulty the learner chose, or null for the one the scenario suggests */
    @Transactional
    public Map<String, Object> create(Long scenarioId, String level) {
        Long userId = SecurityUtils.currentUser().getUserId();
        Map<String, Object> bundle = this.scenarioMapper.findCurrentVersionBundle(scenarioId);
        Object owner = bundle == null ? null : bundle.get("ownerId");
        if (bundle == null || bundle.isEmpty() || owner != null && ((Number) owner).longValue() != userId) {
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
        instance.setLevel(DialogueLevel.of(level == null ? (String) bundle.get("difficulty") : level).name());
        instance.setLifecycleStatus("active");
        this.learningInstanceMapper.insert(instance);
        InstanceStateEntity state = new InstanceStateEntity();
        state.setInstanceId(instance.getId());
        state.setStateVersion(0);
        state.setTaskProgressJson(taskProgressJson);
        state.setFactsJson(factsJson);
        state.setCompletionStatus(completionStatus);
        this.instanceStateMapper.insert(state);
        String openingText = this.openingText(bundle, DialogueLevel.of(instance.getLevel()));
        CommittedEventEntity opening = new CommittedEventEntity();
        opening.setInstanceId(instance.getId());
        opening.setTurnId(null);
        opening.setSequenceNo(0);
        opening.setEventType("OPENING");
        opening.setInputText(null);
        opening.setPresentationText(openingText);
        opening.setAcceptedEffectsJson("{}");
        opening.setStateVersionAfter(0);
        this.committedEventMapper.insert(opening);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("instanceId", instance.getId());
        data.put("scenarioId", instance.getScenarioId());
        data.put("scenarioVersionId", instance.getScenarioVersionId());
        data.put("level", instance.getLevel());
        data.put("lifecycleStatus", instance.getLifecycleStatus());
        data.put("stateVersion", 0);
        data.put("openingText", openingText);
        data.put("communicationGoal", bundle.get("communicationGoal"));
        data.put("taskProgress", this.jsonSupport.toMap(taskProgressJson));
        data.put("facts", this.jsonSupport.toMap(factsJson));
        return data;
    }

    /** The first line fits the chosen difficulty when the scenario has one for it. */
    private String openingText(Map<String, Object> bundle, DialogueLevel level) {
        return this.jsonSupport.readTree((String) bundle.get("rulesJson")).path("openings").path(level.band())
                .asText(String.valueOf(bundle.get("openingText")));
    }

    public Map<String, Object> list(String status, Paging paging) {
        Long userId = SecurityUtils.currentUser().getUserId();
        return Map.of(
                "items", this.learningInstanceMapper.listByUser(userId, status, paging.size(), paging.offset()),
                "total", this.learningInstanceMapper.countByUser(userId, status)
        );
    }

    public LearningStatistics statistics() {
        return this.learningInstanceMapper.statistics(SecurityUtils.currentUser().getUserId());
    }

    public Map<String, Object> getDetail(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(instanceId);
        if (state == null) {
            throw new BusinessException("NOT_FOUND", "\u5b9e\u4f8b\u72b6\u6001\u4e0d\u5b58\u5728");
        }
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        CommittedEventMapper.EventPage history = this.committedEventMapper.historyPage(instanceId, null, HISTORY_PAGE_SIZE);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("instanceId", instance.getId());
        data.put("scenarioId", instance.getScenarioId());
        data.put("title", version == null ? null : version.get("title"));
        data.put("place", version == null ? null : version.get("place"));
        data.put("room", version == null ? null : version.get("room"));
        data.put("level", instance.getLevel());
        data.put("lifecycleStatus", instance.getLifecycleStatus());
        data.put("passed", instance.getPassed());
        data.put("stateVersion", state.getStateVersion());
        data.put("communicationGoal", version == null ? null : version.get("communicationGoal"));
        data.put("learnerRole", version == null ? null : version.get("learnerRole"));
        data.put("aiRole", version == null ? null : version.get("aiRole"));
        data.put("taskProgress", this.jsonSupport.toMap(state.getTaskProgressJson()));
        // Expose the display names only. The remaining rules stay on the server.
        JsonNode labels = this.jsonSupport.readTree(version == null ? null : (String) version.get("rulesJson")).path("taskLabels");
        data.put("taskLabels", labels.isArray() ? labels : List.of());
        data.put("facts", this.jsonSupport.toMap(state.getFactsJson()));
        data.put("completionStatus", state.getCompletionStatus());
        String completionRulesJson = version == null || version.get("completionRulesJson") == null
                ? null
                : String.valueOf(version.get("completionRulesJson"));
        boolean goalReached = this.proposalValidator.requiredFlagsSatisfied(state.getTaskProgressJson(), completionRulesJson);
        ProposalValidator.EpilogueLimit epilogue = this.proposalValidator.evaluateEpilogue(
                goalReached,
                this.committedEventMapper.allTurnEffects(instanceId),
                completionRulesJson
        );
        data.put("maxExtraTurns", epilogue.maxExtraTurns());
        data.put("extraTurnsUsed", epilogue.extraTurnsUsed());
        data.put("extraTurnsRemaining", epilogue.extraTurnsRemaining());
        data.put("canContinue", "active".equals(instance.getLifecycleStatus()) && epilogue.canContinue());
        data.put("recentEvents", this.toEventViews(history.items()));
        data.put("hasEarlierEvents", history.hasMore());
        data.put("nextBeforeSequenceNo", history.nextBeforeSequenceNo());
        return data;
    }

    public Map<String, Object> listEvents(Long instanceId, Integer limit, Integer beforeSequenceNo) {
        Long userId = SecurityUtils.currentUser().getUserId();
        this.requireOwned(instanceId, userId);
        int safeLimit = limit == null || limit <= 0 ? HISTORY_PAGE_SIZE : Math.min(limit, HISTORY_PAGE_SIZE);
        if (beforeSequenceNo != null && beforeSequenceNo < 0) {
            throw new BusinessException("VALIDATION_ERROR", "历史游标不能为负数");
        }
        CommittedEventMapper.EventPage history = this.committedEventMapper.historyPage(instanceId, beforeSequenceNo, safeLimit);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("items", this.toEventViews(history.items()));
        data.put("hasMore", history.hasMore());
        data.put("nextBeforeSequenceNo", history.nextBeforeSequenceNo());
        return data;
    }

    @Transactional
    public Map<String, Object> pause(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwnedLocked(instanceId, userId);
        if (!"active".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "\u4ec5\u8fdb\u884c\u4e2d\u7684\u5b9e\u4f8b\u53ef\u6682\u505c");
        }
        instance.setLifecycleStatus("paused");
        this.learningInstanceMapper.updateLifecycleStatus(instance.getId(), "paused");
        return Map.of("instanceId", instanceId, "lifecycleStatus", "paused");
    }

    @Transactional
    public void resumeIfPaused(Long id) {
        var instance = requireOwnedLocked(id, SecurityUtils.currentUser().getUserId());
        if ("paused".equals(instance.getLifecycleStatus())) {
            learningInstanceMapper.updateLifecycleStatus(id, "active");
        }
    }

    @Transactional
    public Map<String, Object> resume(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwnedLocked(instanceId, userId);
        if (!"paused".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "\u4ec5\u6682\u505c\u4e2d\u7684\u5b9e\u4f8b\u53ef\u6062\u590d");
        }
        instance.setLifecycleStatus("active");
        this.learningInstanceMapper.updateLifecycleStatus(instance.getId(), "active");
        return Map.of("instanceId", instanceId, "lifecycleStatus", "active");
    }

    /** Ends an unfinished practice. History is kept, and a turn still in flight can no longer commit. */
    @Transactional
    public Map<String, Object> abandon(Long instanceId) {
        LearningInstanceEntity instance = this.requireOwnedLocked(instanceId, SecurityUtils.currentUser().getUserId());
        if (!"active".equals(instance.getLifecycleStatus()) && !"paused".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "仅未完成的练习可放弃");
        }
        this.learningInstanceMapper.markAbandoned(instanceId);
        return Map.of("instanceId", instanceId, "lifecycleStatus", "abandoned");
    }

    public Map<String, Object> complete(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        this.worldRuntime.complete(instanceId, userId);
        // The very first summary explains what happens to the corrected sentences.
        Map<String, Object> data = new LinkedHashMap<>(retryFeedback(instanceId));
        data.put("first", learningInstanceMapper.countByUser(userId, "completed") == 1);
        return data;
    }

    public Map<String, Object> retryFeedback(Long instanceId) {
        Long userId = SecurityUtils.currentUser().getUserId();
        LearningInstanceEntity instance = this.requireOwned(instanceId, userId);
        if (!"completed".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "仅已完成情景可生成学习反馈");
        }
        Map<String, Object> existing = this.learningFeedbackMapper.findByInstanceId(instanceId);
        if (existing != null && "generated".equals(existing.get("status"))) return getFeedback(instanceId);
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        List<CommittedEventEntity> events = this.committedEventMapper.allDialogue(instanceId);
        String title = version == null ? "这个情景" : String.valueOf(version.get("title"));
        String goal = version == null || version.get("communicationGoal") == null
                ? ""
                : String.valueOf(version.get("communicationGoal"));
        try {
            this.learningFeedbackService.generateAfterComplete(new LearningFeedbackService.Practice(
                    userId, instanceId, title, goal, instance.getLevel(), events, this.tasks(instanceId)));
        } catch (RuntimeException ex) {
            log.warn("Learning feedback generation failed after complete instanceId={}: {}", instanceId, ex.getMessage());
        }
        return this.getFeedback(instanceId);
    }

    private LearningFeedbackDraft.Tasks tasks(Long instanceId) {
        JsonNode progress = this.jsonSupport.readTree(this.instanceStateMapper.findByInstanceId(instanceId).getTaskProgressJson());
        int done = 0;
        for (JsonNode task : progress) {
            done += task.asBoolean() ? 1 : 0;
        }
        return new LearningFeedbackDraft.Tasks(progress.size(), done, this.learningInstanceMapper.exampleTasks(instanceId).size());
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
        data.put("scores", this.learningFeedbackService.scores(instanceId));
        Object detail = row.get("detailJson");
        data.put("source", detail == null ? null : this.jsonSupport.readTree(String.valueOf(detail)).path("source").asText(null));
        data.put("helpfulMark", row.get("helpfulMark"));
        data.put("disclaimer", LearningFeedbackService.disclaimer());
        return data;
    }

    private LearningInstanceEntity requireOwnedLocked(Long instanceId, Long userId) {
        LearningInstanceEntity instance = this.learningInstanceMapper.lockById(instanceId);
        if (instance == null) {
            throw new BusinessException("NOT_FOUND", "实例不存在");
        }
        if (!instance.getUserId().equals(userId)) {
            throw new BusinessException("FORBIDDEN", "无权访问该实例");
        }
        return instance;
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

