package com.aiworldengine.modules.scenario;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.scenario.application.ScenarioDraft;
import com.aiworldengine.modules.scenario.application.ScenarioDraft.Task;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper.StoredScenario;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Collections;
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

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
            {"level":"B1","summary":"Open an account.","topic":"bank","background":"You are in a bank.",
             "learnerRole":"Customer","aiRole":"Clerk","communicationGoal":"Open an account.","boundary":"只聊开户。",
             "openings":{"basic":"Hello!","middle":"Good morning. How can I help?","high":"Do take a seat."},
             "surprises":["系统正在维护。"," ",7],
             "tasks":[
               {"key":"statedNeed","label":"说明需求","description":"说出想开户。","example":"I'd like to open an account."},
               {"key":"stated need","label":"询问费用","description":"问到费用。","example":"Is there a fee?"}],
             "prep":[
               {"kind":"word","content":"account","meaning":"账户","note":"I'd like to open an account.","band":"basic"},
               {"kind":"word","content":"Account","meaning":"重复"},
               {"kind":"word","content":"100%","meaning":"不合法"},
               {"kind":"video","content":"unknown"},
               {"kind":"culture","content":"带上证件","note":"开户通常需要证件。","band":"expert"}]}
            """;

    private static final String IDEA = "第一次去银行开一个账户";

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
                CREATE TABLE users(id BIGINT PRIMARY KEY, role VARCHAR(16), status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, role, status) VALUES(1,'learner','active'),(2,'admin','active');
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), publish_status VARCHAR(32),
                    current_version_id BIGINT, room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE scenario_versions(id BIGINT PRIMARY KEY, communication_goal VARCHAR(512));
                INSERT INTO scenarios(id, title, publish_status, current_version_id) VALUES(50,'At the Bank','draft',51);
                INSERT INTO scenario_versions VALUES(51,'Open an account.');
                CREATE TABLE scenario_preps(scenario_id BIGINT PRIMARY KEY, revision INT DEFAULT 1 NOT NULL);
                CREATE TABLE scenario_prep_items(scenario_id BIGINT NOT NULL, position INT NOT NULL,
                    kind VARCHAR(16) NOT NULL, content VARCHAR(300) NOT NULL, meaning VARCHAR(200), note VARCHAR(500), band VARCHAR(8),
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
                    (String) version.get("completionRules"), null, draft.place(), draft.focus(),
                    draft.room(), null, null);
        });
    }

    @AfterEach
    void restoreProvider() {
        ai.setProvider("llm");
    }

    @Test
    void oneSentenceBecomesAnUnpublishedDraftWithRulesAndUsablePrepMaterial() throws Exception {
        when(model.completeLongJson(anyString(), anyString())).thenReturn(ANSWER);
        generate("admin", "银行开户", IDEA).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenario.draft.title").value("银行开户"))
                .andExpect(jsonPath("$.data.scenario.draft.openings.high").value("Do take a seat."))
                .andExpect(jsonPath("$.data.scenario.draft.surprises", hasSize(2)))
                .andExpect(jsonPath("$.data.scenario.draft.tasks[1].key").value("task2"))
                .andExpect(jsonPath("$.data.scenario.draft.tasks[1].optional").value(false))
                .andExpect(jsonPath("$.data.scenario.draft.rules").doesNotExist())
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
        assertEquals("[\"open\",\"account\"]", rules.at("/demoKeywords/statedNeed").toString());
        assertEquals("is there a fee", rules.at("/demoKeywords/task2/0").asText());
        assertEquals("只聊开户。", rules.path("boundary").asText());
        assertEquals("Good morning. How can I help?", ((ScenarioDraft) version.get("draft")).openingText());
        assertEquals(List.of("account", "带上证件"),
                db.queryForList("SELECT content FROM scenario_prep_items ORDER BY position", String.class));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM scenario_prep_items WHERE band='basic'", Integer.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{\"title\":\"Only a title\"}", "NO_TASKS", "LONG_LABEL", "NO_HIGH_OPENING", "UNKNOWN_LEVEL"})
    void unusableAnswersCreateNothing(String answer) throws Exception {
        ObjectNode content = (ObjectNode) json.readTree(ANSWER);
        String response = switch (answer) {
            case "NO_TASKS" -> content.set("tasks", json.createArrayNode()).toString();
            case "LONG_LABEL" -> {
                ((ObjectNode) content.at("/tasks/0")).put("label", "长".repeat(41));
                yield content.toString();
            }
            case "NO_HIGH_OPENING" -> {
                ((ObjectNode) content.path("openings")).remove("high");
                yield content.toString();
            }
            case "UNKNOWN_LEVEL" -> content.put("level", "D1").toString();
            default -> answer;
        };
        when(model.completeLongJson(anyString(), anyString())).thenReturn(response);
        generate("admin", "银行开户", IDEA).andExpect(jsonPath("$.error.code").value("AI_UNAVAILABLE"));
        verify(scenarios, never()).insertScenario(any());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM scenario_preps", Integer.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"cinema", "workshop", "trail", "castle"})
    void thePictureTheModelChoosesIsKeptWhenThereIsOne(String room) throws Exception {
        when(model.completeLongJson(anyString(), anyString()))
                .thenReturn(((ObjectNode) json.readTree(ANSWER)).put("room", room).toString());
        generate("admin", "银行开户", IDEA).andExpect(status().isOk());
        assertEquals("castle".equals(room) ? null : room, ((ScenarioDraft) version.get("draft")).room());
    }

    @Test
    void modelFailuresAreReportedAndLearnersMayNotGenerate() throws Exception {
        generate("learner", "银行开户", IDEA).andExpect(status().isForbidden());
        generate("admin", " ", IDEA).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        for (String idea : List.of("", "1", "开一个账户", "12345678901", "12345678开户")) {
            generate("admin", "银行开户", idea).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        for (String title : List.of("111", "银", "？！")) {
            generate("admin", title, IDEA).andExpect(jsonPath("$.error.message").value(ScenarioDraft.TITLE_HINT));
        }
        verifyNoInteractions(model);
        when(model.completeLongJson(anyString(), anyString())).thenThrow(new BusinessException("AI_UNAVAILABLE", "timeout"));
        generate("admin", "银行开户", IDEA).andExpect(jsonPath("$.error.code").value("AI_UNAVAILABLE"));
        verify(scenarios, never()).insertScenario(any());
    }

    @Test
    void anIdeaTheModelCannotUseIsSentBackWithItsReason() throws Exception {
        when(model.completeLongJson(anyString(), anyString())).thenReturn("{\"problem\":\"没看出在哪里、和谁说话\"}");
        generate("admin", "随便", "随便写点什么都可以吧").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("IDEA_UNCLEAR"))
                .andExpect(jsonPath("$.error.message").value("没看出在哪里、和谁说话"));
        verify(scenarios, never()).insertScenario(any());
    }

    @Test
    void offlineModeCreatesTheSampleAndSaysSo() throws Exception {
        ai.setProvider("mock");
        mvc.perform(get("/api/v1/admin/scenarios/generate").header("Authorization", bearerOfAdmin()))
                .andExpect(jsonPath("$.data.sample").value(true));
        generate("admin", "银行开户", IDEA).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sample").value(true))
                .andExpect(jsonPath("$.data.prepCount").value(12))
                .andExpect(jsonPath("$.data.scenario.draft.title").value("办借书证"));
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
        when(scenarios.lock(50L)).thenReturn(new AdminScenarioMapper.LockedScenario(51L, null, "draft"));
        assertEquals("library", placeAfter(put("/api/v1/admin/scenarios/50"), null));
        assertEquals("station", placeAfter(put("/api/v1/admin/scenarios/50"), "station"));
        save(put("/api/v1/admin/scenarios/50"), "castle")
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        assertEquals("station", ((ScenarioDraft) version.get("draft")).place());
    }

    /** The columns hold more than the editor shows. None of it may be lost by saving. */
    @Test
    void editingKeepsTaskKeysAndEverySettingThatHasNoField() throws Exception {
        save(post("/api/v1/admin/scenarios"), "house").andExpect(status().isOk());
        version.put("rules", """
                {"mustStayInRole":true,"forbiddenTopics":["religion"],"taskLabels":[{"key":"asked","label":"旧名称"}],
                 "taskExamples":{"asked":"Is it free?"},"demoKeywords":{"asked":["free","cost"]}}""");
        version.put("initialState", """
                {"taskProgress":{"asked":false,"greeted":false},"facts":{"location":"bank"},"completionStatus":"in_progress"}""");
        version.put("completionRules", "{\"requiredFlags\":[\"asked\"],\"maxExtraTurns\":4}");
        mvc.perform(get("/api/v1/admin/scenarios/50").header("Authorization", bearerOfAdmin()))
                .andExpect(jsonPath("$.data.draft.openings.basic").value("Hi"))
                .andExpect(jsonPath("$.data.draft.tasks[0].label").value("旧名称"))
                .andExpect(jsonPath("$.data.draft.tasks[1].key").value("greeted"))
                .andExpect(jsonPath("$.data.draft.tasks[1].optional").value(true));

        when(scenarios.lock(50L)).thenReturn(new AdminScenarioMapper.LockedScenario(51L, null, "draft"));
        save(put("/api/v1/admin/scenarios/50"), draft(null, List.of(
                new Task("asked", "询问费用", "问到费用", "Is it free?", false),
                new Task(null, "道谢", "说了谢谢", "Thank you for your help.", true)))).andExpect(status().isOk());
        var rules = json.readTree((String) version.get("rules"));
        assertEquals("religion", rules.at("/forbiddenTopics/0").asText());
        assertEquals("{\"asked\":[\"free\",\"cost\"]}", rules.path("demoKeywords").toString());
        assertEquals("道谢", rules.at("/taskLabels/1/label").asText());
        assertEquals("{\"taskProgress\":{\"asked\":false,\"task2\":false},\"facts\":{\"location\":\"bank\"},"
                + "\"completionStatus\":\"in_progress\"}", version.get("initialState"));
        assertEquals("{\"requiredFlags\":[\"asked\"],\"maxExtraTurns\":4}", version.get("completionRules"));
    }

    /** The hotel and the restaurant have a script in offline mode that keywords would switch off. */
    @Test
    void scenariosWithTheirOwnOfflineScriptGetNoKeywordsUntilTheirTasksChange() throws Exception {
        save(post("/api/v1/admin/scenarios"), "house").andExpect(status().isOk());
        version.put("rules", "{}");
        when(scenarios.lock(50L)).thenReturn(new AdminScenarioMapper.LockedScenario(51L, null, "draft"));
        var asked = new Task("asked", "询问", "问到", "Is it free?", false);
        save(put("/api/v1/admin/scenarios/50"), draft(null, List.of(asked))).andExpect(status().isOk());
        assertFalse(json.readTree((String) version.get("rules")).has("demoKeywords"));
        save(put("/api/v1/admin/scenarios/50"), draft(null, List.of(asked, new Task(null, "道谢", "道谢", "Thanks a lot!", false))))
                .andExpect(status().isOk());
        assertEquals("{\"asked\":[\"free\"],\"task2\":[\"thanks\"]}",
                json.readTree((String) version.get("rules")).path("demoKeywords").toString());
    }

    @Test
    void incompleteDraftsAreRejected() throws Exception {
        var asked = new Task("asked", "询问", "问到", "Is it free?", false);
        var good = draft(null, List.of(asked));
        for (ScenarioDraft bad : List.of(
                titled("1"), titled("22"), draft(null, List.of()), draft(null, List.of(new Task("asked", " ", "问到", "Hi", false))),
                draft(null, List.of(new Task("asked", "询问", "问到", "", false))),
                draft(null, Collections.nCopies(7, asked)),
                with(good, Map.of("expert", "Hi", "basic", "Hi"), List.of()),
                with(good, Map.of("basic", "Hi"), List.of("a", "b", "c", "d")))) {
            save(post("/api/v1/admin/scenarios"), bad).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        for (ScenarioDraft bad : List.of(
                with(good, Map.of("high", "Hi"), List.of()),
                draft(null, List.of(new Task("asked", "询问", "问到", "Is it free?", true))))) {
            save(post("/api/v1/admin/scenarios"), bad).andExpect(jsonPath("$.error.code").value("SCENARIO_CONFIG_INVALID"));
        }
        verify(scenarios, never()).insertScenario(any());
    }

    private static ScenarioDraft with(ScenarioDraft draft, Map<String, String> openings, List<String> surprises) {
        return new ScenarioDraft(51L, "Bank", "S", "A2", "bank", "B", "L", "A", "G", openings, "", surprises, draft.tasks(), null, null, null);
    }

    private static ScenarioDraft draft(String place, List<Task> tasks) {
        return new ScenarioDraft(51L, "Bank", "S", "A2", "bank", "B", "L", "A", "G", Map.of("basic", "Hi"), null, null, tasks, place, null, null);
    }

    private static ScenarioDraft titled(String title) {
        return new ScenarioDraft(51L, title, "S", "A2", "bank", "B", "L", "A", "G", Map.of("basic", "Hi"), null, null,
                List.of(new Task("asked", "询问", "问到", "Is it free?", false)), null, null, null);
    }

    private String bearerOfAdmin() {
        return "Bearer " + tokens.createToken(2L, "admin", "admin", 0);
    }

    private String placeAfter(MockHttpServletRequestBuilder request, String place) throws Exception {
        save(request, place).andExpect(status().isOk());
        return ((ScenarioDraft) version.get("draft")).place();
    }

    private ResultActions save(MockHttpServletRequestBuilder request, String place) throws Exception {
        return save(request, draft(place, List.of(new Task("asked", "询问", "问到", "Is it free?", false))));
    }

    private ResultActions save(MockHttpServletRequestBuilder request, ScenarioDraft draft) throws Exception {
        return mvc.perform(request.header("Authorization", bearerOfAdmin())
                .contentType("application/json").content(json.writeValueAsString(draft)));
    }

    private ResultActions generate(String role, String title, String idea) throws Exception {
        long user = "admin".equals(role) ? 2 : 1;
        return mvc.perform(post("/api/v1/admin/scenarios/generate")
                .header("Authorization", "Bearer " + tokens.createToken(user, role, role, 0))
                .contentType("application/json")
                .content(json.writeValueAsString(Map.of("title", title, "idea", idea))));
    }
}
