package com.aiworldengine.shared.store;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Nothing listens on this port. Whoever is signed in goes on learning; only what lives in Redis alone has to wait. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:redis-down;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock",
        "app.store=redis",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=1"
})
@AutoConfigureMockMvc
class RedisDownTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    @Autowired private SystemSettings settings;

    @Test
    void signedInLearnersGoOnAndNewCodesAreRefusedPolitely() throws Exception {
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT, username VARCHAR(64), email VARCHAR(128),
                    role VARCHAR(16), stamp VARCHAR(16), daily_turns INT, daily_reviews INT, toured BOOLEAN, start_level VARCHAR(2), created_at DATETIME);
                INSERT INTO users(id, status, token_version, username, role, daily_turns, daily_reviews, toured) VALUES(1, 'active', 0, 'anna', 'learner', 10, 15, TRUE);
                CREATE TABLE system_settings(name VARCHAR(32) PRIMARY KEY, setting_value VARCHAR(100));
                INSERT INTO system_settings VALUES('dailyTurns', '6');
                """);
        String token = "Bearer " + tokens.createToken(1L, "anna", "learner", 0);
        assertEquals(6, settings.current().dailyTurns());
        mvc.perform(get("/api/v1/users/me").header("Authorization", token)).andExpect(status().isOk());

        db.update("UPDATE users SET status = 'disabled'");
        mvc.perform(get("/api/v1/users/me").header("Authorization", token)).andExpect(status().is4xxClientError());

        mvc.perform(get("/api/v1/auth/captcha")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("SERVICE_UNAVAILABLE"));
    }
}
