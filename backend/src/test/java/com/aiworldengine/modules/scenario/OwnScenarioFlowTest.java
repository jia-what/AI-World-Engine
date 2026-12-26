package com.aiworldengine.modules.scenario;

import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:own-scenarios;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=llm"
})
@AutoConfigureMockMvc
class OwnScenarioFlowTest {
    private static final String ANSWER = """
            {"title":"国外租车","level":"B1","summary":"Rent a car.","topic":"travel","background":"You are at a car rental desk.",
             "learnerRole":"Traveller","aiRole":"Clerk","communicationGoal":"Rent a small car.","boundary":"只聊租车。",
             "place":"station","room":"counter","focus":"words",
             "openings":{"basic":"Hello!","middle":"Good morning.","high":"Do take a seat."},
             "tasks":[
               {"key":"saidCar","label":"说明车型","description":"说出想要的车。","example":"I'd like a small car."},
               {"key":"askedPrice","label":"询问价格","description":"问到价格。","example":"How much is it?"}],
             "prep":[{"kind":"word","content":"deposit","meaning":"押金","note":"Is there a deposit?","band":"basic"}]}
            """;
    private static final String IDEA = "下周要去国外租车，想先练练";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    @MockBean private OpenAiCompatibleChatClient model;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, username VARCHAR(64), role VARCHAR(16), status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, username, role, status) VALUES(1,'ada','learner','active'),(2,'boss','admin','active'),(3,'ben','learner','active');
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64), title VARCHAR(128), summary VARCHAR(512),
                    difficulty VARCHAR(32), topic VARCHAR(64), place VARCHAR(16), room VARCHAR(16), focus VARCHAR(8),
                    publish_status VARCHAR(32) DEFAULT 'draft', current_version_id BIGINT, created_by BIGINT, owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_versions(id BIGINT PRIMARY KEY AUTO_INCREMENT, scenario_id BIGINT, version_no INT, background VARCHAR(500),
                    learner_role VARCHAR(128), ai_role VARCHAR(128), communication_goal VARCHAR(512), opening_text VARCHAR(600),
                    rules_json VARCHAR(4000), initial_state_json VARCHAR(4000), completion_rules_json VARCHAR(4000), feedback_policy_json VARCHAR(100),
                    FOREIGN KEY(scenario_id) REFERENCES scenarios(id));
                CREATE TABLE scenario_preps(scenario_id BIGINT PRIMARY KEY, revision INT NOT NULL, FOREIGN KEY(scenario_id) REFERENCES scenarios(id));
                CREATE TABLE scenario_prep_items(scenario_id BIGINT, position INT, kind VARCHAR(16), content VARCHAR(300),
                    meaning VARCHAR(200), note VARCHAR(500), band VARCHAR(8), FOREIGN KEY(scenario_id) REFERENCES scenario_preps(scenario_id));
                CREATE TABLE vocabulary_words(id BIGINT, user_id BIGINT, word VARCHAR(64));
                CREATE TABLE learning_instances(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT, scenario_id BIGINT, scenario_version_id BIGINT,
                    level VARCHAR(2), lifecycle_status VARCHAR(16), passed BOOLEAN);
                CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, task_progress_json VARCHAR(500));
                CREATE TABLE study_chapters(id BIGINT, title VARCHAR(20), position INT, revision INT);
                CREATE TABLE study_islands(id BIGINT, chapter_id BIGINT, season VARCHAR(6), title VARCHAR(20));
                CREATE TABLE study_places(scenario_id BIGINT, island_id BIGINT, plot INT);
                CREATE TABLE system_settings(name VARCHAR(32) PRIMARY KEY, setting_value VARCHAR(100));
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE ai_call_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT, kind VARCHAR(16), instance_id BIGINT, turn_id BIGINT,
                    provider VARCHAR(16), status VARCHAR(16), latency_ms INT, prompt_tokens INT, completion_tokens INT, error_summary VARCHAR(64),
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                """);
        when(model.completeLongJson(anyString(), anyString())).thenReturn(ANSWER);
    }

    @Test
    void oneSentenceBecomesAScenarioThatOnlyItsAuthorCanFindAndPractise() throws Exception {
        long id = created(1, IDEA);
        as(1, get("/api/v1/my/scenarios")).andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].title").value("国外租车")).andExpect(jsonPath("$.data.items[0].idea").value(IDEA))
                .andExpect(jsonPath("$.data.items[0].place").value("station")).andExpect(jsonPath("$.data.items[0].room").value("counter"))
                .andExpect(jsonPath("$.data.items[0].open").value(true)).andExpect(jsonPath("$.data.left").value(2));
        as(1, get("/api/v1/scenarios/" + id)).andExpect(jsonPath("$.data.title").value("国外租车"));
        as(1, get("/api/v1/scenarios/" + id + "/prep")).andExpect(jsonPath("$.data.items[0].content").value("deposit"));

        // Nobody else sees it, neither in a list nor by its number.
        as(3, get("/api/v1/my/scenarios")).andExpect(jsonPath("$.data.items", hasSize(0)));
        mvc.perform(get("/api/v1/scenarios")).andExpect(jsonPath("$.data.items", hasSize(0)));
        mvc.perform(get("/api/v1/scenarios/" + id)).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(3, get("/api/v1/scenarios/" + id)).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(3, get("/api/v1/scenarios/" + id + "/prep")).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(3, delete("/api/v1/my/scenarios/" + id)).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(3, body(post("/api/v1/instances"), "{\"scenarioId\":" + id + "}")).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(2, get("/api/v1/admin/study-map")).andExpect(jsonPath("$.data.waiting", hasSize(0)));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM admin_logs", Integer.class));
    }

    @Test
    void rewritingTakesThePlaceOfTheOldOneAndPractisedOnesKeepTheirRecords() throws Exception {
        long first = created(1, IDEA);
        db.update("INSERT INTO learning_instances(user_id, scenario_id) VALUES(1,?)", first);
        long second = json.readTree(as(1, body(post("/api/v1/my/scenarios"), wish("去国外租车，车有划痕要说清楚", first)))
                .andReturn().getResponse().getContentAsString()).at("/data/scenarioId").asLong();
        as(1, get("/api/v1/my/scenarios")).andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].scenarioId").value(second));
        assertEquals("removed", statusOf(first));

        as(1, delete("/api/v1/my/scenarios/" + second)).andExpect(status().isOk());
        assertEquals(List.of(first), db.queryForList("SELECT id FROM scenarios", Long.class));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM scenario_versions", Integer.class));
        as(1, delete("/api/v1/my/scenarios/" + first)).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        as(1, body(post("/api/v1/my/scenarios"), wish(IDEA, first))).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void limitsAndTheSwitchHoldAndOnlyUsableAnswersCount() throws Exception {
        when(model.completeLongJson(anyString(), anyString())).thenReturn("{\"problem\":\"没看出和谁说话\"}");
        for (int i = 0; i < 4; i++) {
            create(1, IDEA).andExpect(jsonPath("$.error.code").value("IDEA_UNCLEAR"));
        }
        ObjectNode rude = (ObjectNode) json.readTree(ANSWER);
        when(model.completeLongJson(anyString(), anyString())).thenReturn(rude.put("summary", "What the fuck.").toString());
        create(1, IDEA).andExpect(jsonPath("$.error.code").value("IDEA_UNCLEAR"));
        when(model.completeLongJson(anyString(), anyString())).thenReturn(ANSWER);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM scenarios", Integer.class));

        for (int i = 0; i < 3; i++) {
            created(1, IDEA);
        }
        create(1, IDEA).andExpect(jsonPath("$.error.code").value("OWN_SCENARIOS_LIMIT"));
        created(3, IDEA);

        db.update("UPDATE ai_call_logs SET created_at = DATEADD('DAY', -2, created_at)");
        db.update("INSERT INTO scenarios(title, owner_id, publish_status, current_version_id) "
                + "SELECT 'x', 1, 'published', MIN(v.id) FROM scenario_versions v, SYSTEM_RANGE(1,7) r GROUP BY r.x");
        create(1, IDEA).andExpect(jsonPath("$.error.code").value("OWN_SCENARIOS_FULL"));

        db.update("INSERT INTO system_settings VALUES('ownScenarios','false')");
        create(3, IDEA).andExpect(jsonPath("$.error.code").value("OWN_SCENARIOS_CLOSED"));
        as(3, get("/api/v1/my/scenarios")).andExpect(jsonPath("$.data.open").value(false)).andExpect(jsonPath("$.data.items", hasSize(1)));
    }

    @Test
    void meaninglessOrRudeSentencesNeverReachTheModel() throws Exception {
        for (String idea : List.of("", "租车", "123456789", "长".repeat(201))) {
            create(1, idea).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        create(1, "I want to talk about fuck and shit").andExpect(jsonPath("$.error.code").value("SENSITIVE_WORD"));
        verifyNoInteractions(model);
        mvc.perform(get("/api/v1/my/scenarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void administratorsSeeWhoWroteItAndMayOnlyTakeItDown() throws Exception {
        long id = created(1, IDEA);
        as(2, get("/api/v1/admin/scenarios")).andExpect(jsonPath("$.data.items", hasSize(0)))
                .andExpect(jsonPath("$.data.counts.all").value(0)).andExpect(jsonPath("$.data.counts.own").value(1));
        as(2, get("/api/v1/admin/scenarios?status=own")).andExpect(jsonPath("$.data.items[0].owner").value("ada"));
        as(2, body(put("/api/v1/admin/scenarios/" + id + "/prep"), "{\"revision\":1,\"items\":[]}"))
                .andExpect(jsonPath("$.error.code").value("SCENARIO_PRIVATE"));
        as(2, delete("/api/v1/admin/scenarios/" + id)).andExpect(jsonPath("$.error.code").value("SCENARIO_IN_USE"));

        db.update("UPDATE scenarios SET publish_status='archived' WHERE id=?", id);
        as(1, get("/api/v1/my/scenarios")).andExpect(jsonPath("$.data.items[0].open").value(false));
        as(1, body(post("/api/v1/instances"), "{\"scenarioId\":" + id + "}"))
                .andExpect(jsonPath("$.error.code").value("SCENARIO_NOT_PUBLISHED"));
        as(1, delete("/api/v1/my/scenarios/" + id)).andExpect(status().isOk());
        assertNull(statusOf(id));
    }

    private String statusOf(long id) {
        return db.queryForList("SELECT publish_status FROM scenarios WHERE id=?", String.class, id).stream().findFirst().orElse(null);
    }

    private long created(long user, String idea) throws Exception {
        return json.readTree(create(user, idea).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .at("/data/scenarioId").asLong();
    }

    private ResultActions create(long user, String idea) throws Exception {
        return as(user, body(post("/api/v1/my/scenarios"), wish(idea, null)));
    }

    private String wish(String idea, Long replaces) {
        return json.createObjectNode().put("idea", idea).put("replaces", replaces).toString();
    }

    private static MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String content) {
        return request.contentType(MediaType.APPLICATION_JSON).content(content);
    }

    private ResultActions as(long user, MockHttpServletRequestBuilder request) throws Exception {
        String role = user == 2 ? "admin" : "learner";
        return mvc.perform(request.header("Authorization", "Bearer " + tokens.createToken(user, "u" + user, role, 0)));
    }
}
