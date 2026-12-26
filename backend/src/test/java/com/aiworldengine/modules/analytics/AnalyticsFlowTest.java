package com.aiworldengine.modules.analytics;

import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:analytics;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class AnalyticsFlowTest {
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Shanghai"));

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, role VARCHAR(16), status VARCHAR(16), created_at DATETIME, daily_turns INT DEFAULT 10, daily_reviews INT DEFAULT 15, token_version INT DEFAULT 0);
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), difficulty VARCHAR(2), publish_status VARCHAR(32), place VARCHAR(16), room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                INSERT INTO scenarios(id, title, difficulty, publish_status, place) VALUES(1,'Hotel','A2','published','hotel'),(2,'Cafe','A1','draft','coffee');
                CREATE TABLE learning_instances(id BIGINT PRIMARY KEY, user_id BIGINT, scenario_id BIGINT,
                    lifecycle_status VARCHAR(32), started_at DATETIME, passed BOOLEAN, level VARCHAR(2));
                CREATE TABLE interaction_turns(instance_id BIGINT, user_id BIGINT, status VARCHAR(32), created_at DATETIME);
                CREATE TABLE interaction_hints(instance_id BIGINT);
                CREATE TABLE ai_call_logs(kind VARCHAR(16), status VARCHAR(32), latency_ms INT, prompt_tokens INT,
                    completion_tokens INT, created_at DATETIME);
                CREATE TABLE sentence_corrections(id BIGINT, user_id BIGINT, original_text VARCHAR(500),
                    corrected_text VARCHAR(1000), created_at DATETIME, error_type VARCHAR(16));
                CREATE TABLE learning_scores(instance_id BIGINT, skill VARCHAR(8), stars TINYINT, reason VARCHAR(200),
                    PRIMARY KEY(instance_id, skill));
                INSERT INTO learning_scores VALUES(10,'grammar',3,'a'),(10,'tone',5,'b'),(12,'grammar',4,'c'),(99,'grammar',1,'d');
                CREATE TABLE vocabulary_words(id BIGINT, user_id BIGINT, word VARCHAR(64), meaning VARCHAR(200));
                CREATE TABLE review_cards(id BIGINT, user_id BIGINT, item_type VARCHAR(16), item_id BIGINT,
                    stability DOUBLE, review_count INT, lapse_count INT, due_date DATE);
                CREATE TABLE review_logs(user_id BIGINT, rating VARCHAR(8), review_date DATE);
                INSERT INTO interaction_hints VALUES(10),(10),(12);
                INSERT INTO vocabulary_words VALUES(1,1,'menu','菜单'),(2,2,'bill','账单');
                INSERT INTO review_cards(id, user_id, item_type, item_id, stability, review_count, lapse_count) VALUES(1,1,'word',1,30,5,1),(2,1,'correction',5,29.9,4,3),(3,2,'word',2,40,1,9);
                """);
        db.update("INSERT INTO users(id, role, status, created_at) VALUES(1,'learner','active',?),(2,'learner','disabled',?),(3,'admin','active',?)",
                TODAY.minusDays(100), TODAY, TODAY.minusDays(100));
        db.update("INSERT INTO learning_instances VALUES(10,1,1,'completed',?,TRUE,'B1'),(11,1,1,'abandoned',?,NULL,'C1'),(12,1,2,'active',?,NULL,'A1')",
                TODAY.minusDays(1), TODAY, TODAY.minusDays(60));
        db.update("INSERT INTO interaction_turns VALUES(10,1,'committed',?),(10,1,'committed',?),(10,1,'failed',?),"
                        + "(12,1,'committed',?)",
                TODAY.minusDays(1), TODAY.minusDays(1).atTime(23, 59), TODAY, TODAY.minusDays(60));
        db.update("INSERT INTO ai_call_logs VALUES('turn','success',100,30,5,?),('hint','failed',300,NULL,NULL,?),('turn','success',900,9,9,?)",
                TODAY, TODAY, TODAY.minusDays(60));
        db.update("INSERT INTO sentence_corrections VALUES(5,1,'I has it.','I have it.',?,'agreement'),(6,1,'He have it.','He has it.',?,'agreement'),"
                + "(7,1,'a egg','an egg',?,'article'),(8,1,'Fine.','Fine.',?,NULL),(9,2,'We is.','We are.',?,'agreement')", TODAY, TODAY.minusDays(40),
                TODAY.minusDays(40), TODAY.minusDays(40), TODAY.minusDays(40));
        db.update("INSERT INTO review_logs VALUES(1,'good',?),(1,'again',?),(1,'hard',?),(1,'again',?),(2,'good',?)",
                TODAY, TODAY, TODAY.minusDays(6), TODAY.minusDays(7), TODAY);
    }

    @Test
    void learnersSeeTheirOwnFiguresWithEveryDayPresent() throws Exception {
        JsonNode report = call(1, "learner", "/api/v1/analytics?days=7").path("data");
        assertEquals("{\"completedPractices\":1,\"passedScenarios\":1,\"turns\":3,\"hints\":3,\"words\":1,"
                + "\"reviewCards\":2,\"masteredCards\":1}", report.path("totals").toString());
        assertEquals("{\"reviews\":3,\"remembered\":2}", report.path("reviews").toString());
        assertEquals(7, report.path("days").size());
        assertEquals(TODAY.minusDays(6).toString(), report.at("/days/0/date").asText());
        assertEquals("{\"turns\":0,\"reviews\":1,\"corrections\":0}", report.at("/days/0/counts").toString());
        assertEquals(2, report.at("/days/5/counts/turns").asInt());
        assertEquals("{\"turns\":0,\"reviews\":2,\"corrections\":1}", report.at("/days/6/counts").toString());
        // Hints and turns of one practice must not multiply each other.
        assertEquals("{\"scenarioId\":1,\"title\":\"Hotel\",\"difficulty\":\"A2\",\"started\":2,\"completed\":1,"
                + "\"abandoned\":1,\"turns\":2,\"hints\":2,\"place\":\"hotel\",\"passedLevel\":\"B1\"}", report.at("/scenarios/0").toString());
        assertEquals("I have it.", report.at("/weakItems/0/text").asText());
        assertEquals("menu", report.at("/weakItems/1/text").asText());
        assertEquals(2, report.path("weakItems").size());
        assertEquals("[{\"type\":\"agreement\",\"total\":2,\"original\":\"He have it.\",\"corrected\":\"He has it.\"},"
                + "{\"type\":\"article\",\"total\":1,\"original\":\"a egg\",\"corrected\":\"an egg\"}]", report.path("mistakes").toString());
        assertEquals(2, report.path("skills").size());
        for (JsonNode skill : report.path("skills")) {
            assertEquals("grammar".equals(skill.path("skill").asText()) ? 3.5 : 5, skill.path("average").asDouble());
        }
    }

    @Test
    void theDayIsMeasuredAgainstTheOwnGoals() throws Exception {
        db.update("UPDATE users SET daily_turns=5, daily_reviews=20 WHERE id=1");
        db.update("UPDATE review_cards SET due_date=? WHERE id=1", TODAY);
        db.update("UPDATE review_cards SET due_date=? WHERE id=2", TODAY.plusDays(1));
        // Turns 60 days and one day ago; reviews 7 and 6 days ago and today; corrections 40 days ago and today.
        assertEquals("{\"turns\":0,\"turnGoal\":5,\"reviews\":2,\"reviewGoal\":20,\"dueReviews\":1,\"studyDays\":6}",
                call(1, "learner", "/api/v1/analytics/today").path("data").toString());
        db.update("INSERT INTO interaction_turns VALUES(12,1,'committed',?)", TODAY.atTime(9, 0));
        JsonNode later = call(1, "learner", "/api/v1/analytics/today").path("data");
        assertEquals(1, later.path("turns").asInt());
        assertEquals(6, later.path("studyDays").asInt());
        assertEquals(15, call(3, "admin", "/api/v1/analytics/today").at("/data/reviewGoal").asInt());
    }

    @Test
    void administratorsSeeWhatLearnersDo() throws Exception {
        // What an administrator tries out does not count, only the use of the AI does.
        db.update("INSERT INTO learning_instances VALUES(13,3,1,'completed',?,TRUE,'A2')", TODAY);
        db.update("INSERT INTO interaction_turns VALUES(13,3,'committed',?)", TODAY);
        JsonNode report = call(3, "admin", "/api/v1/admin/analytics?days=30").path("data");
        assertEquals("{\"users\":2,\"disabledUsers\":1,\"newUsers\":1,\"activeUsers\":2,\"publishedScenarios\":1,\"draftScenarios\":1,"
                + "\"practices\":3,\"completedPractices\":1}", report.path("totals").toString());
        assertEquals("{\"total\":2,\"failed\":1,\"averageLatencyMs\":200.0}", report.path("aiCalls").toString());
        assertEquals("[{\"kind\":\"hint\",\"total\":1,\"failed\":1,\"averageLatencyMs\":300.0,\"tokens\":0},"
                + "{\"kind\":\"turn\",\"total\":1,\"failed\":0,\"averageLatencyMs\":100.0,\"tokens\":35}]", report.path("aiKinds").toString());
        assertEquals("{\"activeUsers\":2,\"started\":1,\"aiCalls\":2}", report.at("/days/29/counts").toString());
        assertEquals("{\"activeUsers\":1,\"started\":1,\"aiCalls\":0}", report.at("/days/28/counts").toString());
    }

    @Test
    void siteFiguresNeedAnAdministratorAndTheRangeIsLimited() throws Exception {
        assertEquals("FORBIDDEN", call(1, "learner", "/api/v1/admin/analytics").at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", call(1, "learner", "/api/v1/analytics?days=91").at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", call(1, "learner", "/api/v1/analytics?days=0").at("/error/code").asText());
    }

    private JsonNode call(long user, String role, String url) throws Exception {
        return json.readTree(mvc.perform(get(url).header("Authorization", "Bearer " + tokens.createToken(user, "u", role, 0)))
                .andReturn().getResponse().getContentAsByteArray());
    }
}
