package com.aiworldengine.modules.leveltest;

import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:level-test;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class LevelTestFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, role VARCHAR(16), status VARCHAR(16));
                INSERT INTO users VALUES(1,'learner','active'),(2,'learner','active');
                CREATE TABLE level_questions(id BIGINT PRIMARY KEY AUTO_INCREMENT, level VARCHAR(2), prompt VARCHAR(300),
                    option_a VARCHAR(100), option_b VARCHAR(100), option_c VARCHAR(100), option_d VARCHAR(100),
                    answer_index INT, explanation VARCHAR(300));
                CREATE TABLE level_tests(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    result_level VARCHAR(2), created_at DATETIME DEFAULT CURRENT_TIMESTAMP, finished_at DATETIME);
                CREATE TABLE level_test_answers(test_id BIGINT, position INT, question_id BIGINT, chosen_index INT,
                    PRIMARY KEY(test_id, position), UNIQUE(test_id, question_id));
                CREATE TABLE study_paths(id VARCHAR(36) PRIMARY KEY, title VARCHAR(60), difficulty VARCHAR(2), published BOOLEAN);
                INSERT INTO study_paths VALUES('a1','Start','A1',TRUE),('a2','Travel','A2',TRUE),('b1','Hidden','B1',FALSE);
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), difficulty VARCHAR(32),
                    publish_status VARCHAR(32), current_version_id BIGINT);
                INSERT INTO scenarios VALUES(1,'Cafe','A1','published',1),(2,'Hotel','A2','published',2),
                    (3,'Doctor','B1','published',3),(4,'Draft','B2','draft',4);
                """);
        // The correct option of every question is its number within the level, modulo four.
        for (String level : List.of("A1", "A2", "B1", "B2")) {
            for (int i = 0; i < 7; i++) {
                db.update("INSERT INTO level_questions(level, prompt, option_a, option_b, option_c, option_d, answer_index, "
                        + "explanation) VALUES(?, ?, 'a', 'b', 'c', 'd', ?, 'why')", level, level + " question " + i, i % 4);
            }
        }
    }

    @Test
    void anUnfinishedTestIsResumedAndNeverRevealsItsAnswers() throws Exception {
        assertTrue(call(1, HttpMethod.GET, "/latest", null).at("/data/latest").isNull());
        JsonNode paper = call(1, HttpMethod.POST, "", null).path("data");
        assertEquals(20, paper.path("questions").size());
        assertFalse(paper.toString().contains("why"));
        assertEquals(List.of("number", "prompt", "options"), names(paper.at("/questions/0")));
        assertEquals(paper, call(1, HttpMethod.POST, "", null).path("data"));
        assertTrue(call(1, HttpMethod.GET, "/latest", null).at("/data/unfinished").asBoolean());
    }

    @ParameterizedTest
    @CsvSource({
            // correct answers per level, expected level, recommended path, recommended scenario
            "0, 0, 0, 0, A1, a1, Cafe",
            "3, 2, 5, 5, A1, a1, Cafe",
            "5, 3, 2, 0, A2, a2, Hotel",
            "4, 4, 3, 2, B1, a2, Doctor",
            "5, 5, 5, 3, B2, a2, Doctor"
    })
    void theLevelIsTheHighestOnePassedWithoutFailingALowerOne(
            int a1, int a2, int b1, int b2, String level, String path, String scenario) throws Exception {
        long id = call(1, HttpMethod.POST, "", null).at("/data/testId").asLong();
        List<Integer> answers = answers(id, new int[] {a1, a2, b1, b2});
        JsonNode result = submit(1, id, answers).path("data");
        assertEquals(level, result.path("level").asText());
        assertEquals(a1 + a2 + b1 + b2, result.path("correct").asInt());
        assertEquals(b1, result.at("/scores/2/correct").asInt());
        assertEquals(path, result.at("/paths/0/id").asText());
        assertEquals(scenario, result.at("/scenarios/0/title").asText());

        // Handing it in again changes nothing.
        assertEquals(result, submit(1, id, Collections.nCopies(20, 0)).path("data"));
        assertEquals(result, call(1, HttpMethod.GET, "/latest", null).at("/data/latest"));
    }

    @Test
    void invalidOrForeignSubmissionsLeaveTheTestOpen() throws Exception {
        long id = call(1, HttpMethod.POST, "", null).at("/data/testId").asLong();
        assertEquals("NOT_FOUND", submit(2, id, Collections.nCopies(20, 0)).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", submit(1, id, Collections.nCopies(19, 0)).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", submit(1, id, Collections.nCopies(20, 4)).at("/error/code").asText());
        assertEquals(20, db.queryForObject("SELECT COUNT(*) FROM level_test_answers WHERE chosen_index IS NULL", Integer.class));
        JsonNode result = submit(1, id, Arrays.asList(new Integer[20])).path("data");
        assertEquals(0, result.path("correct").asInt());
        assertTrue(result.at("/questions/0/chosen").isNull());
    }

    @Test
    void aTooSmallQuestionBankCreatesNoTest() throws Exception {
        db.update("DELETE FROM level_questions WHERE level = 'B2' AND prompt > 'B2 question 3'");
        assertEquals("LEVEL_TEST_UNAVAILABLE", call(1, HttpMethod.POST, "", null).at("/error/code").asText());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM level_tests", Integer.class));
    }

    /** Correct for the first n questions of each level, blank or wrong for the rest. */
    private List<Integer> answers(long test, int[] correctPerLevel) {
        List<Integer> keys = db.queryForList("SELECT q.answer_index FROM level_test_answers a JOIN level_questions q "
                + "ON q.id = a.question_id WHERE a.test_id = ? ORDER BY a.position", Integer.class, test);
        List<Integer> answers = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            boolean correct = i % 5 < correctPerLevel[i / 5];
            answers.add(correct ? keys.get(i) : i % 2 == 0 ? null : Integer.valueOf((keys.get(i) + 1) % 4));
        }
        return answers;
    }

    private JsonNode submit(long user, long id, List<Integer> answers) throws Exception {
        return call(user, HttpMethod.POST, "/" + id + "/submission", Collections.singletonMap("answers", answers));
    }

    private JsonNode call(long user, HttpMethod method, String path, Map<String, ?> body) throws Exception {
        var call = request(method, "/api/v1/level-tests" + path)
                .header("Authorization", "Bearer " + tokens.createToken(user, "user" + user, "learner"));
        if (body != null) {
            call.contentType("application/json").content(json.writeValueAsString(body));
        }
        return json.readTree(mvc.perform(call).andReturn().getResponse().getContentAsByteArray());
    }

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
