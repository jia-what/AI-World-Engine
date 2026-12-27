package com.aiworldengine.modules.review;

import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:review-flow;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class ReviewFlowTest {
    private static final long OWNER = 7;
    private static final long STRANGER = 8;

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, status) VALUES(7,'active'),(8,'active'),(1,'active'),(2,'active');
                CREATE TABLE sentence_corrections(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    client_request_id CHAR(36) NOT NULL, original_text VARCHAR(500) NOT NULL,
                    corrected_text VARCHAR(1000) NOT NULL, explanation VARCHAR(1000) NOT NULL, error_type VARCHAR(16), source VARCHAR(8) NOT NULL,
                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(user_id, client_request_id));
                CREATE TABLE vocabulary_words(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    word VARCHAR(64) NOT NULL, meaning VARCHAR(200) NOT NULL, example VARCHAR(500),
                    UNIQUE(user_id, word));
                CREATE TABLE review_cards(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    item_type VARCHAR(16) NOT NULL, item_id BIGINT NOT NULL, stability DOUBLE, difficulty DOUBLE,
                    due_date DATE NOT NULL, last_review_date DATE, review_count INT DEFAULT 0 NOT NULL,
                    lapse_count INT DEFAULT 0 NOT NULL, UNIQUE(user_id, item_type, item_id));
                CREATE TABLE review_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    card_id BIGINT NOT NULL, item_type VARCHAR(16) NOT NULL, rating VARCHAR(8) NOT NULL,
                    matched BOOLEAN NOT NULL, answer_text VARCHAR(1000) NOT NULL, review_date DATE NOT NULL);
                """);
    }

    @Test
    void correctedSentencesAreReviewedOnceAndPlannedForALaterDay() throws Exception {
        String requestId = UUID.randomUUID().toString();
        Map<String, Object> sentence = Map.of("clientRequestId", requestId, "text", "I has a reservation.");
        call(OWNER, HttpMethod.POST, "/corrections", sentence).andExpect(jsonPath("$.data.inReview").value(true));
        call(OWNER, HttpMethod.POST, "/corrections", sentence).andExpect(status().isOk());

        JsonNode item = data(call(OWNER, HttpMethod.GET, "/reviews/today", null)
                .andExpect(jsonPath("$.data.dueCount").value(1))
                .andExpect(jsonPath("$.data.items[0].type").value("correction"))
                .andExpect(jsonPath("$.data.items[0].originalText").value("I has a reservation.")))
                .path("items").path(0);
        // The answer is only sent after the learner has tried.
        assertEquals(false, item.toString().contains("have"));

        String card = "/reviews/" + item.path("cardId").asLong();
        call(STRANGER, HttpMethod.POST, card + "/check", Map.of("answer", "x"))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(OWNER, HttpMethod.POST, card + "/check", Map.of("answer", ""))
                .andExpect(jsonPath("$.data.matched").value(false))
                .andExpect(jsonPath("$.data.answer").value("I have a reservation."))
                .andExpect(jsonPath("$.data.intervals.again").value(1));
        long interval = data(call(OWNER, HttpMethod.POST, card + "/check", Map.of("answer", "i have a reservation"))
                .andExpect(jsonPath("$.data.matched").value(true))).path("intervals").path("good").asLong();

        Map<String, Object> rating = Map.of("answer", "i have a reservation", "rating", "good", "reviewCount", 0);
        call(STRANGER, HttpMethod.POST, card + "/rating", rating).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(OWNER, HttpMethod.POST, card + "/rating", rating).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDate").value(today.plusDays(interval).toString()))
                .andExpect(jsonPath("$.data.dueCount").value(0));
        call(OWNER, HttpMethod.POST, card + "/rating", rating)
                .andExpect(jsonPath("$.error.code").value("REVIEW_ALREADY_DONE"));
        call(OWNER, HttpMethod.GET, "/reviews/today", null)
                .andExpect(jsonPath("$.data.reviewedCount").value(1))
                .andExpect(jsonPath("$.data.items", hasSize(0)));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM review_logs WHERE matched", Integer.class));
    }

    @Test
    void theSummaryCountsWordsAndSentencesApartAndNamesTheNextDay() throws Exception {
        call(OWNER, HttpMethod.GET, "/reviews/summary", null)
                .andExpect(jsonPath("$.data.words").value(0)).andExpect(jsonPath("$.data.sentences").value(0))
                .andExpect(jsonPath("$.data.nextDate").isEmpty());
        call(OWNER, HttpMethod.POST, "/corrections", Map.of("clientRequestId", UUID.randomUUID().toString(),
                "text", "I has a reservation."));
        long reserve = saveWord(OWNER, "reserve", "预订");
        saveWord(OWNER, "check in", "办理入住");
        long later = saveWord(OWNER, "receipt", "收据");
        db.update("UPDATE review_cards SET due_date=? WHERE item_type='word' AND item_id=?", today.plusDays(4), later);
        saveWord(STRANGER, "receipt", "收据");
        call(OWNER, HttpMethod.GET, "/reviews/summary", null)
                .andExpect(jsonPath("$.data.words").value(2)).andExpect(jsonPath("$.data.sentences").value(1))
                .andExpect(jsonPath("$.data.reviewedCount").value(0))
                .andExpect(jsonPath("$.data.nextDate").value(today.plusDays(4).toString()));

        // One word is left, however many sentences wait.
        long card = db.queryForObject("SELECT id FROM review_cards WHERE item_type='word' AND item_id=?", Long.class, reserve);
        rate(card, "again", 0).andExpect(jsonPath("$.data.dueCount").value(1));
        call(OWNER, HttpMethod.GET, "/reviews/summary", null)
                .andExpect(jsonPath("$.data.words").value(1)).andExpect(jsonPath("$.data.sentences").value(1))
                .andExpect(jsonPath("$.data.reviewedCount").value(1))
                .andExpect(jsonPath("$.data.nextDate").value(today.plusDays(1).toString()));
    }

    @Test
    void outdatedSubmissionCannotScheduleTheSameCardTwice() throws Exception {
        long word = saveWord(OWNER, "reserve", "预订");
        long card = db.queryForObject("SELECT id FROM review_cards WHERE item_id=?", Long.class, word);
        db.update("UPDATE review_cards SET review_count=3, stability=5, difficulty=5, last_review_date=?", today.minusDays(5));
        call(OWNER, HttpMethod.GET, "/reviews/today", null).andExpect(jsonPath("$.data.items[0].stage").value(1));
        rate(card, "again", 2).andExpect(jsonPath("$.error.code").value("REVIEW_ALREADY_DONE"));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM review_logs", Integer.class));
        rate(card, "again", 3).andExpect(jsonPath("$.data.nextDate").value(today.plusDays(1).toString()))
                .andExpect(jsonPath("$.data.stage").value(0));
        assertEquals(1, db.queryForObject("SELECT lapse_count FROM review_cards", Integer.class));
        rate(card, "perfect", 4).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void correctionsCanLeaveAndRejoinTheQueueButUnchangedSentencesCannot() throws Exception {
        db.update("INSERT INTO sentence_corrections(id,user_id,client_request_id,original_text,corrected_text,explanation,source)"
                + " VALUES(1,7,'a','I has it.','I have it.','x','mock'),(2,7,'b','it works','It works.','x','mock')");
        call(STRANGER, HttpMethod.POST, "/corrections/1/review", null).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(OWNER, HttpMethod.POST, "/corrections/2/review", null)
                .andExpect(jsonPath("$.error.code").value("CORRECTION_NOTHING_TO_REVIEW"));
        call(OWNER, HttpMethod.POST, "/corrections/1/review", null).andExpect(status().isOk());
        call(OWNER, HttpMethod.POST, "/corrections/1/review", null).andExpect(status().isOk());
        assertEquals(1, cards());
        call(STRANGER, HttpMethod.DELETE, "/corrections/1/review", null).andExpect(status().isOk());
        assertEquals(1, cards());
        call(OWNER, HttpMethod.GET, "/corrections", null).andExpect(jsonPath("$.data.items[1].inReview").value(true));
        call(OWNER, HttpMethod.DELETE, "/corrections/1/review", null).andExpect(status().isOk());
        assertEquals(0, cards());
    }

    @Test
    void aDeletedSentenceIsGoneFromTheBookAndTheQueueButNotForOthers() throws Exception {
        for (String text : new String[]{"I has a dog.", "She have a cat."}) {
            call(OWNER, HttpMethod.POST, "/corrections", Map.of("clientRequestId", UUID.randomUUID().toString(), "text", text));
        }
        long first = db.queryForObject("SELECT MIN(id) FROM sentence_corrections", Long.class);
        call(STRANGER, HttpMethod.DELETE, "/corrections/" + first, null).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        assertEquals(2, cards());
        call(OWNER, HttpMethod.DELETE, "/corrections/" + first, null).andExpect(status().isOk());
        assertEquals(1, cards());
        call(OWNER, HttpMethod.GET, "/corrections", null).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].originalText").value("She have a cat."));
        call(OWNER, HttpMethod.DELETE, "/corrections/" + first, null).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void wordsArePrivateUniqueSearchableAndRemovedTogetherWithTheirCard() throws Exception {
        long id = saveWord(OWNER, " reserve ", "预订");
        call(OWNER, HttpMethod.POST, "/vocabulary", word("Reserve", "保留", null))
                .andExpect(jsonPath("$.error.code").value("WORD_ALREADY_SAVED"));
        saveWord(STRANGER, "reserve", "预订");
        long other = saveWord(OWNER, "check in", "办理入住");
        call(OWNER, HttpMethod.POST, "/vocabulary", word("你好", "hello", null))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        call(OWNER, HttpMethod.GET, "/vocabulary?keyword=RES", null).andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].word").value("reserve"));
        call(OWNER, HttpMethod.GET, "/vocabulary?keyword=入住", null).andExpect(jsonPath("$.data.items", hasSize(1)));
        call(OWNER, HttpMethod.GET, "/vocabulary?keyword=%", null).andExpect(jsonPath("$.data.items", hasSize(0)));

        call(OWNER, HttpMethod.PUT, "/vocabulary/" + other, word("reserve", "x", null))
                .andExpect(jsonPath("$.error.code").value("WORD_ALREADY_SAVED"));
        call(STRANGER, HttpMethod.PUT, "/vocabulary/" + other, word("steal", "x", null))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(STRANGER, HttpMethod.DELETE, "/vocabulary/" + id, null).andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(OWNER, HttpMethod.PUT, "/vocabulary/" + id, word("Reserve", "预订，保留", "I reserved a room."))
                .andExpect(status().isOk());
        call(OWNER, HttpMethod.GET, "/reviews/today", null)
                .andExpect(jsonPath("$.data.items[0].meaning").value("预订，保留"))
                .andExpect(jsonPath("$.data.items[0].example").value("I ____ a room."));

        assertEquals(3, cards());
        call(OWNER, HttpMethod.DELETE, "/vocabulary/" + id, null).andExpect(status().isOk());
        assertEquals(2, cards());
        call(OWNER, HttpMethod.GET, "/reviews/today", null).andExpect(jsonPath("$.data.dueCount").value(1));
    }

    @Test
    void wordsAreWateredAloneAndListedByHowFarTheyHaveGrown() throws Exception {
        call(OWNER, HttpMethod.POST, "/corrections", Map.of("clientRequestId", UUID.randomUUID().toString(),
                "text", "I has a reservation."));
        // Forty reviews do not help a word that is still forgotten after two days.
        Double[] days = {null, 2.9, 3.0, 9.9, 10.0, 29.9, 30.0};
        for (int i = 0; i < days.length; i++) {
            long id = saveWord(OWNER, "word " + (char) ('a' + i), "词" + i);
            db.update("UPDATE review_cards SET review_count=40, stability=?, due_date=? WHERE item_type='word' AND item_id=?",
                    days[i], i < 2 ? today : today.plusDays(1), id);
        }
        saveWord(STRANGER, "word z", "别人的词");

        call(OWNER, HttpMethod.GET, "/reviews/today?type=word", null)
                .andExpect(jsonPath("$.data.dueCount").value(2)).andExpect(jsonPath("$.data.items", hasSize(2)))
                .andExpect(jsonPath("$.data.items[0].type").value("word"));
        call(OWNER, HttpMethod.GET, "/reviews/today?type=correction", null)
                .andExpect(jsonPath("$.data.dueCount").value(1)).andExpect(jsonPath("$.data.items", hasSize(1)));
        call(OWNER, HttpMethod.GET, "/reviews/today", null).andExpect(jsonPath("$.data.dueCount").value(3));
        call(OWNER, HttpMethod.GET, "/reviews/today?type=other", null)
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        call(OWNER, HttpMethod.GET, "/vocabulary?page=2&size=5", null).andExpect(jsonPath("$.data.items", hasSize(2)))
                .andExpect(jsonPath("$.data.counts.all").value(7)).andExpect(jsonPath("$.data.counts.due").value(2))
                .andExpect(jsonPath("$.data.counts.sprout").value(2)).andExpect(jsonPath("$.data.counts.leaf").value(2))
                .andExpect(jsonPath("$.data.counts.bud").value(2)).andExpect(jsonPath("$.data.counts.bloom").value(1))
                .andExpect(jsonPath("$.data.items[0].stage").value(0));
        for (var expected : Map.of("due", 2, "sprout", 2, "leaf", 2, "bud", 2, "bloom", 1).entrySet()) {
            call(OWNER, HttpMethod.GET, "/vocabulary?filter=" + expected.getKey(), null)
                    .andExpect(jsonPath("$.data.items", hasSize(expected.getValue())));
        }
        call(OWNER, HttpMethod.GET, "/vocabulary?keyword=c&filter=leaf", null)
                .andExpect(jsonPath("$.data.items", hasSize(1))).andExpect(jsonPath("$.data.counts.all").value(1))
                .andExpect(jsonPath("$.data.items[0].stage").value(1));
        for (String bad : new String[]{"filter=tree", "size=21", "size=0", "page=0", "page=x"}) {
            call(OWNER, HttpMethod.GET, "/vocabulary?" + bad, null)
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
    }

    @Test
    void expiredSessionsAreToldToSignInWhileLearnersAreStillKeptOutOfAdmin() throws Exception {
        mvc.perform(request(HttpMethod.GET, "/api/v1/reviews/today").header("Authorization", "Bearer expired"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        call(OWNER, HttpMethod.GET, "/admin/users", null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    private long saveWord(long user, String word, String meaning) throws Exception {
        return data(call(user, HttpMethod.POST, "/vocabulary", word(word, meaning, null)).andExpect(status().isOk())).asLong();
    }

    private static Map<String, Object> word(String word, String meaning, String example) {
        Map<String, Object> body = new HashMap<>(Map.of("word", word, "meaning", meaning));
        body.put("example", example);
        return body;
    }

    private ResultActions rate(long card, String rating, int count) throws Exception {
        return call(OWNER, HttpMethod.POST, "/reviews/" + card + "/rating",
                Map.of("answer", "", "rating", rating, "reviewCount", count));
    }

    private int cards() {
        return db.queryForObject("SELECT COUNT(*) FROM review_cards", Integer.class);
    }

    private ResultActions call(long user, HttpMethod method, String path, Object body) throws Exception {
        var builder = request(method, "/api/v1" + path)
                .header("Authorization", "Bearer " + tokens.createToken(user, "user" + user, "learner", 0));
        return mvc.perform(body == null ? builder
                : builder.contentType("application/json").content(json.writeValueAsString(body)));
    }

    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).path("data");
    }
}
