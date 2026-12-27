package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.ai.application.AiCalls;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.instance.infrastructure.InteractionTurnEntity;
import com.aiworldengine.modules.instance.infrastructure.InteractionTurnMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceEntity;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.runtime.domain.ProposalValidator;
import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.modules.runtime.domain.model.TurnCommand;
import com.aiworldengine.modules.runtime.domain.model.TurnResult;
import com.aiworldengine.modules.runtime.domain.port.InstanceTruthRepository;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.text.EnglishText;
import com.aiworldengine.shared.text.SensitiveWords;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorldRuntime {
    private final LearningInstanceMapper learningInstanceMapper;
    private final InstanceStateMapper instanceStateMapper;
    private final InteractionTurnMapper interactionTurnMapper;
    private final CommittedEventMapper committedEventMapper;
    private final ScenarioMapper scenarioMapper;
    private final ProposalProvider proposalProvider;
    private final ProposalValidator proposalValidator;
    private final InstanceTruthRepository instanceTruthRepository;
    private final AiCalls calls;
    private final SensitiveWords words;
    private final JsonSupport jsonSupport;

    public WorldRuntime(LearningInstanceMapper learningInstanceMapper, InstanceStateMapper instanceStateMapper, InteractionTurnMapper interactionTurnMapper, CommittedEventMapper committedEventMapper, ScenarioMapper scenarioMapper, ProposalProvider proposalProvider, ProposalValidator proposalValidator, InstanceTruthRepository instanceTruthRepository, AiCalls calls, SensitiveWords words, JsonSupport jsonSupport) {
        this.learningInstanceMapper = learningInstanceMapper;
        this.instanceStateMapper = instanceStateMapper;
        this.interactionTurnMapper = interactionTurnMapper;
        this.committedEventMapper = committedEventMapper;
        this.scenarioMapper = scenarioMapper;
        this.proposalProvider = proposalProvider;
        this.proposalValidator = proposalValidator;
        this.instanceTruthRepository = instanceTruthRepository;
        this.calls = calls;
        this.words = words;
        this.jsonSupport = jsonSupport;
    }

    @org.springframework.beans.factory.annotation.Value("${app.ai.timeout-ms:30000}")
    private long aiTimeoutMs = 30000;

    public TurnResult handleTurn(TurnCommand command) {
        LearningInstanceEntity instance = this.requireOwnedInstance(command.instanceId(), command.userId());
        InteractionTurnEntity turn = this.interactionTurnMapper.findByClientKey(command.instanceId(), command.clientTurnKey());
        if (turn != null) {
            if (!java.util.Objects.equals(turn.getInputText(), command.inputText())) {
                throw new BusinessException("IDEMPOTENCY_CONFLICT", "同一提交编号不能使用不同内容");
            }
            if ("committed".equals(turn.getStatus())) return this.rebuildCommittedResult(turn);
        }
        if (!"active".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("INSTANCE_NOT_ACTIVE", "当前实例不可互动");
        }
        words.check(command.inputText());
        String token = java.util.UUID.randomUUID().toString();
        if (turn == null) {
            turn = new InteractionTurnEntity();
            turn.setInstanceId(command.instanceId());
            turn.setUserId(command.userId());
            turn.setClientTurnKey(command.clientTurnKey());
            turn.setStatus("processing");
            turn.setInputText(command.inputText());
            turn.setAttemptToken(token);
            try {
                this.interactionTurnMapper.insert(turn);
            } catch (DuplicateKeyException ex) {
                // Re-read the winning insert; it owns the unique client key.
                return handleTurn(command);
            }
        } else {
            int lease = (int) Math.min(Integer.MAX_VALUE, Math.max(180L, aiTimeoutMs / 1000 * 2 + 30));
            if (this.interactionTurnMapper.claimRetry(turn.getId(), token, lease) != 1) {
                InteractionTurnEntity latest = this.interactionTurnMapper.findByClientKey(command.instanceId(), command.clientTurnKey());
                if (latest != null && "committed".equals(latest.getStatus())) return rebuildCommittedResult(latest);
                throw new BusinessException("TURN_PROCESSING", "本次提交仍在处理中，请稍后确认");
            }
            turn.setAttemptToken(token);
        }
        try {
            return processClaimedTurn(command, instance, turn);
        } catch (RuntimeException ex) {
            String code = ex instanceof BusinessException business ? business.getCode() : "TURN_RETRYABLE";
            try {
                // A late worker cannot fail a newer attempt, or a transaction already committed.
                this.interactionTurnMapper.markFailed(turn.getId(), code, "本次处理未成功，请重试或修改输入", token);
            } catch (RuntimeException unavailable) {
                // A database outage can leave processing behind; its lease allows later recovery.
            }
            if (ex instanceof BusinessException business) throw business;
            throw new BusinessException("TURN_RETRYABLE", "提交结果暂时无法确认，请使用原提交重试");
        }
    }

    private String buildScenarioContext(Map<String, Object> version, String completionRules, LearningInstanceEntity instance) {
        var context = jsonSupport.objectNode();
        var savedRules = jsonSupport.readTree((String) version.get("rulesJson"));
        if (savedRules != null && savedRules.isObject()) {
            savedRules.fields().forEachRemaining(rule -> context.set(rule.getKey(), rule.getValue()));
            // Display names, opening lines and hint examples are for learners, not instructions for the model.
            context.remove(java.util.List.of("taskLabels", "taskExamples", "openings", "surprises"));
            // One incident per practice, the same in every turn. Beginners have enough to do without.
            var surprises = savedRules.path("surprises");
            if (!surprises.isEmpty() && DialogueLevel.of(instance.getLevel()).compareTo(DialogueLevel.B1) >= 0) {
                context.set("surprise", surprises.get((int) (instance.getId() % surprises.size())));
            }
        }
        context.put("background", (String) version.get("background"));
        context.put("learnerRole", (String) version.get("learnerRole"));
        context.put("aiRole", (String) version.get("aiRole"));
        context.put("communicationGoal", (String) version.get("communicationGoal"));
        context.set("completionConditions", jsonSupport.readTree(completionRules));
        return jsonSupport.write(context);
    }

    private TurnResult processClaimedTurn(TurnCommand command, LearningInstanceEntity instance, InteractionTurnEntity turn) {
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(command.instanceId());
        if (state == null) throw new BusinessException("NOT_FOUND", "实例状态不存在");
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        if (version == null || version.isEmpty()) throw new BusinessException("NOT_FOUND", "情景版本不存在");
        String rules = version.get("completionRulesJson") == null ? null : String.valueOf(version.get("completionRulesJson"));
        ProposalValidator.EpilogueLimit epilogue = this.evaluateEpilogue(command.instanceId(), state, rules);
        if (epilogue.goalReached() && !epilogue.canContinue()) {
            throw new BusinessException("GOAL_REACHED", "沟通目标已达成，补充互动已用完，请完成情景");
        }
        Proposal proposal;
        try {
            var context = new ProposalProvider.ProposalContext(command.instanceId(),
                    buildScenarioContext(version, rules, instance), buildCurrentStateJson(state),
                    buildRecentEventsJson(command.instanceId()), command.inputText(), DialogueLevel.of(instance.getLevel()));
            Proposal answer = calls.run(AiCalls.Kind.TURN, new AiCalls.Caller(command.userId(), command.instanceId(), turn.getId()),
                    () -> this.proposalProvider.propose(context));
            // The model is told that only English counts. This makes sure of it.
            proposal = answer == null || answer.presentationText() == null ? answer : new Proposal(
                    words.cover(answer.presentationText()),
                    EnglishText.isEnglish(command.inputText()) ? answer.candidateEffectsJson() : "{}",
                    answer.lightweightHintsJson());
        } catch (RuntimeException ex) {
            if (ex instanceof BusinessException business) throw business;
            throw new BusinessException("AI_UNAVAILABLE", "模型服务暂时不可用，请重试");
        }
        ProposalValidator.ValidatedEffects validated = this.proposalValidator.validate(proposal,
                state.getTaskProgressJson(), state.getFactsJson(), rules);
        List<String> responseEffects = new java.util.ArrayList<>(this.committedEventMapper.allTurnEffects(command.instanceId()));
        responseEffects.add(validated.acceptedEffectsJson());
        ProposalValidator.EpilogueLimit after = this.proposalValidator.evaluateEpilogue(
                this.proposalValidator.requiredFlagsSatisfied(validated.taskProgressJson(), rules), responseEffects, rules);
        InstanceTruthRepository.CommitResult committed = this.instanceTruthRepository.commit(
                new InstanceTruthRepository.CommitCommand(command.instanceId(), turn.getId(), state.getStateVersion(),
                        state.getStateVersion() + 1, validated.taskProgressJson(), validated.factsJson(),
                        validated.completionStatus(), "TURN_COMMITTED", command.inputText(), validated.presentationText(),
                        validated.acceptedEffectsJson(), turn.getAttemptToken()));
        return this.toTurnResult(turn.getId(), committed.stateVersion(), validated.presentationText(),
                validated.taskProgressJson(), validated.factsJson(), validated.completionStatus(), validated.lightweightHintsJson(), after);
    }

    @Transactional
    public void complete(Long instanceId, Long userId) {
        LearningInstanceEntity instance = this.learningInstanceMapper.lockById(instanceId);
        if (instance == null) {
            throw new BusinessException("NOT_FOUND", "实例不存在");
        }
        if (!instance.getUserId().equals(userId)) {
            throw new BusinessException("FORBIDDEN", "无权访问该实例");
        }
        if (!"active".equals(instance.getLifecycleStatus()) && !"paused".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("CONFLICT", "当前生命周期不可完成");
        }
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(instanceId);
        if (state == null) {
            throw new BusinessException("NOT_FOUND", "实例状态不存在");
        }
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        if (version == null || version.get("completionRulesJson") == null) {
            throw new BusinessException("CONFLICT", "情景完成规则不存在");
        }
        if (!this.proposalValidator.requiredFlagsSatisfied(state.getTaskProgressJson(),
                String.valueOf(version.get("completionRulesJson")))) {
            throw new BusinessException("CONFLICT", "任务尚未满足完成条件");
        }
        ObjectNode effects = this.jsonSupport.objectNode();
        JsonNode tasks = this.jsonSupport.readTree(state.getTaskProgressJson());
        boolean passed = this.learningInstanceMapper.exampleTasks(instanceId).size() 
                <= PassRule.exampleLimit(tasks, DialogueLevel.of(instance.getLevel()))
                || this.learningInstanceMapper.levelPassed(instanceId);
        effects.set("taskProgress", tasks);
        effects.set("facts", this.jsonSupport.readTree(state.getFactsJson()));
        effects.put("completionStatus", "completed");
        this.instanceTruthRepository.complete(new InstanceTruthRepository.CompletionCommand(
                instanceId, state.getStateVersion(), state.getTaskProgressJson(), state.getFactsJson(),
                this.jsonSupport.write(effects), passed));
    }

    private LearningInstanceEntity requireOwnedInstance(Long instanceId, Long userId) {
        LearningInstanceEntity instance = this.learningInstanceMapper.findById(instanceId);
        if (instance == null) {
            throw new BusinessException("NOT_FOUND", "\u5b9e\u4f8b\u4e0d\u5b58\u5728");
        }
        if (!instance.getUserId().equals(userId)) {
            throw new BusinessException("FORBIDDEN", "\u65e0\u6743\u8bbf\u95ee\u8be5\u5b9e\u4f8b");
        }
        return instance;
    }

    private String buildCurrentStateJson(InstanceStateEntity state) {
        ObjectNode node = this.jsonSupport.objectNode();
        node.set("taskProgress", this.jsonSupport.readTree(state.getTaskProgressJson()));
        node.set("facts", this.jsonSupport.readTree(state.getFactsJson()));
        node.put("completionStatus", state.getCompletionStatus());
        return this.jsonSupport.write(node);
    }

    private String buildRecentEventsJson(Long instanceId) {
        List<CommittedEventEntity> events = this.committedEventMapper.recentDialogue(instanceId, 10);
        List rows = events.stream().map(event -> {
            LinkedHashMap<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("sequenceNo", event.getSequenceNo());
            row.put("inputText", event.getInputText());
            row.put("presentationText", event.getPresentationText());
            return row;
        }).collect(Collectors.toList());
        return this.jsonSupport.write(rows);
    }

    private ProposalValidator.EpilogueLimit evaluateEpilogue(Long instanceId, InstanceStateEntity state, String completionRulesJson) {
        boolean goalReached = this.proposalValidator.requiredFlagsSatisfied(state.getTaskProgressJson(), completionRulesJson);
        List<String> accepted = this.committedEventMapper.allTurnEffects(instanceId);
        return this.proposalValidator.evaluateEpilogue(goalReached, accepted, completionRulesJson);
    }

    private TurnResult toTurnResult(
            Long turnId,
            Integer stateVersion,
            String presentationText,
            String taskProgressJson,
            String factsJson,
            String completionStatus,
            String lightweightHintsJson,
            ProposalValidator.EpilogueLimit epilogue
    ) {
        return new TurnResult(
                turnId,
                "committed",
                stateVersion,
                presentationText,
                taskProgressJson,
                factsJson,
                completionStatus,
                lightweightHintsJson,
                epilogue.extraTurnsRemaining(),
                epilogue.canContinue()
        );
    }

    private TurnResult rebuildCommittedResult(InteractionTurnEntity turn) {
        CommittedEventEntity event = this.committedEventMapper.findById(turn.getCommittedEventId());
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(turn.getInstanceId());
        if (event == null || state == null) {
            throw new BusinessException("CONFLICT", "幂等回合数据不完整");
        }
        LearningInstanceEntity instance = this.learningInstanceMapper.findById(turn.getInstanceId());
        String rules = null;
        if (instance != null) {
            Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
            if (version != null && version.get("completionRulesJson") != null) {
                rules = String.valueOf(version.get("completionRulesJson"));
            }
        }
        ProposalValidator.EpilogueLimit limit = this.evaluateEpilogue(turn.getInstanceId(), state, rules);
        if (instance == null || !"active".equals(instance.getLifecycleStatus())) {
            limit = new ProposalValidator.EpilogueLimit(limit.maxExtraTurns(), limit.extraTurnsUsed(),
                    limit.extraTurnsRemaining(), limit.goalReached(), false);
        }
        return this.toTurnResult(
                turn.getId(),
                state.getStateVersion(),
                event.getPresentationText(),
                state.getTaskProgressJson(),
                state.getFactsJson(),
                state.getCompletionStatus(),
                "[]",
                limit
        );
    }
}

