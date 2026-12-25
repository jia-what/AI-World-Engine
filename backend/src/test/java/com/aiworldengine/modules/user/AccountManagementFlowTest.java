package com.aiworldengine.modules.user;

import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.shared.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:account-flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class AccountManagementFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtTokenService tokens;
    @Autowired private AdminScenarioMapper scenarios;
    @Autowired private PasswordEncoder passwords;

    @BeforeEach
    void setUp() {
        jdbc.execute("DROP TABLE IF EXISTS users");
        jdbc.execute("""
                CREATE TABLE users (
                    id BIGINT PRIMARY KEY, username VARCHAR(64) UNIQUE, email VARCHAR(128) UNIQUE,
                    role VARCHAR(32), status VARCHAR(32), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);
        jdbc.update("""
                INSERT INTO users(id, username, email, role, status) VALUES
                    (1,'learner','original@example.test','learner','active'),
                    (2,'administrator','occupied@example.test','admin','active')
                """);
    }

    @Test
    void profileUpdatesOnlyTheLearnerEmailAndRejectsAnOccupiedAddress() throws Exception {
        var learner = bearer(1, "learner", "learner");
        mvc.perform(put("/api/v1/users/me").header("Authorization", learner)
                        .contentType("application/json").content("""
                                {"email":"updated@example.test"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.email").value("updated@example.test"))
                .andExpect(jsonPath("$.data.role").value("learner"));
        mvc.perform(put("/api/v1/users/me").header("Authorization", learner)
                        .contentType("application/json").content("""
                                {"email":"occupied@example.test"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_ALREADY_IN_USE"));
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("updated@example.test"));
    }

    @Test
    void adminQueriesRequireASignedAdminIdentityAndACurrentActiveRole() throws Exception {
        mvc.perform(get("/api/v1/admin/users").header("Authorization", bearer(1, "learner", "learner")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/scenarios").header("Authorization", bearer(1, "learner", "learner")))
                .andExpect(status().isForbidden());

        var admin = bearer(2, "administrator", "admin");
        mvc.perform(get("/api/v1/admin/users").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(2)))
                .andExpect(jsonPath("$.data.items[0].username").value("administrator"))
                .andExpect(jsonPath("$.data.items[0].email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.items[0].passwordHash").doesNotHaveJsonPath());

        jdbc.update("UPDATE users SET role='learner' WHERE id=2");
        mvc.perform(get("/api/v1/admin/users").header("Authorization", admin))
                .andExpect(status().isForbidden());
    }

    @Test
    void aDisabledAccountIsStoppedAtOnceAndCanBeRestored() throws Exception {
        jdbc.execute("ALTER TABLE users ADD COLUMN password_hash VARCHAR(100)");
        jdbc.update("UPDATE users SET password_hash = ? WHERE id = 1", passwords.encode("right-password"));
        var learner = bearer(1, "learner", "learner");
        var admin = bearer(2, "administrator", "admin");
        login("right-password").andExpect(status().isOk());

        setStatus(learner, 2, "disabled").andExpect(status().isForbidden());
        setStatus(admin, 2, "disabled").andExpect(jsonPath("$.error.code").value("OWN_ACCOUNT"));
        setStatus(admin, 99, "disabled").andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        setStatus(admin, 1, "deleted").andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner)).andExpect(status().isOk());

        setStatus(admin, 1, "disabled").andExpect(status().isOk());
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner)).andExpect(status().isUnauthorized());
        login("right-password").andExpect(jsonPath("$.error.code").value("ACCOUNT_DISABLED"));
        // The status is not revealed without the password.
        login("wrong-password").andExpect(jsonPath("$.error.code").value("LOGIN_FAILED"));

        setStatus(admin, 1, "active").andExpect(status().isOk());
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner)).andExpect(status().isOk());
        login("right-password").andExpect(status().isOk());
    }

    @Test
    void aDatabaseOutageDoesNotLookLikeAnExpiredLogin() throws Exception {
        jdbc.execute("DROP TABLE users");
        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer(1, "learner", "learner")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("SERVICE_UNAVAILABLE"));
    }

    private ResultActions login(String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"username\":\"learner\",\"password\":\"" + password + "\"}"));
    }

    private ResultActions setStatus(String token, long id, String status) throws Exception {
        return mvc.perform(put("/api/v1/admin/users/" + id + "/status").header("Authorization", token)
                .contentType("application/json").content("{\"status\":\"" + status + "\"}"));
    }

    @Test
    void scenarioDetailKeepsScenarioAndVersionIdentifiersDistinct() {
        jdbc.execute("""
                CREATE TABLE scenarios (
                    id BIGINT, publish_status VARCHAR(32), current_version_id BIGINT,
                    title VARCHAR(128), summary VARCHAR(512), difficulty VARCHAR(32), topic VARCHAR(64), place VARCHAR(16)
                )
                """);
        jdbc.execute("""
                CREATE TABLE scenario_versions (
                    id BIGINT, version_no INT, background VARCHAR(500), learner_role VARCHAR(128),
                    ai_role VARCHAR(128), communication_goal VARCHAR(500), opening_text VARCHAR(500),
                    rules_json VARCHAR(500), initial_state_json VARCHAR(500),
                    completion_rules_json VARCHAR(500), feedback_policy_json VARCHAR(500)
                )
                """);
        jdbc.update("INSERT INTO scenarios VALUES (3,'published',9,'Title','Summary','A2','Topic','hotel')");
        jdbc.update("""
                INSERT INTO scenario_versions VALUES
                    (9,2,'Background','Learner','Partner','Goal','Opening','{}','{}','{}',NULL)
                """);
        var details = scenarios.detail(3L);
        assertEquals(3L, details.scenarioId());
        assertEquals(9L, details.versionId());
        assertEquals(2, details.versionNumber());
        assertEquals("hotel", details.place());
    }

    private String bearer(long id, String username, String role) {
        return "Bearer " + tokens.createToken(id, username, role);
    }
}
