package com.aiworldengine.modules.leveltest;

import com.aiworldengine.modules.leveltest.application.QuestionBankService.Question;
import com.aiworldengine.modules.leveltest.application.QuestionBankService.Unit;
import com.aiworldengine.modules.leveltest.application.QuestionWorkbook;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:question-bank-flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class QuestionBankFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;

    /** A1 has one question more than a test needs, and exactly the texts it needs. */
    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, username VARCHAR(64), role VARCHAR(16), status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, username, role, status) VALUES(1,'learner','learner','active'),(2,'admin','admin','active');
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE level_passages(id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(16) UNIQUE NOT NULL, level VARCHAR(2),
                    kind VARCHAR(16), body VARCHAR(1000), active BOOLEAN DEFAULT TRUE NOT NULL, created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE level_questions(id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(16) UNIQUE NOT NULL, level VARCHAR(2),
                    passage_id BIGINT, prompt VARCHAR(300), option_a VARCHAR(100), option_b VARCHAR(100), option_c VARCHAR(100),
                    option_d VARCHAR(100), answer_index INT, explanation VARCHAR(300), active BOOLEAN DEFAULT TRUE NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(passage_id) REFERENCES level_passages(id));
                CREATE TABLE level_test_answers(test_id BIGINT, position INT, question_id BIGINT, chosen_index INT,
                    FOREIGN KEY(question_id) REFERENCES level_questions(id));
                INSERT INTO level_questions(code, level, prompt, option_a, option_b, option_c, option_d, answer_index, explanation) VALUES
                    ('u1','A1','She ___ here.','is','are','am','be',0,'why'),('u2','A1','I ___ here.','is','are','am','be',2,'why'),
                    ('u3','A1','We ___ here.','is','are','am','be',1,'why');
                INSERT INTO level_passages(code, level, kind, body) VALUES('n1','A1','notice','Closed today.'),('n2','A1','notice','Open at nine.');
                INSERT INTO level_questions(code, level, passage_id, prompt, option_a, option_b, option_c, answer_index, explanation) VALUES
                    ('n1-1','A1',1,'When?','Today','Soon','Never',0,'why'),('n2-1','A1',2,'Which hour?','Nine','Ten','Two',0,'why');
                UPDATE level_questions SET created_at = '2026-12-01 10:00:00';
                UPDATE level_passages SET created_at = '2026-12-01 10:00:00';
                INSERT INTO level_test_answers VALUES(9,1,1,0),(9,2,2,NULL),(8,1,1,1);
                """);
    }

    private String admin() {
        return "Bearer " + tokens.createToken(2L, "admin", "admin", 0);
    }

    private JsonNode call(HttpMethod method, String url, Object body) throws Exception {
        var request = request(method, "/api/v1/admin/questions" + url).contentType("application/json").header("Authorization", admin());
        if (body != null) {
            request.content(json.writeValueAsString(body));
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    private static String error(JsonNode answer) {
        return answer.at("/error/code").asText();
    }

    private static Unit use(String prompt) {
        return new Unit("use", "A1", null, List.of(new Question(prompt, List.of("a", "b", "c", ""), 1, "why")));
    }

    private int count(String table) {
        return db.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void unitsAreListedWithTheirQuestionsAndHowTheyDid() throws Exception {
        JsonNode page = call(HttpMethod.GET, "", null).path("data");
        assertEquals("{\"all\":5,\"active\":5,\"stopped\":0}", page.path("counts").toString());
        assertEquals(List.of("q1", "q2", "q3", "p1", "p2"), page.path("items").findValuesAsText("ref"));
        JsonNode first = page.at("/items/0");
        assertEquals("2 2 1", first.path("tests").asInt() + " " + first.path("answers").asInt() + " " + first.path("correct").asInt());
        assertEquals("1 0", page.at("/items/1/tests").asInt() + " " + page.at("/items/1/answers").asInt());
        assertEquals("[\"Today\",\"Soon\",\"Never\"]", page.at("/items/3/questions/0/options").toString());
        assertEquals(List.of("p2"), call(HttpMethod.GET, "?keyword=HOUR&kind=notice&level=A1", null).at("/data/items").findValuesAsText("ref"));
        assertEquals(0, call(HttpMethod.GET, "?level=B1", null).at("/data/items").size());
        assertEquals("VALIDATION_ERROR", error(call(HttpMethod.GET, "?level=C2", null)));
        var foreign = mvc.perform(request(HttpMethod.GET, "/api/v1/admin/questions")
                .header("Authorization", "Bearer " + tokens.createToken(1L, "learner", "learner", 0))).andReturn();
        assertEquals(403, foreign.getResponse().getStatus());
    }

    @Test
    void whatWasInATestIsKeptWhenItIsEditedAndCannotBeDeleted() throws Exception {
        assertEquals("QUESTION_USED", error(call(HttpMethod.DELETE, "/q2", null)));
        assertTrue(call(HttpMethod.PUT, "/q1", use("He ___ here.")).path("data").asBoolean());
        assertEquals("She ___ here. false", db.queryForObject("SELECT CONCAT(prompt, ' ', LOWER(CAST(active AS VARCHAR))) FROM level_questions WHERE id = 1", String.class));
        assertEquals(6, count("level_questions"));
        assertEquals("{\"all\":6,\"active\":5,\"stopped\":1}", call(HttpMethod.GET, "", null).at("/data/counts").toString());

        assertEquals("false", call(HttpMethod.PUT, "/q3", use("They ___ here.")).path("data").asText());
        assertEquals("They ___ here.", db.queryForObject("SELECT prompt FROM level_questions WHERE id = 3 AND option_d IS NULL", String.class));
        Unit notice = new Unit("notice", "A1", "Closed on Monday.", List.of(new Question("When?", List.of("Mon", "Tue", "Wed"), 0, "why")));
        assertEquals("false", call(HttpMethod.PUT, "/p1", notice).path("data").asText());
        assertEquals("n1-1", db.queryForObject("SELECT code FROM level_questions WHERE passage_id = 1 AND option_a = 'Mon'", String.class));
        assertEquals("VALIDATION_ERROR", error(call(HttpMethod.PUT, "/p1", use("Other kind"))));
        assertEquals("NOT_FOUND", error(call(HttpMethod.PUT, "/q4", use("Belongs to a text"))));
        // Nothing changed, nothing stored
        assertEquals("false", call(HttpMethod.PUT, "/p1", notice).path("data").asText());
        assertEquals(3, count("admin_logs"));
    }

    @Test
    void aLevelNeverRunsOutOfWhatATestNeeds() throws Exception {
        assertEquals("QUESTION_NEEDED", error(call(HttpMethod.PUT, "/p1/active", Map.of("active", false))));
        assertEquals("QUESTION_NEEDED", error(call(HttpMethod.DELETE, "/p1", null)));
        assertEquals(2, count("level_passages"));
        assertEquals("", error(call(HttpMethod.PUT, "/q1/active", Map.of("active", false))));
        assertEquals("QUESTION_NEEDED", error(call(HttpMethod.DELETE, "/q3", null)));
        assertEquals("", error(call(HttpMethod.PUT, "/q1/active", Map.of("active", true))));
        assertEquals("", error(call(HttpMethod.DELETE, "/q3", null)));
        assertEquals("VALIDATION_ERROR", error(call(HttpMethod.PUT, "/q1/active", Map.of())));
        assertEquals(List.of("question.stop", "question.use", "question.delete"),
                db.queryForList("SELECT action FROM admin_logs ORDER BY id", String.class));
    }

    @Test
    void aBadQuestionIsRefusedWithAReason() throws Exception {
        assertEquals("", error(call(HttpMethod.POST, "", use("New ___."))));
        assertTrue(call(HttpMethod.POST, "", use(" New ___. ")).at("/error/message").asText().contains("相同"));
        Question fine = new Question("?", List.of("a", "b", "c"), 0, "why");
        List<Question> gaps = List.of(fine, fine, fine, fine, fine);
        for (Unit bad : List.of(new Unit("quiz", "A1", null, List.of(fine)), new Unit("use", "C2", null, List.of(fine)),
                new Unit("use", "A1", "text", List.of(fine)), new Unit("notice", "A1", " ", List.of(fine)),
                new Unit("notice", "A1", "text", gaps), new Unit("cloze", "A1", "[1] [2] [3] [5] [4]", gaps),
                new Unit("dialogue", "A1", "W: Hi.\nJohn: Hi.", List.of(fine)), new Unit("use", "A1", null, null),
                new Unit("use", "A1", null, List.of(new Question("?", List.of("a", "a", "c"), 0, "why"))),
                new Unit("use", "A1", null, List.of(new Question("?", List.of("a", "b", "c"), 3, "why"))),
                new Unit("use", "A1", null, List.of(new Question("?", List.of("a", "", "c", "d"), 0, "why"))),
                new Unit("use", "A1", null, List.of(new Question("?", List.of("a", "b", "c"), 0, ""))))) {
            assertEquals("VALIDATION_ERROR", error(call(HttpMethod.POST, "", bad)), bad.toString());
        }
        assertEquals(6, count("level_questions"));
    }

    private JsonNode load(byte[] file, boolean save) throws Exception {
        return json.readTree(mvc.perform(multipart("/api/v1/admin/questions/import")
                .file(new MockMultipartFile("file", "questions.xlsx", null, file)).param("save", String.valueOf(save))
                .header("Authorization", admin())).andReturn().getResponse().getContentAsByteArray());
    }

    @Test
    void theTemplateCanBeImportedAndWhatIsExportedReadAgain() throws Exception {
        byte[] template = mvc.perform(request(HttpMethod.GET, "/api/v1/admin/questions/template").header("Authorization", admin()))
                .andReturn().getResponse().getContentAsByteArray();
        assertEquals("{\"units\":4,\"questions\":8,\"problems\":[]}", load(template, false).path("data").toString());
        assertEquals(5, count("level_questions"));
        assertEquals("", error(load(template, true)));
        assertEquals(13, count("level_questions"));
        assertEquals(5, count("level_passages"));
        assertEquals(4, load(template, true).at("/data/problems").size());
        assertEquals(13, count("level_questions"));

        var exported = mvc.perform(request(HttpMethod.GET, "/api/v1/admin/questions/export").header("Authorization", admin()))
                .andReturn().getResponse();
        assertTrue(exported.getHeader("Content-Disposition").startsWith("attachment"));
        var content = QuestionWorkbook.read(new ByteArrayInputStream(exported.getContentAsByteArray()));
        assertEquals(9, content.units().size());
        assertTrue(content.problems().isEmpty());
        assertTrue(content.units().stream().anyMatch(placed -> "Closed today.".equals(placed.unit().body())
                && placed.unit().questions().get(0).answer() == 0));
        assertEquals(List.of("question.import", "question.export"), db.queryForList("SELECT action FROM admin_logs ORDER BY id", String.class));
    }

    @Test
    void oneBadRowKeepsTheWholeFileOut() throws Exception {
        List<Unit> units = new ArrayList<>(List.of(use("One ___."), use("One ___."), use("She ___ here.")));
        units.add(new Unit("notice", "A1", "Text", List.of(new Question("?", List.of("a", "b", "c"), 0, "why"),
                new Question("?", List.of("a", "b", "c"), 0, "why"))));
        JsonNode checked = load(QuestionWorkbook.write(units), true).path("data");
        assertEquals("[3,4,5]", json.writeValueAsString(checked.path("problems").findValues("row")));
        assertEquals(5, count("level_questions"));
        assertEquals("VALIDATION_ERROR", error(load("no workbook".getBytes(), false)));
        assertEquals("VALIDATION_ERROR", error(load(com.aiworldengine.shared.web.ExcelFile.write("x", List.of("别的"), new int[]{9}, List.of()), false)));
        assertEquals(1, load(QuestionWorkbook.write(List.of()), true).at("/data/problems").size());
        var missing = mvc.perform(multipart("/api/v1/admin/questions/import").param("save", "true").header("Authorization", admin())).andReturn();
        assertEquals(400, missing.getResponse().getStatus());
    }
}
