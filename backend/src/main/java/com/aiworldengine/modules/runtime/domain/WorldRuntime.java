package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.instance.infrastructure.AiCallLogMapper;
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
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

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
    private final AiCallLogMapper aiCallLogMapper;
    private final JsonSupport jsonSupport;

    public WorldRuntime(LearningInstanceMapper learningInstanceMapper, InstanceStateMapper instanceStateMapper, InteractionTurnMapper interactionTurnMapper, CommittedEventMapper committedEventMapper, ScenarioMapper scenarioMapper, ProposalProvider proposalProvider, ProposalValidator proposalValidator, InstanceTruthRepository instanceTruthRepository, AiCallLogMapper aiCallLogMapper, JsonSupport jsonSupport) {
        this.learningInstanceMapper = learningInstanceMapper;
        this.instanceStateMapper = instanceStateMapper;
        this.interactionTurnMapper = interactionTurnMapper;
        this.committedEventMapper = committedEventMapper;
        this.scenarioMapper = scenarioMapper;
        this.proposalProvider = proposalProvider;
        this.proposalValidator = proposalValidator;
        this.instanceTruthRepository = instanceTruthRepository;
        this.aiCallLogMapper = aiCallLogMapper;
        this.jsonSupport = jsonSupport;
    }

    public TurnResult handleTurn(TurnCommand command) {
        InstanceTruthRepository.CommitResult commitResult;
        ProposalValidator.ValidatedEffects validated;
        Proposal proposal;
        LearningInstanceEntity instance = this.requireOwnedInstance(command.instanceId(), command.userId());
        if (!"active".equals(instance.getLifecycleStatus())) {
            throw new BusinessException("INSTANCE_NOT_ACTIVE", "\u5f53\u524d\u5b9e\u4f8b\u4e0d\u53ef\u4e92\u52a8");
        }
        InteractionTurnEntity existing = this.interactionTurnMapper.findByClientKey(command.instanceId(), command.clientTurnKey());
        if (existing != null && "committed".equals(existing.getStatus()) && existing.getCommittedEventId() != null) {
            return this.rebuildCommittedResult(existing);
        }
        if (existing != null && "processing".equals(existing.getStatus())) {
            throw new BusinessException("CONFLICT", "\u76f8\u540c\u56de\u5408\u6b63\u5728\u5904\u7406\u4e2d\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }
        InteractionTurnEntity turn = existing;
        if (turn == null) {
            turn = new InteractionTurnEntity();
            turn.setInstanceId(command.instanceId());
            turn.setUserId(command.userId());
            turn.setClientTurnKey(command.clientTurnKey());
            turn.setStatus("processing");
            turn.setInputText(command.inputText());
            try {
                this.interactionTurnMapper.insert(turn);
            }
            catch (DuplicateKeyException ex) {
                InteractionTurnEntity raced = this.interactionTurnMapper.findByClientKey(command.instanceId(), command.clientTurnKey());
                if (raced != null && "committed".equals(raced.getStatus())) {
                    return this.rebuildCommittedResult(raced);
                }
                throw new BusinessException("DUPLICATE_TURN", "\u56de\u5408\u5e42\u7b49\u952e\u51b2\u7a81");
            }
        } else if ("failed".equals(turn.getStatus())) {
            this.interactionTurnMapper.reopenForRetry(turn.getId());
            turn.setStatus("processing");
        }
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(command.instanceId());
        if (state == null) {
            throw new BusinessException("NOT_FOUND", "\u5b9e\u4f8b\u72b6\u6001\u4e0d\u5b58\u5728");
        }
        Map<String, Object> version = this.scenarioMapper.findVersionBundle(instance.getScenarioVersionId());
        if (version == null || version.isEmpty()) {
            throw new BusinessException("NOT_FOUND", "\u60c5\u666f\u7248\u672c\u4e0d\u5b58\u5728");
        }
        String currentStateJson = this.buildCurrentStateJson(state);
        String recentEventsJson = this.buildRecentEventsJson(command.instanceId());
        long started = System.currentTimeMillis();
        try {
            proposal = this.proposalProvider.propose(new ProposalProvider.ProposalContext(command.instanceId(), String.valueOf(version.get("rulesJson")), currentStateJson, recentEventsJson, command.inputText()));
            this.aiCallLogMapper.insert(turn.getId(), command.instanceId(), this.proposalProvider.getClass().getSimpleName(), "success", (int)(System.currentTimeMillis() - started), null);
        }
        catch (BusinessException ex) {
            this.aiCallLogMapper.insert(turn.getId(), command.instanceId(), this.proposalProvider.getClass().getSimpleName(), "failed", (int)(System.currentTimeMillis() - started), ex.getMessage());
            this.interactionTurnMapper.markFailed(turn.getId(), ex.getCode(), ex.getMessage());
            throw ex;
        }
        catch (RuntimeException ex) {
            this.aiCallLogMapper.insert(turn.getId(), command.instanceId(), this.proposalProvider.getClass().getSimpleName(), "failed", (int)(System.currentTimeMillis() - started), ex.getMessage());
            this.interactionTurnMapper.markFailed(turn.getId(), "AI_UNAVAILABLE", "\u6a21\u578b\u8c03\u7528\u5931\u8d25");
            throw new BusinessException("AI_UNAVAILABLE", "\u6a21\u578b\u670d\u52a1\u6682\u65f6\u4e0d\u53ef\u7528\uff0c\u8bf7\u91cd\u8bd5");
        }
        try {
            validated = this.proposalValidator.validate(proposal, state.getTaskProgressJson(), state.getFactsJson());
        }
        catch (BusinessException ex) {
            this.interactionTurnMapper.markFailed(turn.getId(), ex.getCode(), ex.getMessage());
            throw ex;
        }
        try {
            commitResult = this.instanceTruthRepository.commit(new InstanceTruthRepository.CommitCommand(command.instanceId(), turn.getId(), state.getStateVersion(), state.getStateVersion() + 1, validated.taskProgressJson(), validated.factsJson(), validated.completionStatus(), "TURN_COMMITTED", command.inputText(), validated.presentationText(), validated.acceptedEffectsJson()));
        }
        catch (BusinessException ex) {
            this.interactionTurnMapper.markFailed(turn.getId(), ex.getCode(), ex.getMessage());
            throw ex;
        }
        return new TurnResult(turn.getId(), "committed", commitResult.stateVersion(), validated.presentationText(), validated.taskProgressJson(), validated.factsJson(), validated.completionStatus(), validated.lightweightHintsJson());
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
        List<CommittedEventEntity> events = this.committedEventMapper.listByInstance(instanceId, 10);
        List rows = events.stream().map(event -> {
            LinkedHashMap<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("sequenceNo", event.getSequenceNo());
            row.put("inputText", event.getInputText());
            row.put("presentationText", event.getPresentationText());
            return row;
        }).collect(Collectors.toList());
        return this.jsonSupport.write(rows);
    }

    private TurnResult rebuildCommittedResult(InteractionTurnEntity turn) {
        CommittedEventEntity event = this.committedEventMapper.findById(turn.getCommittedEventId());
        InstanceStateEntity state = this.instanceStateMapper.findByInstanceId(turn.getInstanceId());
        if (event == null || state == null) {
            throw new BusinessException("CONFLICT", "\u5e42\u7b49\u56de\u5408\u6570\u636e\u4e0d\u5b8c\u6574");
        }
        return new TurnResult(turn.getId(), "committed", state.getStateVersion(), event.getPresentationText(), state.getTaskProgressJson(), state.getFactsJson(), state.getCompletionStatus(), "[]");
    }
}

