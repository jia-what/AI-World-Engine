package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.instance.infrastructure.InteractionTurnMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.runtime.domain.port.InstanceTruthRepository;
import com.aiworldengine.shared.error.BusinessException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MyBatisInstanceTruthRepository
implements InstanceTruthRepository {
    private final InstanceStateMapper instanceStateMapper;
    private final CommittedEventMapper committedEventMapper;
    private final InteractionTurnMapper interactionTurnMapper;
    private final LearningInstanceMapper learningInstanceMapper;

    public MyBatisInstanceTruthRepository(InstanceStateMapper instanceStateMapper, CommittedEventMapper committedEventMapper, InteractionTurnMapper interactionTurnMapper, LearningInstanceMapper learningInstanceMapper) {
        this.instanceStateMapper = instanceStateMapper;
        this.committedEventMapper = committedEventMapper;
        this.interactionTurnMapper = interactionTurnMapper;
        this.learningInstanceMapper = learningInstanceMapper;
    }

    @Override
    @Transactional
    public InstanceTruthRepository.CommitResult commit(InstanceTruthRepository.CommitCommand command) {
        int updated = this.instanceStateMapper.updateIfVersionMatch(command.instanceId(), command.expectedStateVersion(), command.newStateVersion(), command.taskProgressJson(), command.factsJson(), command.completionStatus());
        if (updated != 1) {
            throw new BusinessException("CONFLICT", "\u72b6\u6001\u7248\u672c\u51b2\u7a81\uff0c\u8bf7\u5237\u65b0\u540e\u91cd\u8bd5");
        }
        int nextSequence = this.committedEventMapper.maxSequenceNo(command.instanceId()) + 1;
        CommittedEventEntity event = new CommittedEventEntity();
        event.setInstanceId(command.instanceId());
        event.setTurnId(command.turnId());
        event.setSequenceNo(nextSequence);
        event.setEventType(command.eventType());
        event.setInputText(command.inputText());
        event.setPresentationText(command.presentationText());
        event.setAcceptedEffectsJson(command.acceptedEffectsJson());
        event.setStateVersionAfter(command.newStateVersion());
        this.committedEventMapper.insert(event);
        this.interactionTurnMapper.markCommitted(command.turnId(), event.getId());
        this.learningInstanceMapper.touchLastInteracted(command.instanceId());
        return new InstanceTruthRepository.CommitResult(event.getId(), nextSequence, command.newStateVersion());
    }
}

