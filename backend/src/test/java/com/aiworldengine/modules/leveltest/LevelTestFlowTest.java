package com.aiworldengine.modules.leveltest;

import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
                CREATE TABLE users(id BIGINT PRIMARY KEY, role VARCHAR(16), status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, role, status) VALUES(1,'learner','active'),(2,'learner','active');
                CREATE TABLE level_passages(id BIGINT PRIMARY KEY AUTO_INCREMENT, level VARCHAR(2), kind VARCHAR(16),
                    body VARCHAR(1000), active BOOLEAN DEFAULT TRUE);
                CREATE TABLE level_questions(id BIGINT PRIMARY KEY AUTO_INCREMENT, level VARCHAR(2), passage_id BIGINT,
                    prompt VARCHAR(300), option_a VARCHAR(100), option_b VARCHAR(100), option_c VARCHAR(100),
                    option_d VARCHAR(100), answer_index INT, explanation VARCHAR(300), active BOOLEAN DEFAULT TRUE);
                CREATE TABLE level_tests(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, stage INT DEFAULT 0,
                    listening BOOLEAN DEFAULT TRUE, result_level VARCHAR(2), created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    finished_at DATETIME);
                CREATE TABLE level_test_answers(test_id BIGINT, position INT, stage INT DEFAULT 0, question_id BIGINT,
                    chosen_index INT, PRIMARY KEY(test_id, position), UNIQUE(test_id, question_id));
                """);
        for (String level : List.of("A1", "A2", "B1", "B2", "C1")) {
            for (int i = 0; i < 4; i++) {
                question(level, null, i, "d");
            }
            db.update("INSERT INTO level_questions(level, prompt, active) VALUES(?, 'retired', FALSE)", level);
            texts(level, "cloze", 3, 5, "d");
            texts(level, "notice", 2, 1, null);
            texts(level, "dialogue", 4, 1, null);
        }
    }

    private void texts(String level, String kind, int amount, int questions, String optionD) {
        for (int i = 0; i < amount; i++) {
            db.update("INSERT INTO level_passages(level, kind, body) VALUES(?, ?, ?)", level, kind, level + " " + kind + i);
            Long passage = db.queryForObject("SELECT MAX(id) FROM level_passages", Long.class);
            for (int n = 0; n < questions; n++) {
                question(level, passage, n % 3, optionD);
            }
        }
    }

    private void question(String level, Long passage, int answer, String optionD) {
        db.update("INSERT INTO level_questions(level, passage_id, prompt, option_a, option_b, option_c, option_d, "
                + "answer_index, explanation) VALUES(?, ?, 'asked', 'a', 'b', 'c', ?, ?, 'why')",
                level, passage, optionD, answer);
    }

    @Test
    void anUnfinishedTestIsResumedAndNeverRevealsItsAnswers() throws Exception {
        assertTrue(call(1, HttpMethod.GET, "/latest", null).at("/data/latest").isNull());
        JsonNode paper = start(1);
        assertEquals(1, paper.path("stage").asInt());
        assertEquals(10, questions(paper));
        assertFalse(paper.toString().contains("why") || paper.toString().contains("retired"));
        assertEquals(List.of("number", "prompt", "options"), names(paper.at("/parts/0/questions/0")));
        assertEquals(paper, start(1));

        JsonNode second = submit(1, paper, correct(paper, 6), true).at("/data/paper");
        assertEquals(List.of("notice", "cloze", "dialogue", "dialogue"), second.findValuesAsText("kind"));
        assertEquals(List.of("B1", "B1", "B1", "B1"), second.findValuesAsText("level"));
        assertEquals(8, questions(second));
        assertEquals(3, second.at("/parts/0/questions/0/options").size());
        assertFalse(second.toString().contains("why"));
        assertEquals(second, start(1));
        // Handing in the first stage again only shows where the learner is.
        assertEquals(second, submit(1, paper, correct(paper, 0), true).at("/data/paper"));
        assertTrue(call(1, HttpMethod.GET, "/latest", null).at("/data/unfinished").asBoolean());
    }

    @ParameterizedTest
    @CsvSource({
            // correct answers per stage, levels of the second and third stage, result
            "0, 0, 0, A1, A1, A1",
            "3, 6, 5, A1, A2, A1",
            "3, 8, 6, A1, A2, A2",
            "4, 5, 6, A2, A2, A2",
            "5, 5, 5, A2, A2, A1",
            "6, 3, 6, B1, A2, A2",
            "6, 3, 5, B1, A2, A1",
            "7, 6, 5, B1, B2, B1",
            "8, 3, 2, B2, B1, A2",
            "8, 5, 6, B2, B2, B2",
            "8, 6, 6, B2, C1, C1",
            "9, 3, 6, C1, B2, B2",
            "10, 8, 8, C1, C1, C1",
            "10, 5, 5, C1, C1, B2"
    })
    void theDifficultyFollowsTheLearnerAndTheHighestPassedLevelCounts(int first, int second, int third, String level2,
            String level3, String level) throws Exception {
        JsonNode one = start(1);
        JsonNode two = submit(1, one, correct(one, first), true).at("/data/paper");
        JsonNode three = submit(1, two, correct(two, second), true).at("/data/paper");
        assertEquals(level2, two.at("/parts/0/level").asText());
        assertEquals(level3, three.at("/parts/0/level").asText());
        Set<String> texts = new HashSet<>(two.findValuesAsText("body"));
        texts.addAll(three.findValuesAsText("body"));
        assertEquals(8, texts.size());

        JsonNode result = submit(1, three, correct(three, third), true).at("/data/result");
        assertEquals(level, result.path("level").asText());
        assertEquals(first + second + third, result.path("correct").asInt());
        assertEquals(26, result.path("total").asInt());
        assertEquals(List.of("use", "reading", "listening"), result.path("skills").findValuesAsText("name"));
        assertEquals(12, result.at("/skills/1/total").asInt());
        assertEquals(third, result.at("/stages/2/correct").asInt());

        // Handing it in again changes nothing.
        assertEquals(result, submit(1, three, correct(three, 0), true).at("/data/result"));
        assertEquals(result, call(1, HttpMethod.GET, "/latest", null).at("/data/latest"));
    }

    @Test
    void whoeverCannotHearIsNotMarkedDownForIt() throws Exception {
        JsonNode one = start(1);
        JsonNode two = submit(1, one, correct(one, 4), true).at("/data/paper");
        // Six questions remain, five of them are answered correctly: one level up, and no more dialogues.
        JsonNode three = submit(1, two, correct(two, 5), false).at("/data/paper");
        assertEquals("B1", three.at("/parts/0/level").asText());
        assertEquals(List.of("notice", "cloze"), three.findValuesAsText("kind"));
        JsonNode result = submit(1, three, correct(three, 4), true).at("/data/result");
        assertEquals("B1", result.path("level").asText());
        assertEquals(22, result.path("total").asInt());
        assertFalse(result.path("listening").asBoolean());
        assertEquals(List.of("use", "reading"), result.path("skills").findValuesAsText("name"));
    }

    @Test
    void questionsLeftBlankKeepTheirAnswers() throws Exception {
        JsonNode paper = start(1);
        List<Integer> answers = new ArrayList<>(Collections.nCopies(10, null));
        answers.set(0, 0);
        JsonNode two = submit(1, paper, answers, true).at("/data/paper");
        JsonNode three = submit(1, two, Arrays.asList(new Integer[8]), true).at("/data/paper");
        JsonNode result = submit(1, three, Arrays.asList(new Integer[8]), true).at("/data/result");
        List<JsonNode> reviewed = new ArrayList<>();
        result.path("parts").forEach(part -> part.path("questions").forEach(reviewed::add));
        assertEquals(26, reviewed.size());
        assertEquals("why", reviewed.get(0).path("explanation").asText());
        assertTrue(reviewed.get(0).path("answer").isInt());
        for (JsonNode question : reviewed.subList(1, 26)) {
            assertFalse(question.hasNonNull("answer") || question.hasNonNull("explanation"), question.toString());
        }
    }

    @Test
    void givingUpClearsOnlyTheOwnUnfinishedTest() throws Exception {
        JsonNode paper = start(1);
        for (int stage = 0; stage < 3; stage++) {
            paper = submit(1, paper, correct(paper, 0), true).at("/data/paper");
        }
        JsonNode latest = call(1, HttpMethod.GET, "/latest", null).at("/data/latest");
        JsonNode second = start(1);
        JsonNode foreign = start(2);
        assertTrue(call(1, HttpMethod.DELETE, "/unfinished", null).path("success").asBoolean());
        JsonNode overview = call(1, HttpMethod.GET, "/latest", null).path("data");
        assertFalse(overview.path("unfinished").asBoolean());
        assertEquals(latest, overview.path("latest"));
        assertEquals(foreign, start(2));
        assertEquals("NOT_FOUND", submit(1, second, correct(second, 0), true).at("/error/code").asText());
        // Without an open test there is nothing to give up, and a new one starts from the beginning.
        assertTrue(call(1, HttpMethod.DELETE, "/unfinished", null).path("success").asBoolean());
        assertEquals(1, start(1).path("stage").asInt());
    }

    @Test
    void aSecondTestPrefersQuestionsTheLearnerHasNotSeen() throws Exception {
        for (int round = 0; round < 2; round++) {
            JsonNode paper = start(1);
            for (int stage = 0; stage < 3; stage++) {
                paper = submit(1, paper, correct(paper, 0), true).at("/data/paper");
            }
        }
        // Four questions of each level and three short texts of A1 exist; two tests need all of them.
        assertEquals(20, db.queryForObject("SELECT COUNT(DISTINCT question_id) FROM level_test_answers WHERE stage = 1", Integer.class));
        assertEquals(3, db.queryForObject("SELECT COUNT(DISTINCT q.passage_id) FROM level_test_answers a JOIN level_questions q "
                + "ON q.id = a.question_id JOIN level_passages p ON p.id = q.passage_id WHERE p.kind = 'cloze'", Integer.class));
    }

    @Test
    void invalidOrForeignSubmissionsLeaveTheTestOpen() throws Exception {
        JsonNode paper = start(1);
        String url = "/" + paper.path("testId").asLong() + "/stages/";
        assertEquals("NOT_FOUND", submit(2, paper, correct(paper, 0), true).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", submit(1, paper, Collections.nCopies(7, 0), true).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", submit(1, paper, Collections.nCopies(10, 4), true).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", call(1, HttpMethod.POST, url + 2,
                Map.of("answers", Collections.nCopies(10, 0), "listening", true)).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", call(1, HttpMethod.POST, url + 1,
                Map.of("answers", Collections.nCopies(10, 0))).at("/error/code").asText());
        assertEquals(paper, start(1));
        assertEquals(10, db.queryForObject("SELECT COUNT(*) FROM level_test_answers WHERE chosen_index IS NULL", Integer.class));

        // A question about a notice has three options only.
        JsonNode second = submit(1, paper, Arrays.asList(new Integer[10]), true).at("/data/paper");
        assertEquals("VALIDATION_ERROR", submit(1, second, Collections.nCopies(8, 3), true).at("/error/code").asText());
    }

    @Test
    void aTooSmallQuestionBankCreatesNoTest() throws Exception {
        db.update("DELETE FROM level_passages WHERE body = 'B2 dialogue3'");
        assertEquals("LEVEL_TEST_UNAVAILABLE", call(1, HttpMethod.POST, "", null).at("/error/code").asText());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM level_tests", Integer.class));
    }

    @Test
    void aResultFromBeforeTheStagesIsStillShown() throws Exception {
        db.update("INSERT INTO level_tests(id, user_id, result_level, finished_at) VALUES(50, 1, 'A2', CURRENT_TIMESTAMP)");
        db.update("INSERT INTO level_test_answers(test_id, position, question_id, chosen_index) "
                + "SELECT 50, id, id, 0 FROM level_questions WHERE passage_id IS NULL AND active = TRUE AND level IN ('A1', 'A2')");
        JsonNode result = call(1, HttpMethod.GET, "/latest", null).at("/data/latest");
        assertEquals("A2", result.path("level").asText());
        assertEquals(2, result.path("correct").asInt());
        assertEquals(0, result.at("/stages/0/stage").asInt());
        assertEquals(List.of("A1", "A2"), result.path("parts").findValuesAsText("level"));
    }

    /** Correct for the first questions of the paper, wrong or blank for the others. */
    private List<Integer> correct(JsonNode paper, int amount) {
        List<Integer> keys = db.queryForList("SELECT q.answer_index FROM level_test_answers a JOIN level_questions q "
                + "ON q.id = a.question_id WHERE a.test_id = ? AND a.stage = ? ORDER BY a.position", Integer.class,
                paper.path("testId").asLong(), paper.path("stage").asInt());
        List<Integer> answers = new ArrayList<>();
        for (int i = 0; i < questions(paper); i++) {
            answers.add(i < amount ? keys.get(i) : i % 2 == 0 || i >= keys.size() ? null : Integer.valueOf((keys.get(i) + 1) % 3));
        }
        return answers;
    }

    private static int questions(JsonNode paper) {
        return paper.findValues("prompt").size();
    }

    private JsonNode start(long user) throws Exception {
        return call(user, HttpMethod.POST, "", null).path("data");
    }

    private JsonNode submit(long user, JsonNode paper, List<Integer> answers, boolean listening) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("listening", listening));
        body.put("answers", answers);
        return call(user, HttpMethod.POST, "/" + paper.path("testId").asLong() + "/stages/" + paper.path("stage").asInt(), body);
    }

    private JsonNode call(long user, HttpMethod method, String path, Map<String, ?> body) throws Exception {
        var call = request(method, "/api/v1/level-tests" + path)
                .header("Authorization", "Bearer " + tokens.createToken(user, "user" + user, "learner", 0));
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
