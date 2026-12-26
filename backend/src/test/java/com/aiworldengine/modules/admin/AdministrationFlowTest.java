package com.aiworldengine.modules.admin;

import com.aiworldengine.shared.security.JwtTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

/** Settings, notices, the deletion of drafts, and the log all of them leave behind */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:administration-flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=mock",
        "app.ai.daily-limit=77"
})
@AutoConfigureMockMvc
class AdministrationFlowTest {
    private static final LocalDateTime NOW = LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withNano(0);

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenService tokens;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(64), email VARCHAR(128), password_hash VARCHAR(100),
                    role VARCHAR(16), status VARCHAR(16), stamp VARCHAR(16), daily_turns INT DEFAULT 10,
                    daily_reviews INT DEFAULT 15, toured BOOLEAN DEFAULT FALSE, start_level VARCHAR(2), token_version INT DEFAULT 0, created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                INSERT INTO users(username, role, status) VALUES('learner','learner','active'),('admin','admin','active'),
                    ('other','admin','active');
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE system_settings(name VARCHAR(32) PRIMARY KEY, setting_value VARCHAR(100));
                CREATE TABLE notices(id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(40), body TEXT, pinned BOOLEAN,
                    starts_at DATETIME, ends_at DATETIME, created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE notice_reads(notice_id BIGINT, user_id BIGINT, read_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY(notice_id, user_id), FOREIGN KEY(notice_id) REFERENCES notices(id));
                CREATE TABLE scenarios(id BIGINT PRIMARY KEY, title VARCHAR(128), publish_status VARCHAR(32), current_version_id BIGINT, room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_versions(id BIGINT PRIMARY KEY, scenario_id BIGINT, FOREIGN KEY(scenario_id) REFERENCES scenarios(id));
                CREATE TABLE scenario_preps(scenario_id BIGINT PRIMARY KEY, FOREIGN KEY(scenario_id) REFERENCES scenarios(id));
                CREATE TABLE scenario_prep_items(scenario_id BIGINT, FOREIGN KEY(scenario_id) REFERENCES scenario_preps(scenario_id));
                CREATE TABLE learning_instances(scenario_id BIGINT);
                CREATE TABLE study_places(scenario_id BIGINT);
                INSERT INTO scenarios(id, title, publish_status, current_version_id) VALUES(1,'草稿','draft',11),(2,'练过的草稿','draft',12),(3,'酒店','published',13),(4,'旧情景','archived',14);
                INSERT INTO scenario_versions VALUES(11,1),(12,2),(13,3),(14,4),(15,1);
                INSERT INTO scenario_preps VALUES(1),(3);
                INSERT INTO scenario_prep_items VALUES(1),(1),(3);
                INSERT INTO learning_instances VALUES(2);
                """);
    }

    private JsonNode call(long user, HttpMethod method, String url, Object body) throws Exception {
        var request = request(method, "/api/v1" + url).contentType("application/json");
        if (body != null) {
            request.content(json.writeValueAsString(body));
        }
        if (user > 0) {
            String role = user == 1 ? "learner" : "admin";
            request.header("Authorization", "Bearer " + tokens.createToken(user, role, role, 0));
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    private static String error(JsonNode answer) {
        return answer.at("/error/code").asText();
    }

    private List<String> logged() throws Exception {
        List<String> lines = new ArrayList<>();
        call(2, HttpMethod.GET, "/admin/logs", null).at("/data/items").forEach(entry ->
                lines.add(entry.path("username").asText() + " " + entry.path("action").asText() + " " + entry.path("target").asText()));
        return lines;
    }

    @Test
    void onlyADraftNobodyHasUsedCanBeDeleted() throws Exception {
        for (int used : new int[]{2, 3, 4}) {
            assertEquals("SCENARIO_IN_USE", error(call(2, HttpMethod.DELETE, "/admin/scenarios/" + used, null)));
        }
        assertEquals("FORBIDDEN", error(call(1, HttpMethod.DELETE, "/admin/scenarios/1", null)));
        assertEquals("", error(call(2, HttpMethod.DELETE, "/admin/scenarios/1", null)));
        assertEquals("NOT_FOUND", error(call(2, HttpMethod.DELETE, "/admin/scenarios/1", null)));
        assertEquals(List.of(2L, 3L, 4L), db.queryForList("SELECT id FROM scenarios ORDER BY id", Long.class));
        assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM scenario_versions", Integer.class));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM scenario_prep_items", Integer.class));
        assertEquals(List.of("admin scenario.delete 草稿"), logged());
    }

    @Test
    void aSettingCountsAtOnceAndOnlyChangesAreLogged() throws Exception {
        JsonNode page = call(2, HttpMethod.GET, "/admin/settings", null).path("data");
        assertEquals("{\"aiDailyLimit\":77,\"signUpOpen\":true,\"dailyTurns\":10,\"dailyReviews\":15,\"ownScenarios\":true,\"ownDaily\":3}", page.path("settings").toString());
        assertTrue(page.path("aiModel").isNull());
        var next = new HashMap<String, Object>(Map.of("aiDailyLimit", 0, "signUpOpen", false, "dailyTurns", 5, "dailyReviews", 15,
                "ownScenarios", true, "ownDaily", 3));
        assertEquals("", error(call(2, HttpMethod.PUT, "/admin/settings", next)));
        assertEquals("", error(call(2, HttpMethod.PUT, "/admin/settings", next)));
        assertEquals(1, logged().size());
        assertEquals("每天的 AI 次数 77 → 0；注册 关闭；默认对话目标 10 → 5",
                db.queryForObject("SELECT detail FROM admin_logs", String.class));
        assertFalse(call(0, HttpMethod.GET, "/auth/options", null).at("/data/signUpOpen").asBoolean());
        assertEquals("SIGN_UP_CLOSED", error(call(0, HttpMethod.POST, "/auth/email-code", Map.of("purpose", "register",
                "email", "li@example.test", "captchaId", "x", "captcha", "abcd"))));
        assertEquals("SIGN_UP_CLOSED", error(call(0, HttpMethod.POST, "/auth/register", Map.of("username", "liming",
                "password", "secret-1", "email", "li@example.test", "code", "123456"))));

        next.put("aiDailyLimit", 10001);
        assertEquals("VALIDATION_ERROR", error(call(2, HttpMethod.PUT, "/admin/settings", next)));
        next.remove("aiDailyLimit");
        assertEquals("VALIDATION_ERROR", error(call(2, HttpMethod.PUT, "/admin/settings", next)));
        assertEquals("FORBIDDEN", error(call(1, HttpMethod.GET, "/admin/settings", null)));
        assertEquals("FORBIDDEN", error(call(1, HttpMethod.GET, "/admin/logs", null)));
    }

    private static Map<String, Object> notice(String title, LocalDateTime from, LocalDateTime to, String link) {
        var span = new HashMap<String, Object>(Map.of("text", "看这里", "bold", true));
        span.put("link", link);
        var draft = new HashMap<String, Object>(Map.of("title", title, "pinned", false, "startsAt", from.toString(), "body", List.of(
                Map.of("kind", "h", "spans", List.of(Map.of("text", "<b>标题</b>", "bold", false))),
                Map.of("kind", "p", "spans", List.of(Map.of("text", "  ", "bold", false))),
                Map.of("kind", "ul", "spans", List.of(span)))));
        draft.put("endsAt", to == null ? null : to.toString());
        return draft;
    }

    @Test
    void noticesAreShownInTheirTimeAndAskedForOnce() throws Exception {
        long shown = call(2, HttpMethod.POST, "/admin/notices", notice("正在", NOW.minusHours(1), null, "https://example.com/a")).path("data").asLong();
        call(2, HttpMethod.POST, "/admin/notices", notice("以后", NOW.plusDays(1), null, null));
        call(2, HttpMethod.POST, "/admin/notices", notice("从前", NOW.minusDays(2), NOW.minusDays(1), null));
        var pinned = notice("置顶", NOW.minusDays(3), NOW.plusDays(1), null);
        pinned.put("pinned", true);
        call(2, HttpMethod.POST, "/admin/notices", pinned);

        JsonNode mine = call(1, HttpMethod.GET, "/notices", null).path("data");
        assertEquals(List.of("置顶", "正在"), mine.findValuesAsText("title"));
        // The empty paragraph is gone, and what looks like HTML is just text.
        assertEquals(2, mine.at("/1/body").size());
        assertEquals("<b>标题</b>", mine.at("/1/body/0/spans/0/text").asText());
        assertEquals("https://example.com/a", mine.at("/1/body/1/spans/0/link").asText());
        for (int i = 0; i < 2; i++) {
            assertEquals("", error(call(1, HttpMethod.POST, "/notices/" + shown + "/read", null)));
        }
        call(1, HttpMethod.POST, "/notices/999/read", null);
        mine = call(1, HttpMethod.GET, "/notices", null).path("data");
        assertEquals("false true", mine.at("/0/read").asText() + " " + mine.at("/1/read").asText());

        JsonNode all = call(2, HttpMethod.GET, "/admin/notices", null).path("data");
        assertEquals("{\"all\":4,\"showing\":2,\"waiting\":1,\"ended\":1}", all.path("counts").toString());
        assertEquals(List.of("showing", "waiting", "showing", "ended"), all.path("items").findValuesAsText("state"));
        assertEquals(1, all.at("/items/2/readers").asInt());
        assertEquals(1, call(2, HttpMethod.GET, "/admin/notices?filter=ended", null).at("/data/items").size());

        assertEquals("", error(call(3, HttpMethod.PUT, "/admin/notices/" + shown, notice("改过", NOW.minusHours(1), null, null))));
        assertEquals("", error(call(3, HttpMethod.DELETE, "/admin/notices/" + shown, null)));
        assertEquals("NOT_FOUND", error(call(3, HttpMethod.DELETE, "/admin/notices/" + shown, null)));
        assertEquals("other notice.delete 改过", logged().get(0));
        JsonNode logs = call(2, HttpMethod.GET, "/admin/logs?filter=notice&keyword=OTHER", null).path("data");
        assertEquals(2, logs.path("items").size());
        assertEquals("原标题：正在", logs.at("/items/1/detail").asText());
        assertEquals(2, logs.at("/counts/notice").asInt());
    }

    @Test
    void aNoticeNeedsWordsARealLinkAndAnEndAfterItsStart() throws Exception {
        for (var bad : List.of(notice(" ", NOW, null, null), notice("t", NOW, NOW, null), notice("t", NOW, null, "javascript:alert(1)"),
                notice("t", NOW, null, "https://x.test/\" onclick=\"a"))) {
            assertEquals("VALIDATION_ERROR", error(call(2, HttpMethod.POST, "/admin/notices", bad)));
        }
        var empty = notice("t", NOW, null, null);
        empty.put("body", List.of(Map.of("kind", "p", "spans", List.of())));
        assertEquals("VALIDATION_ERROR", error(call(2, HttpMethod.POST, "/admin/notices", empty)));
        empty.put("body", List.of(Map.of("kind", "script", "spans", List.of(Map.of("text", "a", "bold", false)))));
        assertEquals("VALIDATION_ERROR", error(call(2, HttpMethod.POST, "/admin/notices", empty)));
        assertEquals("FORBIDDEN", error(call(1, HttpMethod.POST, "/admin/notices", notice("t", NOW, null, null))));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM notices", Integer.class));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM admin_logs", Integer.class));
    }
}
