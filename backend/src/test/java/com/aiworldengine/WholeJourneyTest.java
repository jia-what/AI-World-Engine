package com.aiworldengine;

import com.aiworldengine.shared.store.ShortLivedStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * One learner from signing up to the last house of the map, then the administrator, on MySQL with the tables and the
 * scenarios of a fresh installation. The other tests bring small tables of their own; this one shows that everything
 * fits together. It works in a database it creates and drops, never in the learning database.
 */
@SpringBootTest(properties = "app.ai.provider=mock")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "TEST_MYSQL_SERVER", matches = "jdbc:mysql://[a-zA-Z0-9.\\-]+:[0-9]+")
class WholeJourneyTest {
    private static final String SCHEMA = "awe_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String OPTIONS = "?useUnicode=true&characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC";
    /** For the two oldest scenarios, whose simulated partner follows a script instead of keywords. */
    private static final Map<String, List<String>> SCRIPTS = Map.of(
            "hotel-check-in", List.of("Hello, I would like to check in.", "The reservation is under Li.", "Here is my passport."),
            "restaurant-ordering", List.of("Hello, a table for one.", "I would like the pasta.", "Could I pay by card?"));

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private ObjectMapper json;
    @Autowired private ShortLivedStore store;
    @MockBean private JavaMailSender mail;
    private String token;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) throws Exception {
        server().execute("CREATE DATABASE " + SCHEMA + " DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        var fresh = source(SCHEMA);
        for (String script : List.of("schema.sql", "data.sql")) {
            String sql = Files.readString(Path.of("src/main/resources/db", script)).replace("ai_english_learning", SCHEMA);
            var populator = new ResourceDatabasePopulator(new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
            populator.setSqlScriptEncoding("UTF-8");
            populator.setCommentPrefixes("--", "# ");
            populator.execute(fresh);
        }
        registry.add("spring.datasource.url", () -> System.getenv("TEST_MYSQL_SERVER") + "/" + SCHEMA + OPTIONS);
        registry.add("spring.datasource.username", () -> System.getenv("TEST_MYSQL_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("TEST_MYSQL_PASSWORD"));
    }

    @AfterAll
    static void dropDatabase() {
        server().execute("DROP DATABASE IF EXISTS " + SCHEMA);
    }

    private static DriverManagerDataSource source(String schema) {
        return new DriverManagerDataSource(System.getenv("TEST_MYSQL_SERVER") + "/" + schema + OPTIONS,
                System.getenv("TEST_MYSQL_USER"), System.getenv("TEST_MYSQL_PASSWORD"));
    }

    private static JdbcTemplate server() {
        return new JdbcTemplate(source(""));
    }

    private JsonNode send(HttpMethod method, String url, Object body) throws Exception {
        var request = request(method, "/api/v1" + url);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType("application/json").content(json.writeValueAsBytes(body));
        }
        return json.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    private JsonNode ok(HttpMethod method, String url, Object body) throws Exception {
        JsonNode answer = send(method, url, body);
        assertTrue(answer.path("success").asBoolean(), () -> method + " " + url + ": " + answer);
        return answer.path("data");
    }

    private JsonNode get(String url) throws Exception {
        return ok(HttpMethod.GET, url, null);
    }

    private JsonNode post(String url, Object body) throws Exception {
        return ok(HttpMethod.POST, url, body);
    }

    private Map<String, Object> withPicture(Map<String, Object> body) throws Exception {
        String id = get("/auth/captcha").path("id").asText();
        var all = new HashMap<>(body);
        all.put("captchaId", id);
        all.put("captcha", store.get("captcha:" + id));
        return all;
    }

    private void signIn(String name) throws Exception {
        token = null;
        token = post("/auth/login", withPicture(Map.of("username", name, "password", "secret-1"))).path("accessToken").asText();
    }

    /** The houses of every chapter in the order of their road */
    private List<List<JsonNode>> chapters() throws Exception {
        List<List<JsonNode>> all = new ArrayList<>();
        for (JsonNode chapter : get("/study-map")) {
            List<JsonNode> road = new ArrayList<>();
            chapter.path("islands").forEach(island -> island.path("steps").forEach(road::add));
            all.add(road);
        }
        return all;
    }

    private static List<String> states(List<JsonNode> road) {
        return road.stream().map(house -> house.path("status").asText()).toList();
    }

    /** The house after the last passed one is open, and the first two of a chapter are from the start. */
    private static List<String> expected(int houses, int passed) {
        return IntStream.range(0, houses).mapToObj(i -> i < passed ? "done" : i < Math.max(2, passed + 1) ? "ready" : "locked").toList();
    }

    /** What to say in the scenario, one line for each task. */
    private List<String> lines(long scenario) throws Exception {
        var row = db.queryForMap("SELECT s.code, v.rules_json rules FROM scenarios s JOIN scenario_versions v ON v.id=s.current_version_id WHERE s.id=?", scenario);
        List<String> lines = new ArrayList<>(SCRIPTS.getOrDefault(String.valueOf(row.get("code")), List.of()));
        if (lines.isEmpty()) {
            json.readTree(String.valueOf(row.get("rules"))).path("demoKeywords").forEach(words -> lines.add("Well, " + words.get(0).asText() + "."));
        }
        assertFalse(lines.isEmpty(), "Nothing to say in " + row.get("code"));
        return lines;
    }

    /** Talks until every task is done and completes the conversation. */
    private JsonNode talk(long instance, long scenario) throws Exception {
        String state = "";
        for (String line : lines(scenario)) {
            JsonNode turn = post("/instances/" + instance + "/turns", Map.of("clientTurnKey", UUID.randomUUID().toString(), "inputText", line));
            assertFalse(turn.path("presentationText").asText().isBlank());
            state = turn.path("completionStatus").asText();
            if ("ready_to_complete".equals(state)) {
                break;
            }
        }
        assertEquals("ready_to_complete", state, "scenario " + scenario);
        return post("/instances/" + instance + "/complete", null);
    }

    @Test
    void oneLearnerFromTheFirstDayToTheLastHouse() throws Exception {
        String address = "li.ming@example.test";
        post("/auth/email-code", withPicture(Map.of("purpose", "register", "email", address)));
        var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, timeout(3000)).send(sent.capture());
        String code = sent.getValue().getText().replaceAll("(?s).*?(\\d{6}).*", "$1");
        post("/auth/register", Map.of("username", "liming", "password", "secret-1", "email", address, "code", code));
        signIn("liming");

        assertFalse(get("/users/me").path("toured").asBoolean());
        ok(HttpMethod.PUT, "/users/me/tour", Map.of("level", "A2"));
        assertTrue(get("/users/me").path("toured").asBoolean());
        assertEquals("A2", get("/users/me").path("startLevel").asText());
        assertFalse(get("/checkins").path("checked").asBoolean());
        assertEquals(1, post("/checkins", null).path("streak").asInt());

        everyHouseCanBePassed();
        wordsAndSentencesComeBack();
        theLevelTestKnowsWhoIsGood();
        aScenarioOfTheirOwn();

        JsonNode report = get("/analytics?days=30");
        assertEquals(chapters().stream().mapToInt(List::size).sum() + 1, report.path("totals").path("completedPractices").asInt(), report.path("totals")::toString);
        assertTrue(get("/analytics/today").isObject());
        administration();
    }

    private void everyHouseCanBePassed() throws Exception {
        List<List<JsonNode>> chapters = chapters();
        assertTrue(chapters.stream().mapToInt(List::size).sum() >= 20, "Too few houses");
        boolean first = true;
        for (int c = 0; c < chapters.size(); c++) {
            List<JsonNode> road = chapters.get(c);
            assertEquals(expected(road.size(), 0), states(road), "chapter " + c);
            if (road.size() > 2) {
                String locked = "/study-map/" + road.get(2).path("scenarioId").asLong();
                assertEquals("STEP_LOCKED", send(HttpMethod.POST, locked, Map.of("level", "A2")).at("/error/code").asText());
            }
            for (int i = 0; i < road.size(); i++) {
                long scenario = road.get(i).path("scenarioId").asLong();
                assertFalse(get("/scenarios/" + scenario + "/prep?level=A2").path("items").isEmpty(), "No preparation for " + scenario);
                long instance = post("/study-map/" + scenario, Map.of("level", "A2")).asLong();
                if (first) {
                    assertFalse(post("/instances/" + instance + "/hints", null).path("hint").asText().isBlank());
                    assertFalse(post("/instances/" + instance + "/hints/example", null).path("example").asText().isBlank());
                    post("/instances/" + instance + "/pause", null);
                    assertEquals(instance, post("/study-map/" + scenario, Map.of("level", "A2")).asLong());
                }
                assertEquals(first, talk(instance, scenario).path("first").asBoolean());
                assertTrue(get("/instances/" + instance).path("passed").asBoolean(), "scenario " + scenario);
                assertEquals(expected(road.size(), i + 1), states(chapters().get(c)), "chapter " + c);
                if (first) {
                    afterTheFirstConversation(instance);
                }
                first = false;
            }
        }
        assertTrue(get("/study-map/next").isNull());
    }

    private void afterTheFirstConversation(long instance) throws Exception {
        JsonNode events = get("/instances/" + instance + "/events").path("items");
        int spoken = -1;
        for (JsonNode event : events) {
            spoken = event.path("inputText").asText("").isBlank() ? spoken : event.path("sequenceNo").asInt();
        }
        assertFalse(post("/instances/" + instance + "/events/" + spoken + "/comment", null).path("correctedText").asText().isBlank());
        JsonNode feedback = get("/instances/" + instance + "/feedback");
        for (int i = 0; i < 50 && !"generated".equals(feedback.path("status").asText()); i++) {
            Thread.sleep(100);
            feedback = get("/instances/" + instance + "/feedback");
        }
        assertEquals("generated", feedback.path("status").asText(), feedback::toString);
        assertFalse(feedback.path("goalCompletionSummary").asText().isBlank());
    }

    private void wordsAndSentencesComeBack() throws Exception {
        post("/vocabulary", Map.of("word", "reservation", "meaning", "预订"));
        post("/corrections", Map.of("clientRequestId", UUID.randomUUID().toString(), "text", "I has a reservation."));
        JsonNode due = get("/reviews/today").path("items");
        assertTrue(due.size() >= 2);
        for (JsonNode card : due) {
            String url = "/reviews/" + card.path("cardId").asLong();
            String answer = "word".equals(card.path("type").asText()) ? "reservation" : "I have a reservation.";
            assertTrue(post(url + "/check", Map.of("answer", answer)).path("intervals").has("good"));
            post(url + "/rating", Map.of("answer", answer, "rating", "good", "reviewCount", card.path("reviewCount").asInt()));
        }
        assertEquals(0, get("/reviews/today").path("dueCount").asInt());
    }

    /** Every answer is right, so the paper has to get harder up to the top. */
    private void theLevelTestKnowsWhoIsGood() throws Exception {
        JsonNode paper = post("/level-tests", null);
        long test = paper.path("testId").asLong();
        JsonNode result = null;
        for (int stage = 1; result == null; stage++) {
            assertTrue(stage < 10);
            List<Integer> answers = new ArrayList<>();
            for (JsonNode part : paper.path("parts")) {
                for (JsonNode question : part.path("questions")) {
                    JsonNode options = question.path("options");
                    answers.add(db.queryForObject("SELECT MAX(answer_index) FROM level_questions WHERE prompt=? AND option_a=? AND option_b=?",
                            Integer.class, question.path("prompt").asText(), options.get(0).asText(), options.get(1).asText()));
                }
            }
            JsonNode step = post("/level-tests/" + test + "/stages/" + stage, Map.of("answers", answers, "listening", true));
            paper = step.path("paper");
            result = step.path("result").isObject() ? step.path("result") : null;
        }
        assertEquals("C1", result.path("level").asText(), result.path("correct") + "/" + result.path("total"));
        assertEquals("C1", get("/level-tests/latest").at("/latest/level").asText());
    }

    private void aScenarioOfTheirOwn() throws Exception {
        long scenario = post("/my/scenarios", Map.of("idea", "我想在图书馆办一张借书证")).path("scenarioId").asLong();
        assertEquals(1, get("/my/scenarios").path("items").size());
        talk(post("/instances", Map.of("scenarioId", scenario, "level", "A2")).path("instanceId").asLong(), scenario);
        List<Long> shared = new ArrayList<>();
        get("/scenarios").path("items").forEach(item -> shared.add(item.path("scenarioId").asLong()));
        assertTrue(shared.size() >= 20 && !shared.contains(0L) && !shared.contains(scenario), shared::toString);
    }

    private void administration() throws Exception {
        assertEquals("FORBIDDEN", send(HttpMethod.GET, "/admin/users", null).at("/error/code").asText());
        db.update("INSERT INTO users(username, password_hash, role) SELECT 'boss', password_hash, 'admin' FROM users WHERE username='liming'");
        signIn("boss");
        assertEquals(2, get("/admin/users").path("items").size());
        assertTrue(get("/admin/analytics?days=30").at("/totals/completedPractices").asInt() >= 20);
        for (String url : List.of("/admin/scenarios", "/admin/questions", "/admin/settings", "/admin/logs", "/admin/study-map", "/admin/scenarios/generate")) {
            assertFalse(get(url).isEmpty(), url);
        }
        JsonNode map = get("/admin/study-map");
        ok(HttpMethod.PUT, "/admin/study-map", asDraft(map));
        assertEquals("CONFLICT", send(HttpMethod.PUT, "/admin/study-map", asDraft(map)).at("/error/code").asText());

        long notice = post("/admin/notices", Map.of("title", "欢迎", "body", List.of(Map.of("kind", "p",
                "spans", List.of(Map.of("text", "祝大家玩得开心", "bold", false)))), "pinned", false,
                "startsAt", LocalDateTime.now().minusDays(1).withNano(0).toString())).asLong();
        assertEquals("欢迎", get("/notices").get(0).path("title").asText());
        post("/notices/" + notice + "/read", null);
        assertTrue(get("/notices").get(0).path("read").asBoolean());
        assertTrue(get("/admin/logs").path("items").size() >= 2);
    }

    private Map<String, Object> asDraft(JsonNode map) {
        List<Object> chapters = new ArrayList<>();
        for (JsonNode chapter : map.path("chapters")) {
            List<Object> islands = new ArrayList<>();
            for (JsonNode island : chapter.path("islands")) {
                List<Object> houses = new ArrayList<>();
                island.path("houses").forEach(house -> houses.add(Map.of("plot", house.path("plot").asInt(), "scenarioId", house.path("scenarioId").asLong())));
                islands.add(Map.of("title", island.path("title").asText(), "houses", houses));
            }
            chapters.add(Map.of("id", chapter.path("id").asLong(), "title", chapter.path("title").asText(), "islands", islands));
        }
        return Map.of("revision", map.path("revision").asInt(), "chapters", chapters);
    }
}
