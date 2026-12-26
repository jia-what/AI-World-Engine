package com.aiworldengine.modules.study.application;

import com.aiworldengine.modules.instance.infrastructure.LearningInstanceMapper;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** H2 truncates CAST(json AS CHAR), so the scenario version comes from a mocked mapper. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:practice-level;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class PracticeLevelFlowTest {
    private static final String STEP = "/api/v1/study-map/10";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private JwtTokenService tokens;
    @Autowired private LearningInstanceMapper instances;
    @MockBean private ScenarioMapper scenarios;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, status) VALUES(1,'active');
                CREATE TABLE study_chapters(id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(20), position INT, revision INT DEFAULT 1);
                CREATE TABLE study_islands(id BIGINT PRIMARY KEY AUTO_INCREMENT, chapter_id BIGINT, season VARCHAR(6), title VARCHAR(20));
                CREATE TABLE study_places(scenario_id BIGINT PRIMARY KEY, island_id BIGINT, plot INT, UNIQUE(island_id, plot));
                CREATE TABLE scenarios(id BIGINT, title VARCHAR(128), publish_status VARCHAR(32), current_version_id BIGINT, place VARCHAR(16), room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_versions(id BIGINT, communication_goal VARCHAR(100), rules_json VARCHAR(100));
                CREATE TABLE scenario_prep_items(scenario_id BIGINT);
                CREATE TABLE learning_instances(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT, scenario_id BIGINT,
                    scenario_version_id BIGINT, level VARCHAR(2) NOT NULL, lifecycle_status VARCHAR(32), passed BOOLEAN,
                    started_at DATETIME, last_interacted_at DATETIME, completed_at DATETIME, abandoned_at DATETIME);
                CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, state_version INT, task_progress_json VARCHAR(100),
                    facts_json VARCHAR(100), completion_status VARCHAR(32));
                CREATE TABLE committed_events(id BIGINT PRIMARY KEY AUTO_INCREMENT, instance_id BIGINT, turn_id BIGINT,
                    sequence_no INT, event_type VARCHAR(64), input_text VARCHAR(100), presentation_text VARCHAR(100),
                    accepted_effects_json VARCHAR(100), state_version_after INT);
                INSERT INTO study_chapters(title, position) VALUES('启程',1);
                INSERT INTO study_islands(chapter_id, season, title) VALUES(1,'spring','湖畔绿野'),(1,'summer','椰风海湾'),
                    (1,'autumn','红叶山谷'),(1,'winter','雪原小镇');
                INSERT INTO study_places VALUES(10,1,1),(20,2,1);
                INSERT INTO scenarios(id, title, publish_status, current_version_id, place) VALUES(10,'Hotel','published',11,'hotel'),(20,'Cafe','published',22,'coffee');
                INSERT INTO scenario_versions VALUES(11,'Check in','{}'),(22,'Order','{}');
                ALTER TABLE scenarios ADD COLUMN focus VARCHAR(8);
                """);
        when(scenarios.findCurrentVersionBundle(10L)).thenReturn(Map.of("scenarioId", 10L, "versionId", 11L,
                "currentVersionId", 11L, "publishStatus", "published", "difficulty", "C2", "openingText", "Welcome",
                "rulesJson", "{\"openings\":{\"basic\":\"Hi there\"}}",
                "initialStateJson", "{\"taskProgress\":{\"named\":false},\"facts\":{},\"completionStatus\":\"in_progress\"}"));
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String body) throws Exception {
        request.header("Authorization", "Bearer " + tokens.createToken(1L, "learner", "learner", 0));
        if (body != null) {
            request.contentType("application/json").content(body);
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsString());
    }

    private long enter(String level) throws Exception {
        return call(post(STEP), level == null ? null : "{\"level\":\"" + level + "\"}").path("data").asLong();
    }

    private JsonNode step(int index) throws Exception {
        // Each house on an island of its own
        return call(get("/api/v1/study-map"), null).at("/data/0/islands/" + index + "/steps/0");
    }

    private String stored(String column, long id) {
        return db.queryForObject("SELECT " + column + " FROM learning_instances WHERE id=?", String.class, id);
    }

    @Test
    void thePracticeKeepsItsLevelAndAnotherLevelStartsAgain() throws Exception {
        assertTrue(step(0).path("level").isNull());
        long first = enter("B1");
        assertEquals("B1", stored("level", first));
        assertEquals("B1", step(0).path("level").asText());
        assertEquals(first, enter("B1"));
        assertEquals(first, enter(null));

        long second = enter("A1");
        assertNotEquals(first, second);
        assertEquals("abandoned", stored("lifecycle_status", first));
        assertEquals("A1", step(0).path("level").asText());
        assertEquals("VALIDATION_ERROR", call(post(STEP), "{\"level\":\"C2\"}").at("/error/code").asText());
        assertEquals("active", stored("lifecycle_status", second));
    }

    @Test
    void anyPassedLevelOpensTheNextStepAndHigherOnesStayAChallenge() throws Exception {
        long easy = enter("A1");
        db.update("UPDATE learning_instances SET lifecycle_status='completed', passed=TRUE WHERE id=?", easy);
        assertEquals("ready", step(1).path("status").asText());
        assertEquals("[\"A1\"]", step(0).path("passedLevels").toString());
        // Without a level the last conversation is opened to read.
        assertEquals(easy, enter(null));

        long hard = enter("C1");
        assertNotEquals(easy, hard);
        // The challenge can be left and taken up again, and the passed conversation can still be read.
        assertEquals("C1", step(0).path("level").asText());
        assertEquals(hard, enter("C1"));
        assertEquals(easy, enter(null));
        assertFalse(instances.levelPassed(hard));
        assertTrue(instances.levelPassed(enter("A1")));
        assertEquals("abandoned", stored("lifecycle_status", hard));
        db.update("UPDATE learning_instances SET lifecycle_status='completed', passed=FALSE WHERE id=?", hard);
        assertEquals("done", step(0).path("status").asText());
        assertEquals("[\"A1\"]", step(0).path("passedLevels").toString());
        db.update("UPDATE learning_instances SET passed=TRUE WHERE id=?", hard);
        assertEquals("[\"A1\",\"C1\"]", step(0).path("passedLevels").toString());
    }

    @Test
    void freePracticeTakesTheChosenLevelOrTheSuggestedOne() throws Exception {
        JsonNode chosen = call(post("/api/v1/instances"), "{\"scenarioId\":10,\"level\":\"A2\"}").path("data");
        assertEquals("A2", chosen.path("level").asText());
        assertEquals("A2", stored("level", chosen.path("instanceId").asLong()));
        assertEquals("Hi there", chosen.path("openingText").asText());
        JsonNode suggested = call(post("/api/v1/instances"), "{\"scenarioId\":10}").path("data");
        assertEquals("C1", suggested.path("level").asText());
        // No line of its own for this band, so the usual one is said.
        assertEquals("Welcome", suggested.path("openingText").asText());
        assertEquals(List.of("Hi there", "Welcome"),
                db.queryForList("SELECT presentation_text FROM committed_events ORDER BY id", String.class));
        assertEquals("VALIDATION_ERROR",
                call(post("/api/v1/instances"), "{\"scenarioId\":10,\"level\":\"easy\"}").at("/error/code").asText());
    }

    @Test
    void aLockedLevelCannotBeStartedFromAnywhereElse() throws Exception {
        when(scenarios.findCurrentVersionBundle(20L)).thenReturn(Map.of("scenarioId", 20L, "versionId", 22L,
                "currentVersionId", 22L, "publishStatus", "published", "difficulty", "A1", "openingText", "Hello",
                "rulesJson", "{}", "initialStateJson", "{\"taskProgress\":{},\"facts\":{}}"));
        String second = "{\"scenarioId\":20}";
        assertEquals("STEP_LOCKED", call(post("/api/v1/instances"), second).at("/error/code").asText());
        assertEquals("STEP_LOCKED", call(post("/api/v1/study-map/20"), null).at("/error/code").asText());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM learning_instances", Integer.class));

        long first = enter("A1");
        db.update("UPDATE learning_instances SET lifecycle_status='completed', passed=TRUE WHERE id=?", first);
        assertTrue(call(post("/api/v1/instances"), second).at("/data/instanceId").isNumber());

        // Without a place on the map there is nothing to pass first.
        db.update("DELETE FROM learning_instances");
        db.update("DELETE FROM study_places WHERE scenario_id=20");
        assertTrue(call(post("/api/v1/instances"), second).at("/data/instanceId").isNumber());
    }
}
