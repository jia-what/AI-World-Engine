package com.aiworldengine.modules.user;

import com.aiworldengine.shared.security.JwtTokenService;
import com.aiworldengine.shared.store.ShortLivedStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Codes are read from the mails and from the store, never from an answer of the server. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sign-up-flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class SignUpAndResetFlowTest {
    private static final String LI = "li.ming@example.test";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;
    @Autowired private PasswordEncoder passwords;
    @Autowired private ShortLivedStore store;
    @MockBean private JavaMailSender mail;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(64) UNIQUE, email VARCHAR(128) UNIQUE,
                    password_hash VARCHAR(100), role VARCHAR(32), status VARCHAR(32), stamp VARCHAR(16) DEFAULT 'sail',
                    daily_turns INT DEFAULT 10, daily_reviews INT DEFAULT 15, toured BOOLEAN DEFAULT FALSE, start_level VARCHAR(2), token_version INT DEFAULT 0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
                """);
        db.execute("CREATE TABLE system_settings(name VARCHAR(32) PRIMARY KEY, setting_value VARCHAR(100))");
        db.update("INSERT INTO users(username, email, password_hash, role, status) VALUES('anna','anna@example.test',?,'learner','active')",
                passwords.encode("right-password"));
    }

    private JsonNode call(HttpMethod method, String url, String token, Map<String, ?> body) throws Exception {
        var request = request(method, "/api/v1" + url).contentType("application/json").content(json.writeValueAsString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    private String picture() throws Exception {
        var answer = json.readTree(mvc.perform(get("/api/v1/auth/captcha")).andReturn().getResponse().getContentAsByteArray());
        assertTrue(answer.at("/data/image").asText().startsWith("data:image/png;base64,"));
        return answer.at("/data/id").asText();
    }

    private String askCode(String purpose, String email) throws Exception {
        String id = picture();
        return call(HttpMethod.POST, "/auth/email-code", null, Map.of("purpose", purpose, "email", email,
                "captchaId", id, "captcha", store.get("captcha:" + id).toLowerCase())).at("/error/code").asText();
    }

    private String mailedCode(String to) {
        var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, timeout(3000)).send(sent.capture());
        assertEquals(to, sent.getValue().getTo()[0]);
        org.mockito.Mockito.clearInvocations(mail);
        return sent.getValue().getText().replaceAll("(?s).*验证码是 (\\d{6}).*", "$1");
    }

    private JsonNode login(String name, String password) throws Exception {
        String id = picture();
        return call(HttpMethod.POST, "/auth/login", null, Map.of("username", name, "password", password,
                "captchaId", id, "captcha", store.get("captcha:" + id)));
    }

    private JsonNode register(String name, String code) throws Exception {
        return call(HttpMethod.POST, "/auth/register", null, Map.of("username", name, "password", "secret-1", "email", LI, "code", code));
    }

    @Test
    void anAccountNeedsACodeFromItsOwnMailbox() throws Exception {
        db.update("INSERT INTO system_settings VALUES('dailyTurns', '6')");
        assertEquals("", askCode("register", "Li.Ming@Example.test"));
        String code = mailedCode(LI);
        assertEquals("CODE_TOO_SOON", askCode("register", LI));

        assertEquals("VALIDATION_ERROR", register("li ming!", code).at("/error/code").asText());
        assertEquals("SENSITIVE_WORD", register("bitch88", code).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", register("anna", code).at("/error/code").asText());
        assertEquals("CODE_WRONG", register("liming", code.equals("000000") ? "000001" : "000000").at("/error/code").asText());
        // None of these has used the code up.
        assertEquals("learner", register("liming", code).at("/data/role").asText());
        assertEquals(LI, db.queryForObject("SELECT email FROM users WHERE username='liming'", String.class));
        assertEquals("6 15", db.queryForObject("SELECT CONCAT(daily_turns, ' ', daily_reviews) FROM users WHERE username='liming'", String.class));
        assertEquals("liming", login("liming", "secret-1").at("/data/user/username").asText());

        assertEquals("CODE_WRONG", register("another", code).at("/error/code").asText());
        assertEquals("EMAIL_ALREADY_IN_USE", askCode("register", LI));
    }

    @Test
    void thePictureIsGoodForOneTry() throws Exception {
        String id = picture();
        String answer = store.get("captcha:" + id);
        var body = new java.util.HashMap<>(Map.of("username", "anna", "password", "right-password", "captchaId", id, "captcha", "????"));
        assertEquals("CAPTCHA_WRONG", call(HttpMethod.POST, "/auth/login", null, body).at("/error/code").asText());
        body.put("captcha", answer);
        assertEquals("CAPTCHA_WRONG", call(HttpMethod.POST, "/auth/login", null, body).at("/error/code").asText());
        body.remove("captcha");
        assertEquals("VALIDATION_ERROR", call(HttpMethod.POST, "/auth/login", null, body).at("/error/code").asText());
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void fiveWrongPasswordsCloseTheAccountUntilItIsReset() throws Exception {
        for (int i = 0; i < 5; i++) {
            // However the name is written, it is the same account.
            var refused = login(i % 2 == 0 ? "anna" : " anna ", "wrong-password").path("error");
            assertEquals("LOGIN_FAILED", refused.path("code").asText());
            assertEquals(i > 1, refused.path("message").asText().contains("15 分钟"));
        }
        assertEquals("PASSWORD_LOCKED", login("anna", "right-password").at("/error/code").asText());
        for (int i = 0; i < 5; i++) {
            assertEquals("LOGIN_FAILED", login("nobody", "wrong-password").at("/error/code").asText());
        }
        assertEquals("PASSWORD_LOCKED", login("Nobody", "wrong-password").at("/error/code").asText());

        String elsewhere = tokens.createToken(1L, "anna", "learner", 0);
        assertEquals("", askCode("reset", "anna@example.test"));
        String code = mailedCode("anna@example.test");
        var body = Map.of("email", "Anna@example.test", "code", code, "password", "new-password");
        assertEquals("anna", call(HttpMethod.POST, "/auth/password-reset", null, body).at("/data/username").asText());
        assertEquals("CODE_WRONG", call(HttpMethod.POST, "/auth/password-reset", null, body).at("/error/code").asText());
        assertEquals("anna", login("anna", "new-password").at("/data/user/username").asText());
        assertEquals("UNAUTHORIZED", call(HttpMethod.PUT, "/users/me", elsewhere, Map.of()).at("/error/code").asText());
    }

    @Test
    void aStrangerLearnsNothingAndCannotGuess() throws Exception {
        assertEquals("", askCode("reset", "nobody@example.test"));
        assertEquals("CODE_TOO_SOON", askCode("reset", "nobody@example.test"));
        verify(mail, never()).send(any(SimpleMailMessage.class));

        assertEquals("", askCode("reset", "anna@example.test"));
        String code = mailedCode("anna@example.test");
        for (int i = 0; i < 5; i++) {
            assertEquals("CODE_WRONG", call(HttpMethod.POST, "/auth/password-reset", null, Map.of("email", "anna@example.test",
                    "code", code.equals("111111") ? "222222" : "111111", "password", "new-password")).at("/error/code").asText());
        }
        assertEquals("CODE_WRONG", call(HttpMethod.POST, "/auth/password-reset", null,
                Map.of("email", "anna@example.test", "code", code, "password", "new-password")).at("/error/code").asText());
        assertEquals("anna", login("anna", "right-password").at("/data/user/username").asText());
        // A code for a new password does not open an account, and the other way round.
        assertFalse(register("liming", code).path("success").asBoolean());
    }

    @Test
    void aFailedMailCanBeAskedForAgainAtOnce() throws Exception {
        doThrow(new MailSendException("no such mailbox")).when(mail).send(any(SimpleMailMessage.class));
        assertEquals("MAIL_FAILED", askCode("register", LI));
        doNothing().when(mail).send(any(SimpleMailMessage.class));
        assertEquals("", askCode("register", LI));
    }

    @Test
    void aNewAddressIsProvedAndTakesThePassword() throws Exception {
        String anna = tokens.createToken(1L, "anna", "learner", 0);
        db.update("INSERT INTO users(username, email, role, status) VALUES('ben','ben@example.test','learner','active')");
        assertEquals("EMAIL_ALREADY_IN_USE", call(HttpMethod.POST, "/users/me/email-code", anna, Map.of("email", "ben@example.test")).at("/error/code").asText());
        assertEquals("VALIDATION_ERROR", call(HttpMethod.POST, "/users/me/email-code", anna, Map.of("email", "anna@example.test")).at("/error/code").asText());
        assertTrue(call(HttpMethod.POST, "/users/me/email-code", anna, Map.of("email", "new@example.test")).at("/data/mailed").asBoolean());
        String code = mailedCode("new@example.test");
        assertEquals("WRONG_PASSWORD", call(HttpMethod.PUT, "/users/me/email", anna,
                Map.of("email", "new@example.test", "code", code, "password", "wrong-password")).at("/error/code").asText());
        assertEquals("n***@example.test", call(HttpMethod.PUT, "/users/me/email", anna,
                Map.of("email", "new@example.test", "code", code, "password", "right-password")).at("/data/email").asText());
        assertEquals("new@example.test", db.queryForObject("SELECT email FROM users WHERE id=1", String.class));
    }
}
