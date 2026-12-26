package com.aiworldengine.modules.user;

import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.shared.security.JwtTokenService;
import com.aiworldengine.shared.store.ShortLivedStore;
import com.jayway.jsonpath.JsonPath;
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
    @Autowired private ShortLivedStore store;

    @BeforeEach
    void setUp() {
        store.remove("wrong-password:1");
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("""
                CREATE TABLE users (
                    id BIGINT PRIMARY KEY, username VARCHAR(64) UNIQUE, email VARCHAR(128) UNIQUE,
                    password_hash VARCHAR(100), role VARCHAR(32), status VARCHAR(32),
                    stamp VARCHAR(16) DEFAULT 'sail', daily_turns INT DEFAULT 10, daily_reviews INT DEFAULT 15, toured BOOLEAN DEFAULT FALSE, start_level VARCHAR(2),
                    token_version INT DEFAULT 0, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);
        jdbc.execute("""
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                """);
        jdbc.update("""
                INSERT INTO users(id, username, email, role, status) VALUES
                    (1,'learner','original@example.test','learner','active'),
                    (2,'administrator','occupied@example.test','admin','active')
                """);
    }

    private void createStudyTables() {
        jdbc.execute("""
                CREATE TABLE learning_instances(user_id BIGINT, scenario_id BIGINT);
                CREATE TABLE interaction_turns(user_id BIGINT, status VARCHAR(32), created_at DATETIME);
                CREATE TABLE review_logs(user_id BIGINT, review_date DATE);
                CREATE TABLE sentence_corrections(user_id BIGINT, created_at DATETIME);
                """);
    }

    @Test
    void theIntroductionIsShownOnceAndSkippingItKeepsTheChosenLevel() throws Exception {
        var learner = bearer(1, "learner", "learner");
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner)).andExpect(jsonPath("$.data.toured").value(false));
        for (String body : new String[]{"{\"level\":\"A2\"}", "{}"}) {
            mvc.perform(put("/api/v1/users/me/tour").header("Authorization", learner).contentType("application/json").content(body))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/v1/users/me").header("Authorization", learner))
                    .andExpect(jsonPath("$.data.toured").value(true)).andExpect(jsonPath("$.data.startLevel").value("A2"));
        }
        mvc.perform(put("/api/v1/users/me/tour").header("Authorization", learner).contentType("application/json").content("{\"level\":\"D1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void accountsAreFilteredSearchedAndShownWithTheirLastDayOfStudy() throws Exception {
        createStudyTables();
        jdbc.update("INSERT INTO users(id, username, role, status, stamp) VALUES(3,'Lea%','learner','disabled','light')");
        jdbc.execute("""
                INSERT INTO learning_instances VALUES(1,5),(1,6);
                INSERT INTO interaction_turns VALUES(1,'committed','2026-12-01 10:00:00'),(1,'failed','2026-12-09 10:00:00');
                INSERT INTO review_logs VALUES(1,'2026-12-03');
                INSERT INTO sentence_corrections VALUES(1,'2026-12-02 23:59:00');
                """);
        var admin = bearer(2, "administrator", "admin");
        accounts(admin, "").andExpect(jsonPath("$.data.items", hasSize(3)))
                .andExpect(jsonPath("$.data.counts.all").value(3)).andExpect(jsonPath("$.data.counts.learner").value(2))
                .andExpect(jsonPath("$.data.counts.admin").value(1)).andExpect(jsonPath("$.data.counts.disabled").value(1))
                .andExpect(jsonPath("$.data.items[0].stamp").value("light"))
                .andExpect(jsonPath("$.data.items[0].lastStudy").isEmpty())
                .andExpect(jsonPath("$.data.items[2].lastStudy").value("2026-12-03"))
                .andExpect(jsonPath("$.data.items[2].practices").value(2));
        accounts(admin, "?filter=disabled").andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].userId").value(3)).andExpect(jsonPath("$.data.counts.all").value(3));
        accounts(admin, "?filter=learner&keyword=LEARN").andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].userId").value(1)).andExpect(jsonPath("$.data.counts.all").value(1));
        accounts(admin, "?keyword=%25").andExpect(jsonPath("$.data.items", hasSize(1)));
        accounts(admin, "?page=2").andExpect(jsonPath("$.data.items", hasSize(0))).andExpect(jsonPath("$.data.counts.all").value(3));
        var file = mvc.perform(get("/api/v1/admin/users/export").header("Authorization", admin)).andExpect(status().isOk()).andReturn();
        var rows = com.aiworldengine.shared.web.ExcelFile.read(
                new java.io.ByteArrayInputStream(file.getResponse().getContentAsByteArray()), 6, 10);
        assertEquals(java.util.List.of("learner", "学习者", "正常", "2", "2026-12-03"), rows.get(3).subList(0, 5));
        assertEquals(4, rows.size());
        assertEquals("user.export", jdbc.queryForObject("SELECT action FROM admin_logs", String.class));
        accounts(admin, "?filter=active").andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        accounts(admin, "?page=0").andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    private ResultActions accounts(String token, String query) throws Exception {
        return mvc.perform(get(java.net.URI.create("/api/v1/admin/users" + query)).header("Authorization", token));
    }

    @Test
    void scenariosAreCountedFilteredAndSearched() throws Exception {
        jdbc.execute("""
                CREATE TABLE scenarios(id BIGINT, code VARCHAR(64), title VARCHAR(128), difficulty VARCHAR(2), topic VARCHAR(64),
                    publish_status VARCHAR(32), current_version_id BIGINT, place VARCHAR(16), room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_versions(id BIGINT, version_no INT);
                CREATE TABLE scenario_prep_items(scenario_id BIGINT);
                CREATE TABLE learning_instances(scenario_id BIGINT);
                CREATE TABLE study_places(scenario_id BIGINT, island_id BIGINT, plot INT);
                INSERT INTO scenarios(id, code, title, difficulty, topic, publish_status, current_version_id, place) VALUES(1,'hotel','酒店入住','A2','travel','published',11,'hotel'),
                    (2,'ai-1','Library Card','A2','library','draft',12,'library'),(3,'bank','银行','B1','bank','archived',13,'house');
                INSERT INTO scenario_versions VALUES(11,4),(12,1),(13,1);
                INSERT INTO scenario_prep_items VALUES(1),(1);
                INSERT INTO learning_instances VALUES(1),(1),(1),(3);
                INSERT INTO study_places VALUES(1,1,1);
                """);
        var admin = bearer(2, "administrator", "admin");
        var url = "/api/v1/admin/scenarios";
        mvc.perform(get(url).header("Authorization", admin)).andExpect(jsonPath("$.data.items", hasSize(3)))
                .andExpect(jsonPath("$.data.counts.all").value(3)).andExpect(jsonPath("$.data.counts.draft").value(1))
                .andExpect(jsonPath("$.data.counts.published").value(1)).andExpect(jsonPath("$.data.counts.archived").value(1))
                .andExpect(jsonPath("$.data.items[1].generated").value(true))
                .andExpect(jsonPath("$.data.items[2].place").value("hotel"))
                .andExpect(jsonPath("$.data.items[2].versionNumber").value(4))
                .andExpect(jsonPath("$.data.items[2].prepItems").value(2))
                .andExpect(jsonPath("$.data.items[2].practices").value(3))
                .andExpect(jsonPath("$.data.items[2].onMap").value(true))
                .andExpect(jsonPath("$.data.items[0].onMap").value(false));
        mvc.perform(get(url).param("status", "draft").param("keyword", " library ").header("Authorization", admin))
                .andExpect(jsonPath("$.data.items", hasSize(1))).andExpect(jsonPath("$.data.counts.all").value(1));
        mvc.perform(get(url).param("keyword", "入住").header("Authorization", admin))
                .andExpect(jsonPath("$.data.items[0].scenarioId").value(1));
        mvc.perform(get(url).param("status", "gone").header("Authorization", admin))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(get(url).param("keyword", "x".repeat(65)).header("Authorization", admin))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void profileUpdatesOnlyTheOwnAccount() throws Exception {
        var learner = bearer(1, "learner", "learner");
        mvc.perform(put("/api/v1/users/me").header("Authorization", learner)
                        .contentType("application/json").content("""
                                {"stamp":"palm","dailyTurns":20,"dailyReviews":30}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.email").value("or***l@example.test"))
                .andExpect(jsonPath("$.data.role").value("learner"));
        mvc.perform(get("/api/v1/users/me").header("Authorization", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stamp").value("palm"))
                .andExpect(jsonPath("$.data.dailyTurns").value(20))
                .andExpect(jsonPath("$.data.dailyReviews").value(30));
        assertEquals("sail", jdbc.queryForObject("SELECT stamp FROM users WHERE id = 2", String.class));
        for (String bad : new String[]{"{\"stamp\":\"../x\",\"dailyTurns\":5,\"dailyReviews\":5}",
                "{\"stamp\":\"bike\",\"dailyTurns\":0,\"dailyReviews\":5}",
                "{\"stamp\":\"bike\",\"dailyTurns\":5,\"dailyReviews\":101}", "{}"}) {
            mvc.perform(put("/api/v1/users/me").header("Authorization", learner).contentType("application/json").content(bad))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
    }

    @Test
    void aNewPasswordNeedsTheOldOneAndSignsOutOtherDevices() throws Exception {
        jdbc.update("UPDATE users SET password_hash = ? WHERE id = 1", passwords.encode("right-password"));
        var elsewhere = bearer(1, "learner", "learner");
        changePassword(elsewhere, "wrong-password", "new-password").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("WRONG_PASSWORD"));
        for (String bad : new String[]{"short", "right-password", "密".repeat(25), ""}) {
            changePassword(elsewhere, "right-password", bad).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        mvc.perform(get("/api/v1/users/me").header("Authorization", elsewhere)).andExpect(status().isOk());

        String answer = changePassword(elsewhere, "right-password", "new-password").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String renewed = "Bearer " + JsonPath.read(answer, "$.data.accessToken");
        mvc.perform(get("/api/v1/users/me").header("Authorization", elsewhere)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization", renewed)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(1));
        login("right-password").andExpect(jsonPath("$.error.code").value("LOGIN_FAILED"));
        String again = login("new-password").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.stamp").value("sail")).andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + JsonPath.read(again, "$.data.accessToken")))
                .andExpect(status().isOk());
        // Nobody else is signed out.
        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer(2, "administrator", "admin")))
                .andExpect(status().isOk());
    }

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mvc.perform(put("/api/v1/users/me/password").header("Authorization", token).contentType("application/json")
                .content("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}"));
    }

    @Test
    void adminQueriesRequireASignedAdminIdentityAndACurrentActiveRole() throws Exception {
        createStudyTables();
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

    /** The answer to the picture is taken from the store, where only the server can see it. */
    private ResultActions login(String password) throws Exception {
        String id = JsonPath.read(mvc.perform(get("/api/v1/auth/captcha")).andReturn().getResponse().getContentAsString(), "$.data.id");
        return mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"username\":\"learner\",\"password\":\"" + password + "\",\"captchaId\":\"" + id
                        + "\",\"captcha\":\"" + store.get("captcha:" + id) + "\"}"));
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
                    title VARCHAR(128), summary VARCHAR(512), difficulty VARCHAR(32), topic VARCHAR(64), place VARCHAR(16), focus VARCHAR(8), room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200)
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
        jdbc.update("INSERT INTO scenarios(id, publish_status, current_version_id, title, summary, difficulty, topic, place, focus) VALUES (3,'published',9,'Title','Summary','A2','Topic','hotel','tone')");
        jdbc.update("""
                INSERT INTO scenario_versions VALUES
                    (9,2,'Background','Learner','Partner','Goal','Opening','{}','{}','{}',NULL)
                """);
        var details = scenarios.detail(3L);
        assertEquals(3L, details.scenarioId());
        assertEquals(9L, details.versionId());
        assertEquals(2, details.versionNumber());
        assertEquals("hotel", details.place());
        assertEquals("tone", details.focus());
    }

    private String bearer(long id, String username, String role) {
        return "Bearer " + tokens.createToken(id, username, role, 0);
    }
}
