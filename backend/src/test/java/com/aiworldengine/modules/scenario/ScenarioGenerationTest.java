package com.aiworldengine.modules.scenario;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.scenario.application.ScenarioDraft;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper.StoredScenario;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Scenario rows go through a mocked mapper because H2 truncates CAST(json AS CHAR). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:scenario-generation;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=llm"
})
@AutoConfigureMockMvc
class ScenarioGenerationTest {
    private static final String ANSWER = """
            {"title":"At the Bank","summary":"Open an account.","topic":"bank","background":"You are in a bank.",
             "learnerRole":"Customer","aiRole":"Clerk","communicationGoal":"Open an account.","openingText":"Hello!",
             "tasks":[
               {"key":"statedNeed","label":"说明需求","description":"The learner states the need.",
                "example":"I'd like to open an account.","keywords":["open an account"]},
               {"key":"stated need","label":"询问费用","description":"The learner asks about fees.",
                "example":"Is there a fee?","keywords":["fee"]}],
             "prep":[
               {"kind":"word","content":"account","meaning":"账户","note":"I'd like to open an account."},
               {"kind":"word","content":"Account","meaning":"重复"},
               {"kind":"word","content":"100%","meaning":"不合法"},
               {"kind":"video","content":"unknown"},
               {"kind":"culture","content":"带上证件","note":"开户通常需要证件。"}]}
            """;

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    @Autowired private AiProperties ai;
    @MockBean private OpenAiCompatibleChatClient model;
    @MockBean private AdminScenarioMapper scenarios;
    private final Map<String, Object> version = new HashMap<>();
    private String code;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, role VARCHAR(16), status VARCHAR(16));
                INSERT INTO users VALUES(1,'learner','active'),(2,'admin','active');
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), publish_status VARCHAR(32),
                    current_version_id BIGINT);
                CREATE TABLE scenario_versions(id BIGINT PRIMARY KEY, communication_goal VARCHAR(512));
                INSERT INTO scenarios VALUES(50,'At the Bank','draft',51);
                INSERT INTO scenario_versions VALUES(51,'Open an account.');
                CREATE TABLE scenario_preps(scenario_id BIGINT PRIMARY KEY, revision INT DEFAULT 1 NOT NULL);
                CREATE TABLE scenario_prep_items(scenario_id BIGINT NOT NULL, position INT NOT NULL,
                    kind VARCHAR(16) NOT NULL, content VARCHAR(300) NOT NULL, meaning VARCHAR(200), note VARCHAR(500),
                    PRIMARY KEY(scenario_id, position));
                CREATE TABLE vocabulary_words(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT, word VARCHAR(64));
                """);
        doAnswer(call -> {
            Map<String, Object> row = call.getArgument(0);
            code = (String) row.get("code");
            return row.put("id", 50L);
        }).when(scenarios).insertScenario(any());
        doAnswer(call -> {
            version.putAll(call.getArgument(0));
            return call.<Map<String, Object>>getArgument(0).put("id", 51L);
        }).when(scenarios).insertVersion(any());
        when(scenarios.detail(50L)).thenAnswer(call -> {
            var draft = (ScenarioDraft) version.get("draft");
            return new StoredScenario(50L, "draft", 51L, 1, draft.title(), draft.summary(), draft.difficulty(),
                    draft.topic(), draft.background(), draft.learnerRole(), draft.aiRole(), draft.communicationGoal(),
                    draft.openingText(), (String) version.get("rules"), (String) version.get("initialState"),
                    (String) version.get("completionRules"), null, draft.place());
        });
    }

    @AfterEach
    void restoreProvider() {
        ai.setProvider("llm");
    }

    @Test
    void aThemeBecomesAnUnpublishedDraftWithRulesAndUsablePrepMaterial() throws Exception {
        when(model.completeLongJson(anyString(), anyString())).thenReturn(ANSWER);
        generate("admin", "在银行开户", "B1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenario.publishStatus").value("draft"))
                .andExpect(jsonPath("$.data.scenario.draft.difficulty").value("B1"))
                .andExpect(jsonPath("$.data.sample").value(false))
                .andExpect(jsonPath("$.data.prepCount").value(2));

        assertTrue(code.startsWith("ai-"));
        assertEquals("house", ((ScenarioDraft) version.get("draft")).place());
        verify(scenarios, never()).setStatus(anyLong(), anyString());
        assertEquals("{\"taskProgress\":{\"statedNeed\":false,\"task2\":false},\"facts\":{},"
                + "\"completionStatus\":\"in_progress\"}", version.get("initialState"));
        assertEquals("{\"requiredFlags\":[\"statedNeed\",\"task2\"],\"maxExtraTurns\":2}", version.get("completionRules"));
        var rules = json.readTree((String) version.get("rules"));
        assertEquals("询问费用", rules.at("/taskLabels/1/label").asText());
        assertEquals("fee", rules.at("/demoKeywords/task2/0").asText());
        assertEquals(List.of("account", "带上证件"),
                db.queryForList("SELECT content FROM scenario_prep_items ORDER BY position", String.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{\"title\":\"Only a title\"}", "NO_TASKS", "LONG_LABEL"})
    void unusableAnswersCreateNothing(String answer) throws Exception {
        ObjectNode content = (ObjectNode) json.readTree(ANSWER);
        String response = switch (answer) {
            case "NO_TASKS" -> content.set("tasks", json.createArrayNode()).toString();
            case "LONG_LABEL" -> {
                ((ObjectNode) content.at("/tasks/0")).put("label", "长".repeat(41));
                yield content.toString();
            }
            default -> answer;
        };
        when(model.completeLongJson(anyString(), anyString())).thenReturn(response);
        generate("admin", "在银行开户", "B1").andExpect(jsonPath("$.error.code").value("AI_UNAVAILABLE"));
        verify(scenarios, never()).insertScenario(any());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM scenario_preps", Integer.class));
    }

    @Test
    void modelFailuresAreReportedAndLearnersMayNotGenerate() throws Exception {
        generate("learner", "在银行开户", "B1").andExpect(status().isForbidden());
        generate("admin", " ", "B1").andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        generate("admin", "在银行开户", "D1").andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(model);
        when(model.completeLongJson(anyString(), anyString())).thenThrow(new BusinessException("AI_UNAVAILABLE", "timeout"));
        generate("admin", "在银行开户", "B1").andExpect(jsonPath("$.error.code").value("AI_UNAVAILABLE"));
        verify(scenarios, never()).insertScenario(any());
    }

    @Test
    void offlineModeCreatesTheSampleAndSaysSo() throws Exception {
        ai.setProvider("mock");
        generate("admin", "在银行开户", "A2").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sample").value(true))
                .andExpect(jsonPath("$.data.prepCount").value(7))
                .andExpect(jsonPath("$.data.scenario.draft.title").value("Getting a Library Card"));
        verifyNoInteractions(model);
    }

    @Test
    void aNewScenarioTakesTheLeastUsedHouseUnlessTheAdministratorPicksOne() throws Exception {
        when(scenarios.places()).thenReturn(List.of("hotel", "thatch", "house", "house", "mill", "cabin", "row"));
        assertEquals("market", placeAfter(post("/api/v1/admin/scenarios"), null));
        when(scenarios.places()).thenReturn(List.of("house", "library"));
        assertEquals("thatch", placeAfter(post("/api/v1/admin/scenarios"), null));
        assertEquals("library", placeAfter(post("/api/v1/admin/scenarios"), "library"));

        // Saving again without a place keeps the building; a chosen one replaces it.
        when(scenarios.lock(50L)).thenReturn(new AdminScenarioMapper.LockedScenario(51L));
        assertEquals("library", placeAfter(put("/api/v1/admin/scenarios/50"), null));
        assertEquals("station", placeAfter(put("/api/v1/admin/scenarios/50"), "station"));
        save(put("/api/v1/admin/scenarios/50"), "castle")
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        assertEquals("station", ((ScenarioDraft) version.get("draft")).place());
    }

    private String placeAfter(MockHttpServletRequestBuilder request, String place) throws Exception {
        save(request, place).andExpect(status().isOk());
        return ((ScenarioDraft) version.get("draft")).place();
    }

    private ResultActions save(MockHttpServletRequestBuilder request, String place) throws Exception {
        var draft = new ScenarioDraft(51L, "T", "S", "A2", "bank", "B", "L", "A", "G", "Hi", json.readTree("{}"),
                json.readTree("{\"taskProgress\":{\"asked\":false},\"facts\":{},\"completionStatus\":\"in_progress\"}"),
                json.readTree("{\"requiredFlags\":[\"asked\"]}"), place);
        return mvc.perform(request.header("Authorization", "Bearer " + tokens.createToken(2L, "admin", "admin"))
                .contentType("application/json").content(json.writeValueAsString(draft)));
    }

    private ResultActions generate(String role, String theme, String difficulty) throws Exception {
        long user = "admin".equals(role) ? 2 : 1;
        return mvc.perform(post("/api/v1/admin/scenarios/generate")
                .header("Authorization", "Bearer " + tokens.createToken(user, role, role))
                .contentType("application/json")
                .content(json.writeValueAsString(Map.of("theme", theme, "difficulty", difficulty))));
    }
}
