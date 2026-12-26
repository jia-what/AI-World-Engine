package com.aiworldengine.modules.instance;

import com.aiworldengine.shared.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lifecycle-flow;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class LearnerLifecycleFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private JwtTokenService tokens;
    private String owner;
    private String stranger;

    @BeforeEach
    void setUp() {
        owner = "Bearer " + tokens.createToken(1L, "owner", "learner", 0);
        stranger = "Bearer " + tokens.createToken(2L, "stranger", "learner", 0);
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, status) VALUES(1,'active'),(2,'active');
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), summary VARCHAR(512),
                    difficulty VARCHAR(32), topic VARCHAR(64), place VARCHAR(32), publish_status VARCHAR(32),
                    current_version_id BIGINT, room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_versions(id BIGINT PRIMARY KEY, scenario_id BIGINT, background VARCHAR(500),
                    learner_role VARCHAR(128), ai_role VARCHAR(128), communication_goal VARCHAR(500),
                    opening_text VARCHAR(500), rules_json VARCHAR(2000), completion_rules_json VARCHAR(500));
                CREATE TABLE learning_instances(id BIGINT PRIMARY KEY, user_id BIGINT, scenario_id BIGINT,
                    scenario_version_id BIGINT, level VARCHAR(2) DEFAULT 'A2', lifecycle_status VARCHAR(32), passed BOOLEAN, started_at TIMESTAMP,
                    last_interacted_at TIMESTAMP, completed_at TIMESTAMP, abandoned_at TIMESTAMP);
                CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, state_version INT,
                    task_progress_json VARCHAR(500), facts_json VARCHAR(500), completion_status VARCHAR(32));
                CREATE TABLE committed_events(id BIGINT PRIMARY KEY, instance_id BIGINT, turn_id BIGINT, sequence_no INT,
                    event_type VARCHAR(64), input_text VARCHAR(500), presentation_text VARCHAR(500),
                    accepted_effects_json VARCHAR(500), state_version_after INT, created_at TIMESTAMP);
                CREATE TABLE interaction_turns(id BIGINT AUTO_INCREMENT PRIMARY KEY, instance_id BIGINT, user_id BIGINT,
                    client_turn_key VARCHAR(128), status VARCHAR(32), input_text VARCHAR(500), failure_code VARCHAR(64),
                    failure_message VARCHAR(500), committed_event_id BIGINT, created_at TIMESTAMP, finished_at TIMESTAMP,
                    attempt_token VARCHAR(36), attempt_started_at TIMESTAMP);
                INSERT INTO scenarios(id, title, summary, difficulty, topic, place, publish_status, current_version_id) VALUES(10,'Hotel','Check in','A2','hotel','hotel','published',11),
                    (20,'Hidden','Draft','A2','draft','house','draft',21);
                CREATE TABLE study_chapters(id BIGINT PRIMARY KEY, title VARCHAR(20), position INT);
                CREATE TABLE study_islands(id BIGINT PRIMARY KEY, chapter_id BIGINT);
                CREATE TABLE study_places(scenario_id BIGINT PRIMARY KEY, island_id BIGINT, plot INT);
                INSERT INTO study_chapters VALUES(7,'归航',2),(8,'启程',1);
                INSERT INTO study_islands VALUES(70,7),(80,8);
                INSERT INTO scenario_versions VALUES
                    (11,10,'Lobby','Traveler','Clerk','Check in','Welcome',
                     '{"mustStayInRole":true,"taskLabels":{"providedName":"告知预订姓名"}}','{"requiredFlags":["providedName"]}'),
                    (21,20,'Draft','A','B','Goal','Hi','{}','{}');
                INSERT INTO learning_instances(id,user_id,scenario_id,scenario_version_id,lifecycle_status) VALUES
                    (1,1,10,11,'active'),(2,1,10,11,'completed');
                INSERT INTO instance_states VALUES(1,0,'{"providedName":false}','{}','in_progress'),
                    (2,3,'{"providedName":true}','{}','completed');
                """);
    }

    @Test
    void visitorsBrowsePublishedScenariosButCannotPracticeOrSeeDrafts() throws Exception {
        mvc.perform(get("/api/v1/scenarios")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].scenarioId").value(10))
                .andExpect(jsonPath("$.data.items[0].place").value("hotel"));
        mvc.perform(get("/api/v1/scenarios/10")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Hotel"))
                .andExpect(jsonPath("$.data.place").value("hotel"))
                .andExpect(jsonPath("$.data.rulesJson").doesNotExist());

        mvc.perform(get("/api/v1/scenarios/20")).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mvc.perform(post("/api/v1/instances").contentType("application/json").content("{\"scenarioId\":10}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/instances")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/scenarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void theListFollowsTheMapAndNamesTheChapter() throws Exception {
        db.update("INSERT INTO scenarios(id, title, summary, difficulty, topic, place, publish_status, current_version_id) VALUES(5,'Lost','','A2','x','house','published',11),(30,'Late','','A2','x','house','published',11),(40,'Early','','A2','x','house','published',11)");
        db.update("INSERT INTO study_places VALUES(10,70,4),(30,70,2),(40,80,6),(20,80,1)");
        mvc.perform(get("/api/v1/scenarios")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[*].scenarioId", org.hamcrest.Matchers.contains(40, 30, 10, 5)))
                .andExpect(jsonPath("$.data.items[*].chapter", org.hamcrest.Matchers.contains(1, 2, 2)))
                .andExpect(jsonPath("$.data.items[0].chapterTitle").value("启程"))
                .andExpect(jsonPath("$.data.items[3].chapter").doesNotExist());
    }

    @Test
    void pausedPracticeRejectsTurnsUntilResumed() throws Exception {
        act("pause", 1, owner).andExpect(status().isOk());
        submitTurn().andExpect(jsonPath("$.error.code").value("INSTANCE_NOT_ACTIVE"));
        act("resume", 1, owner).andExpect(jsonPath("$.data.lifecycleStatus").value("active"));
        assertEquals("active", lifecycle(1));
    }

    @Test
    void ownerAbandonsAnActiveOrPausedPracticeOnlyOnce() throws Exception {
        act("abandon", 1, stranger).andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        assertEquals("active", lifecycle(1));

        act("pause", 1, owner).andExpect(status().isOk());
        act("abandon", 1, owner).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lifecycleStatus").value("abandoned"));
        assertNotNull(db.queryForObject("SELECT abandoned_at FROM learning_instances WHERE id=1", java.sql.Timestamp.class));

        act("abandon", 1, owner).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        act("resume", 1, owner).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        act("complete", 1, owner).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        submitTurn().andExpect(jsonPath("$.error.code").value("INSTANCE_NOT_ACTIVE"));
    }

    @Test
    void completedPracticeCannotBeAbandoned() throws Exception {
        act("abandon", 2, owner).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        assertEquals("completed", lifecycle(2));
        assertNull(db.queryForObject("SELECT abandoned_at FROM learning_instances WHERE id=2", java.sql.Timestamp.class));
    }

    private ResultActions act(String action, long id, String token) throws Exception {
        return mvc.perform(post("/api/v1/instances/" + id + "/" + action).header("Authorization", token));
    }

    private ResultActions submitTurn() throws Exception {
        return mvc.perform(post("/api/v1/instances/1/turns").header("Authorization", owner)
                .contentType("application/json").content("{\"clientTurnKey\":\"k1\",\"inputText\":\"Hello\"}"));
    }

    private String lifecycle(long id) {
        return db.queryForObject("SELECT lifecycle_status FROM learning_instances WHERE id=?", String.class, id);
    }
}
