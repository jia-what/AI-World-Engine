package com.aiworldengine.modules.scenario;

import com.aiworldengine.modules.instance.application.InstanceApplicationService;
import com.aiworldengine.modules.instance.infrastructure.AiCallLogMapper;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.instance.infrastructure.InteractionTurnMapper;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceEntity;
import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.runtime.domain.ProposalValidator;
import com.aiworldengine.modules.runtime.domain.WorldRuntime;
import com.aiworldengine.modules.runtime.domain.model.TurnCommand;
import com.aiworldengine.modules.runtime.domain.port.InstanceTruthRepository;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.modules.scenario.application.ScenarioAdminService;
import com.aiworldengine.modules.scenario.application.ScenarioDraft;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.AuthUserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** H2 truncates CAST(json AS CHAR), so the scenario version is supplied by a mocked mapper here. */
class TaskLabelTest {
    private static final String RULES =
            "{\"mustStayInRole\":true,\"taskLabels\":[{\"key\":\"providedName\",\"label\":\"告知预订姓名\"}]}";

    private final JsonSupport json = new JsonSupport(new ObjectMapper());
    private final LearningInstanceMapper instances = mock(LearningInstanceMapper.class);
    private final InstanceStateMapper states = mock(InstanceStateMapper.class);
    private final CommittedEventMapper events = mock(CommittedEventMapper.class);
    private final ScenarioMapper scenarios = mock(ScenarioMapper.class);

    @BeforeEach
    void setUp() {
        var principal = new AuthUserPrincipal(7L, "learner", "learner", "", true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        var instance = new LearningInstanceEntity();
        instance.setId(1L);
        instance.setUserId(7L);
        instance.setScenarioVersionId(3L);
        instance.setLifecycleStatus("active");
        var state = new InstanceStateEntity();
        state.setStateVersion(0);
        state.setTaskProgressJson("{\"providedName\":false}");
        state.setFactsJson("{}");
        state.setCompletionStatus("in_progress");
        when(instances.findById(1L)).thenReturn(instance);
        when(states.findByInstanceId(1L)).thenReturn(state);
        when(events.historyPage(eq(1L), isNull(), anyInt()))
                .thenReturn(new CommittedEventMapper.EventPage(List.of(), false, null));
        useRules(RULES);
    }

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    private void useRules(String rules) {
        when(scenarios.findVersionBundle(3L)).thenReturn(Map.of(
                "place", "hotel", "rulesJson", rules, "completionRulesJson", "{\"requiredFlags\":[\"providedName\"]}"));
    }

    @Test
    void learnersReceiveTaskNamesButNoOtherRule() {
        var service = new InstanceApplicationService(instances, states, events, null, scenarios,
                new ProposalValidator(json), null, json, null);
        var detail = json.readTree(json.write(service.getDetail(1L)));
        assertEquals("告知预订姓名", detail.path("taskLabels").path(0).path("label").asText());
        assertEquals(1, detail.path("taskLabels").size());
        assertEquals("hotel", detail.path("place").asText());

        assertFalse(detail.toString().contains("mustStayInRole"));

        for (String older : new String[]{"{}", "{\"taskLabels\":\"broken\"}"}) {
            useRules(older);
            detail = json.readTree(json.write(service.getDetail(1L)));
            assertTrue(detail.path("taskLabels").isArray() && detail.path("taskLabels").isEmpty());
        }
    }

    @Test
    void modelReceivesTheRulesWithoutDisplayNames() {
        var provider = mock(ProposalProvider.class);
        when(provider.propose(any())).thenThrow(new BusinessException("AI_UNAVAILABLE", "stop"));
        var runtime = new WorldRuntime(instances, states, mock(InteractionTurnMapper.class), events, scenarios, provider,
                new ProposalValidator(json), mock(InstanceTruthRepository.class), mock(AiCallLogMapper.class), json);
        assertThrows(BusinessException.class, () -> runtime.handleTurn(new TurnCommand(1L, 7L, "key", "Hello")));
        var context = ArgumentCaptor.forClass(ProposalProvider.ProposalContext.class);
        verify(provider).propose(context.capture());
        var sent = json.readTree(context.getValue().scenarioRulesJson());
        assertTrue(sent.path("mustStayInRole").asBoolean());
        assertFalse(sent.has("taskLabels"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "[\"providedName\"]", "[{\"key\":\"unknownTask\",\"label\":\"名称\"}]",
            "[{\"key\":\"providedName\",\"label\":\" \"}]", "[{\"key\":\"providedName\",\"label\":1}]",
            "[{\"key\":\"providedName\",\"label\":\"甲\"},{\"key\":\"providedName\",\"label\":\"乙\"}]",
            "[{\"key\":\"providedName\",\"label\":\"一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十一\"}]"
    })
    void adminCannotSaveUnusableTaskNames(String labels) {
        assertEquals("SCENARIO_CONFIG_INVALID", editResult("{\"taskLabels\":" + labels + "}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"taskLabels\":[]}", RULES})
    void taskNamesAreOptionalAndValidOnesAreAccepted(String rules) {
        // Validation passed when the service goes on to look up the (absent) scenario.
        assertEquals("NOT_FOUND", editResult(rules));
    }

    private String editResult(String rules) {
        var admin = new ScenarioAdminService(mock(AdminScenarioMapper.class), json, null);
        var draft = new ScenarioDraft(1L, "T", "S", "A2", "hotel", "B", "L", "A", "G", "Hi", json.readTree(rules),
                json.readTree("{\"taskProgress\":{\"providedName\":false},\"facts\":{},\"completionStatus\":\"in_progress\"}"),
                json.readTree("{\"requiredFlags\":[\"providedName\"]}"), null);
        return assertThrows(BusinessException.class, () -> admin.edit(9L, draft)).getCode();
    }
}
