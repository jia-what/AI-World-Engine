package com.aiworldengine.modules.correction;

import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:correction-flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=llm"
})
@AutoConfigureMockMvc
class SentenceCorrectionFlowTest {
    private static final String URL = "/api/v1/corrections";
    private static final String ORIGINAL = "I has a reservation.";
    private static final String CORRECTION = """
            {"correctedText":"I have a reservation.","explanation":"第一人称 I 使用 have。","errorType":"agreement"}
            """;

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    @MockBean private OpenAiCompatibleChatClient model;

    @BeforeEach
    void prepareHistory() {
        jdbc.execute("DROP TABLE IF EXISTS users");
        jdbc.execute("CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT DEFAULT 0)");
        jdbc.execute("INSERT INTO users(id, status) VALUES(7,'active'),(8,'active')");
        jdbc.execute("DROP TABLE IF EXISTS sentence_corrections");
        jdbc.execute("""
                CREATE TABLE sentence_corrections (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    user_id BIGINT NOT NULL,
                    client_request_id CHAR(36) NOT NULL,
                    original_text VARCHAR(500) NOT NULL,
                    corrected_text VARCHAR(1000) NOT NULL,
                    explanation VARCHAR(1000) NOT NULL,
                    error_type VARCHAR(16),
                    source VARCHAR(8) NOT NULL,
                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (user_id, client_request_id)
                )
                """);
        jdbc.execute("DROP TABLE IF EXISTS review_cards");
        jdbc.execute("CREATE TABLE review_cards(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, "
                + "item_type VARCHAR(16) NOT NULL, item_id BIGINT NOT NULL, due_date DATE NOT NULL, "
                + "UNIQUE(user_id, item_type, item_id))");
    }

    @Test
    void repeatsReturnTheStoredResultAndHistoryStaysWithTheAuthenticatedUser() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenReturn(CORRECTION);
        String requestId = UUID.randomUUID().toString();

        submit(7, requestId, ORIGINAL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalText").value(ORIGINAL))
                .andExpect(jsonPath("$.data.correctedText").value("I have a reservation."))
                .andExpect(jsonPath("$.data.errorType").value("agreement"))
                .andExpect(jsonPath("$.data.source").value("llm"));

        submit(7, requestId, " " + ORIGINAL + " ").andExpect(status().isOk());
        submit(7, requestId, "I have a different sentence.")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_CONFLICT"));
        verify(model, times(1)).completeJson(anyString(), anyString());

        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).header("Authorization", bearer(8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(0)));

        for (int index = 0; index < 20; index++) {
            jdbc.update("""
                            INSERT INTO sentence_corrections
                                (user_id, client_request_id, original_text, corrected_text, explanation, source)
                            VALUES (7, ?, 'Original.', 'Corrected.', 'Explanation', 'mock')
                            """, UUID.randomUUID().toString());
        }
        mvc.perform(get(URL).header("Authorization", bearer(7)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(20)))
                .andExpect(jsonPath("$.data.total").value(21));
        mvc.perform(get(URL).param("page", "3").param("size", "10").header("Authorization", bearer(7)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].originalText").value(ORIGINAL));
        mvc.perform(get(URL).param("type", "agreement").header("Authorization", bearer(7)))
                .andExpect(jsonPath("$.data.items", hasSize(1))).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.types", hasSize(1))).andExpect(jsonPath("$.data.types[0].type").value("agreement"));
        mvc.perform(get(URL).param("type", "tense").header("Authorization", bearer(7)))
                .andExpect(jsonPath("$.data.total").value(0)).andExpect(jsonPath("$.data.types[0].total").value(1));
    }

    @Test
    void invalidModelOutputLeavesHistoryEmptyAndTheRequestCanBeRetried() throws Exception {
        when(model.completeJson(anyString(), anyString()))
                .thenReturn("{\"correctedText\":42,\"explanation\":\"wrong shape\"}", CORRECTION);
        String requestId = UUID.randomUUID().toString();

        submit(7, requestId, "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CORRECTION_ENGLISH_REQUIRED"));
        submit(7, requestId, ORIGINAL)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AI_UNAVAILABLE"));
        mvc.perform(get(URL).header("Authorization", bearer(7)))
                .andExpect(jsonPath("$.data.items", hasSize(0)));
        mvc.perform(get(URL).param("size", "21").header("Authorization", bearer(7)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        submit(7, requestId, ORIGINAL).andExpect(status().isOk());
        mvc.perform(get(URL).header("Authorization", bearer(7)))
                .andExpect(jsonPath("$.data.items", hasSize(1)));
    }

    private ResultActions submit(long userId, String requestId, String original) throws Exception {
        return mvc.perform(post(URL)
                .header("Authorization", bearer(userId))
                .contentType("application/json")
                .content(json.writeValueAsString(Map.of("clientRequestId", requestId, "text", original))));
    }

    private String bearer(long userId) {
        return "Bearer " + tokens.createToken(userId, "learner" + userId, "learner", 0);
    }
}
