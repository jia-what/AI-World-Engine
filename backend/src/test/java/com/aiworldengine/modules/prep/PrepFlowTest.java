package com.aiworldengine.modules.prep;

import com.aiworldengine.modules.prep.application.PrepService.Item;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prep-flow;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class PrepFlowTest {
    private static final Item WORD = new Item("word", "check in", "办理入住", "I would like to check in.", null);
    private static final Item SENTENCE = new Item("sentence", "Here is my passport.", "这是我的护照。", null, null);
    private static final Item CULTURE = new Item("culture", "小费", null, "在美国通常要付小费。", null);

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;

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
                INSERT INTO scenarios(id, title, publish_status, current_version_id) VALUES(10,'Hotel','published',11),(20,'Cafe','draft',22);
                INSERT INTO scenario_versions VALUES(11,'Check in'),(22,'Order');
                CREATE TABLE scenario_preps(scenario_id BIGINT PRIMARY KEY, revision INT DEFAULT 1 NOT NULL);
                CREATE TABLE scenario_prep_items(scenario_id BIGINT NOT NULL, position INT NOT NULL,
                    kind VARCHAR(16) NOT NULL, content VARCHAR(300) NOT NULL, meaning VARCHAR(200), note VARCHAR(500), band VARCHAR(8),
                    PRIMARY KEY(scenario_id, position));
                CREATE TABLE vocabulary_words(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    word VARCHAR(64) NOT NULL, meaning VARCHAR(200) NOT NULL, example VARCHAR(500),
                    UNIQUE(user_id, word));
                CREATE TABLE review_cards(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    item_type VARCHAR(16) NOT NULL, item_id BIGINT NOT NULL, due_date DATE NOT NULL,
                    UNIQUE(user_id, item_type, item_id));
                """);
    }

    @Test
    void savedMaterialKeepsItsOrderAndIsReadableByLearners() throws Exception {
        learner(HttpMethod.GET, "/scenarios/10/prep", null).andExpect(jsonPath("$.data.items", hasSize(0)));
        save(10, 0, List.of(WORD, SENTENCE, CULTURE)).andExpect(jsonPath("$.data.revision").value(1));
        save(10, 1, List.of(CULTURE, new Item("word", " room  key ", " 房卡 ", " ", null), WORD))
                .andExpect(jsonPath("$.data.revision").value(2))
                .andExpect(jsonPath("$.data.items[1].note").isEmpty());
        learner(HttpMethod.GET, "/scenarios/10/prep", null)
                .andExpect(jsonPath("$.data.title").value("Hotel")).andExpect(jsonPath("$.data.goal").value("Check in"))
                .andExpect(jsonPath("$.data.items[*].content", contains("小费", "room key", "check in")))
                .andExpect(jsonPath("$.data.items[1].meaning").value("房卡"));
        save(10, 2, List.of()).andExpect(status().isOk());
        learner(HttpMethod.GET, "/scenarios/10/prep", null).andExpect(jsonPath("$.data.items", hasSize(0)));
    }

    @Test
    void wordsCanBeAddedToTheWordListAndAreThenMarkedForThatLearnerOnly() throws Exception {
        save(10, 0, List.of(WORD, SENTENCE)).andExpect(status().isOk());
        learner(HttpMethod.GET, "/scenarios/10/prep", null).andExpect(jsonPath("$.data.items[0].saved").value(false));
        learner(HttpMethod.POST, "/vocabulary",
                Map.of("word", "Check In", "meaning", WORD.meaning(), "example", WORD.note())).andExpect(status().isOk());
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM review_cards", Integer.class));
        learner(HttpMethod.GET, "/scenarios/10/prep", null)
                .andExpect(jsonPath("$.data.items[*].saved", contains(true, false)));
        admin(HttpMethod.GET, "/scenarios/10/prep", null).andExpect(jsonPath("$.data.items[0].saved").value(false));
    }

    @Test
    void learnersSeeWhatSuitsTheirLevel() throws Exception {
        save(10, 0, List.of(WORD, new Item("word", "suite", "套房", null, "middle"),
                new Item("word", "complimentary", "免费的", null, "high"))).andExpect(status().isOk());
        for (var expected : Map.of("A1", 1, "B2", 2, "C1", 2).entrySet()) {
            learner(HttpMethod.GET, "/scenarios/10/prep?level=" + expected.getKey(), null)
                    .andExpect(jsonPath("$.data.items", hasSize(expected.getValue())));
        }
        learner(HttpMethod.GET, "/scenarios/10/prep?level=B2", null)
                .andExpect(jsonPath("$.data.items[*].content", contains(WORD.content(), "suite")));
        learner(HttpMethod.GET, "/scenarios/10/prep", null).andExpect(jsonPath("$.data.items", hasSize(3)));
        learner(HttpMethod.GET, "/scenarios/10/prep?level=X", null).andExpect(status().isBadRequest());
        admin(HttpMethod.GET, "/admin/scenarios/10/prep", null).andExpect(jsonPath("$.data.items[1].band").value("middle"));
    }

    @Test
    void onlyAdministratorsManageMaterialAndDraftScenariosStayHidden() throws Exception {
        save(20, 0, List.of(WORD)).andExpect(status().isOk());
        admin(HttpMethod.GET, "/admin/scenarios/20/prep", null).andExpect(jsonPath("$.data.items", hasSize(1)));
        learner(HttpMethod.GET, "/scenarios/20/prep", null).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        learner(HttpMethod.GET, "/admin/scenarios/20/prep", null).andExpect(status().isForbidden());
        learner(HttpMethod.PUT, "/admin/scenarios/20/prep", Map.of("revision", 1, "items", List.of()))
                .andExpect(status().isForbidden());
        mvc.perform(request(HttpMethod.GET, "/api/v1/scenarios/10/prep")).andExpect(status().isUnauthorized());
        save(99, 0, List.of(WORD)).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void outdatedEditorCannotOverwriteNewerMaterial() throws Exception {
        save(10, 0, List.of(WORD)).andExpect(status().isOk());
        save(10, 0, List.of(SENTENCE)).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        admin(HttpMethod.GET, "/admin/scenarios/10/prep", null)
                .andExpect(jsonPath("$.data.items[*].kind", contains("word")));
    }

    @ParameterizedTest
    @MethodSource("invalidLists")
    void unusableMaterialIsRejectedWithoutChangingAnything(List<Item> items) throws Exception {
        save(10, 0, List.of(CULTURE)).andExpect(status().isOk());
        save(10, 1, items).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        admin(HttpMethod.GET, "/admin/scenarios/10/prep", null).andExpect(jsonPath("$.data.revision").value(1))
                .andExpect(jsonPath("$.data.items[*].content", contains("小费")));
    }

    static Stream<List<Item>> invalidLists() {
        return Stream.of(
                List.of(new Item("video", "a", "b", "c", null)),
                List.of(new Item(null, "a", "b", "c", null)),
                List.of(new Item("word", "酒店", "hotel", null, null)),
                List.of(new Item("word", "a".repeat(65), "过长", null, null)),
                List.of(new Item("word", "key", " ", null, null)),
                List.of(WORD, new Item("word", "Check  In", "重复", null, null)),
                List.of(new Item("sentence", "Hello.", null, null, null)),
                List.of(new Item("culture", "标题", null, null, null)),
                List.of(new Item("culture", "标题", null, "内容", "expert")),
                Collections.nCopies(21, SENTENCE),
                Collections.singletonList(null)
        );
    }

    private ResultActions save(long scenario, int revision, List<Item> items) throws Exception {
        return admin(HttpMethod.PUT, "/admin/scenarios/" + scenario + "/prep",
                Map.of("revision", revision, "items", items));
    }

    private ResultActions learner(HttpMethod method, String path, Object body) throws Exception {
        return call(tokens.createToken(1L, "learner", "learner", 0), method, path, body);
    }

    private ResultActions admin(HttpMethod method, String path, Object body) throws Exception {
        return call(tokens.createToken(2L, "admin", "admin", 0), method, path, body);
    }

    private ResultActions call(String token, HttpMethod method, String path, Object body) throws Exception {
        var builder = request(method, "/api/v1" + path).header("Authorization", "Bearer " + token);
        return mvc.perform(body == null ? builder
                : builder.contentType("application/json").content(json.writeValueAsString(body)));
    }
}
