package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.application.AiCalls;
import com.aiworldengine.modules.ai.infrastructure.AiCallMapper;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.shared.text.SensitiveWords;
import com.aiworldengine.modules.instance.infrastructure.*;
import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.modules.runtime.domain.model.TurnCommand;
import com.aiworldengine.modules.runtime.domain.port.InstanceTruthRepository;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorldRuntimeCompletionTest {
    private final LearningInstanceMapper instances = mock(LearningInstanceMapper.class);
    private final InstanceStateMapper states = mock(InstanceStateMapper.class);
    private final ScenarioMapper scenarios = mock(ScenarioMapper.class);
    private final ProposalProvider provider = mock(ProposalProvider.class);
    private final InstanceTruthRepository truth = mock(InstanceTruthRepository.class);
    private final JsonSupport json = new JsonSupport(new ObjectMapper());
    private LearningInstanceEntity instance;
    private InstanceStateEntity state;
    private WorldRuntime runtime;

    @BeforeEach
    void setUp() {
        instance = new LearningInstanceEntity();
        instance.setUserId(7L);
        instance.setScenarioVersionId(3L);
        instance.setLevel("A2");
        instance.setLifecycleStatus("active");
        state = new InstanceStateEntity();
        state.setStateVersion(4);
        state.setTaskProgressJson("{\"receivedKey\":true}");
        state.setFactsJson("{\"room\":405}");
        state.setCompletionStatus("ready_to_complete");
        when(instances.lockById(1L)).thenReturn(instance);
        when(states.findByInstanceId(1L)).thenReturn(state);
        when(scenarios.findVersionBundle(3L)).thenReturn(Map.of("completionRulesJson", "{\"requiredFlags\":[\"receivedKey\"]}"));
        runtime = new WorldRuntime(instances, states, mock(InteractionTurnMapper.class), mock(CommittedEventMapper.class),
                scenarios, provider, new ProposalValidator(json), truth, 
                new AiCalls(mock(AiCallMapper.class), new AiProperties(), mock(SystemSettings.class)), new SensitiveWords(), json);
    }

    @Test
    void completesUsingBoundVersionAndPreservesFactsWithoutCallingAi() {
        runtime.complete(1L, 7L);
        var capture = ArgumentCaptor.forClass(InstanceTruthRepository.CompletionCommand.class);
        verify(truth).complete(capture.capture());
        assertEquals(4, capture.getValue().expectedStateVersion());
        assertEquals(state.getFactsJson(), capture.getValue().factsJson());
        assertEquals("completed", json.readTree(capture.getValue().acceptedEffectsJson()).path("completionStatus").asText());
        verify(scenarios).findVersionBundle(3L);
        verifyNoInteractions(provider);
    }

    @Test
    void tooManyModelAnswersFinishThePracticeWithoutPassingUnlessTheLevelWasPassedBefore() {
        state.setTaskProgressJson("{\"receivedKey\":true,\"a\":true,\"b\":true,\"c\":true}");
        var capture = ArgumentCaptor.forClass(InstanceTruthRepository.CompletionCommand.class);
        when(instances.exampleTasks(1L)).thenReturn(List.of("1", "2"), List.of("1", "2", "3"));
        runtime.complete(1L, 7L);
        runtime.complete(1L, 7L);
        when(instances.levelPassed(1L)).thenReturn(true);
        runtime.complete(1L, 7L);
        verify(truth, times(3)).complete(capture.capture());
        assertEquals(List.of(true, false, true),
                capture.getAllValues().stream().map(InstanceTruthRepository.CompletionCommand::passed).toList());
    }

    @Test
    void staleReadyFlagDoesNotOverrideCurrentTaskRules() {
        state.setTaskProgressJson("{\"receivedKey\":false}");
        assertThrows(BusinessException.class, () -> runtime.complete(1L, 7L));
        verifyNoInteractions(truth, provider);
    }

    @Test
    void rejectsOtherOwner() {
        assertThrows(BusinessException.class, () -> runtime.complete(1L, 8L));
        verifyNoInteractions(truth, provider, states, scenarios);
    }

    @Test
    void rejectsAlreadyCompletedInstance() {
        instance.setLifecycleStatus("completed");
        assertThrows(BusinessException.class, () -> runtime.complete(1L, 7L));
        verifyNoInteractions(truth, provider);
    }

    @Test
    void allowsPausedInstanceWhoseGoalsAreMet() {
        instance.setLifecycleStatus("paused");
        runtime.complete(1L, 7L);
        verify(truth).complete(any());
    }

    @Test
    void rejectsMissingRules() {
        when(scenarios.findVersionBundle(3L)).thenReturn(Map.of());
        assertThrows(BusinessException.class, () -> runtime.complete(1L, 7L));
        verifyNoInteractions(truth, provider);
    }

    @Test
    void whatWasSaidInAnotherLanguageCompletesNothingWhateverTheModelClaims() {
        state.setTaskProgressJson("{\"receivedKey\":false}");
        when(instances.findById(1L)).thenReturn(instance);
        when(scenarios.findVersionBundle(3L)).thenReturn(
                Map.of("completionRulesJson", "{\"requiredFlags\":[\"receivedKey\"]}", "rulesJson", "{}"));
        when(provider.propose(any())).thenReturn(
                new Proposal("Here is your key.", "{\"taskProgress\":{\"receivedKey\":true},\"completionStatus\":\"ready_to_complete\"}", "[]"));
        when(truth.commit(any())).thenReturn(new InstanceTruthRepository.CommitResult(1L, 1, 5));
        assertEquals("in_progress", runtime.handleTurn(new TurnCommand(1L, 7L, "a", "给我钥匙")).completionStatus());
        assertEquals("ready_to_complete", runtime.handleTurn(new TurnCommand(1L, 7L, "b", "My key, please")).completionStatus());
    }
}
