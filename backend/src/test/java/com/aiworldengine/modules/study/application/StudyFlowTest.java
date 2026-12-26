package com.aiworldengine.modules.study.application;

import com.aiworldengine.shared.security.JwtTokenService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:studyflow;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "app.ai.provider=mock"
})
@AutoConfigureMockMvc
class StudyFlowTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired JwtTokenService tokens;
    private static final String SPRING = "$.data[0].islands[0].steps";
    private static final String WINTER = "$.data[0].islands[3].steps";
    String user;
    String admin;

    @BeforeEach
    void setup() {
        user = "Bearer " + tokens.createToken(1L, "learner", "learner", 0);
        admin = "Bearer " + tokens.createToken(2L, "admin", "admin", 0);
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY,role VARCHAR,status VARCHAR, token_version INT DEFAULT 0);
                INSERT INTO users(id, role, status) VALUES(1,'learner','active'),(2,'admin','active');
                CREATE TABLE daily_checkins(user_id BIGINT,check_date DATE, PRIMARY KEY(user_id,check_date));
                CREATE TABLE admin_logs(id BIGINT PRIMARY KEY AUTO_INCREMENT, admin_id BIGINT, action VARCHAR(32), target VARCHAR(200),
                    detail VARCHAR(500), created_at DATETIME DEFAULT CURRENT_TIMESTAMP);
                CREATE TABLE study_chapters(id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(20), position INT, revision INT DEFAULT 1);
                CREATE TABLE study_islands(id BIGINT PRIMARY KEY AUTO_INCREMENT, chapter_id BIGINT, season VARCHAR(6), title VARCHAR(20));
                CREATE TABLE study_places(scenario_id BIGINT PRIMARY KEY, island_id BIGINT, plot INT, UNIQUE(island_id, plot));
                CREATE TABLE scenarios(id BIGINT,title VARCHAR,publish_status VARCHAR,current_version_id BIGINT,place VARCHAR, room VARCHAR(16), owner_id BIGINT, idea VARCHAR(200));
                CREATE TABLE scenario_prep_items(scenario_id BIGINT);
                INSERT INTO scenario_prep_items VALUES(10);
                CREATE TABLE scenario_versions(id BIGINT, communication_goal VARCHAR, rules_json VARCHAR);
                CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, task_progress_json VARCHAR);
                CREATE TABLE learning_instances(id BIGINT,user_id BIGINT,scenario_id BIGINT,scenario_version_id BIGINT,lifecycle_status VARCHAR,passed BOOLEAN,level VARCHAR DEFAULT 'A2');
                INSERT INTO study_chapters(title, position) VALUES('启程',1);
                INSERT INTO study_islands(chapter_id, season, title) VALUES(1,'spring','湖畔绿野'),(1,'summer','椰风海湾'),
                    (1,'autumn','红叶山谷'),(1,'winter','雪原小镇');
                INSERT INTO study_places VALUES(10,1,2),(20,1,5);
                INSERT INTO scenarios(id, title, publish_status, current_version_id, place) VALUES(10,'Hotel','published',11,'hotel'),(20,'Cafe','published',22,'coffee'),
                    (30,'Debate','published',33,'library'),(40,'Draft','draft',44,'house');
                INSERT INTO scenario_versions VALUES(11,'Check in',
                  '{"mustStayInRole":true,"taskLabels":[{"key":"name","label":"报姓名"},{"key":"key","label":"拿房卡"}]}'),(22,'Order','{}'),(33,'Argue','{}'),(44,'Plan','{}');
                INSERT INTO learning_instances VALUES(17,2,10,11,'completed',TRUE,'A2');
                ALTER TABLE scenarios ADD COLUMN focus VARCHAR(8);
                """);
    }

    @Test
    void streakCrossesMonthsButNotGaps() {
        LocalDate d = LocalDate.of(2027, 1, 1);
        var previous = List.of(d.minusDays(1), d.minusDays(2), d.minusDays(4));
        assertEquals(2, StudyService.calendar(d, previous).streak());
        assertEquals(0, StudyService.calendar(d.plusDays(1), previous).streak());
        var view = StudyService.calendar(d, List.of(d,d.minusDays(1),d.minusDays(2)));
        assertEquals(3, view.streak());
        assertEquals(List.of(d), view.monthDays());
    }

    @Test
    void duplicateCheckinsCountOnceAndBelongToCaller() throws Exception {
        mvc.perform(post("/api/v1/checkins")).andExpect(status().is4xxClientError());
        for (int i=0; i<2; i++) {
            mvc.perform(post("/api/v1/checkins").header("Authorization", user))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.checked").value(true))
                    .andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.streak").value(1));
        }
        mvc.perform(get("/api/v1/checkins").header("Authorization", admin))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void stepsCarryTheBuildingAndOnlyTheNamesAndProgressOfTheTasks() throws Exception {
        String tasks = SPRING + "[0].tasks";
        map().andExpect(jsonPath(SPRING + "[0].place").value("hotel"))
                .andExpect(jsonPath(tasks + "[*].label", contains("报姓名", "拿房卡")))
                .andExpect(jsonPath(tasks + "[*].done", contains(false, false)))
                .andExpect(jsonPath(SPRING + "[1].tasks").isEmpty())
                .andExpect(content().string(not(containsString("mustStayInRole"))));
        db.update("INSERT INTO learning_instances VALUES(18,1,10,11,'paused',NULL,'B1')");
        db.update("INSERT INTO instance_states VALUES(18,'{\"name\":true,\"key\":false}')");
        map().andExpect(jsonPath(SPRING + "[0].status").value("started"))
                .andExpect(jsonPath(tasks + "[*].done", contains(true, false)));
        db.update("UPDATE learning_instances SET lifecycle_status='completed', passed=TRUE WHERE id=18");
        map().andExpect(jsonPath(tasks + "[*].done", contains(true, true)));
    }

    private ResultActions map() throws Exception {
        return mvc.perform(get("/api/v1/study-map").header("Authorization", user));
    }

    private ResultActions wholeMap() throws Exception {
        return mvc.perform(get("/api/v1/admin/study-map").header("Authorization", admin));
    }

    private ResultActions save(int revision, String... chapters) throws Exception {
        return mvc.perform(put("/api/v1/admin/study-map").header("Authorization", admin).contentType("application/json")
                .content("{\"revision\":" + revision + ",\"chapters\":[" + String.join(",", chapters) + "]}"));
    }

    /** The island names carry the name of the chapter, so that no two are the same. */
    private static String chapter(Integer id, String title, String... houses) {
        var islands = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            islands.append(i == 0 ? "" : ",").append("{\"title\":\"").append(title).append(i).append("\",\"houses\":[")
                    .append(i < houses.length ? houses[i] : "").append("]}");
        }
        return "{\"id\":" + id + ",\"title\":\"" + title + "\",\"islands\":[" + islands + "]}";
    }

    private static String house(int plot, int scenario) {
        return "{\"plot\":" + plot + ",\"scenarioId\":" + scenario + "}";
    }

    @Test
    void theHousesOfAChapterFollowEachOtherAlongTheRoad() throws Exception {
        map().andExpect(jsonPath("$.data[0].title").value("启程"))
                .andExpect(jsonPath("$.data[0].islands[*].season", contains("spring", "summer", "autumn", "winter")))
                .andExpect(jsonPath(SPRING + "[*].plot", contains(2, 5)))
                .andExpect(jsonPath(SPRING + "[*].number", contains(1, 2)))
                .andExpect(jsonPath(SPRING + "[*].status", contains("ready", "ready")));
        save(1, chapter(1, "启程", house(6, 10) + "," + house(3, 20), "", "", house(4, 30))).andExpect(status().isOk());
        map().andExpect(jsonPath(SPRING + "[*].scenarioId", contains(20, 10)))
                .andExpect(jsonPath(SPRING + "[*].status", contains("ready", "ready")))
                .andExpect(jsonPath(WINTER + "[*].status", contains("locked")));
        // The first house alone does not open the third one.
        db.update("INSERT INTO learning_instances VALUES(18,1,20,22,'completed',TRUE,'A2')");
        map().andExpect(jsonPath(WINTER + "[*].status", contains("locked")));
        db.update("INSERT INTO learning_instances VALUES(19,1,10,11,'completed',TRUE,'A2')");
        map().andExpect(jsonPath(WINTER + "[*].status", contains("ready")))
                .andExpect(jsonPath(WINTER + "[0].number").value(1));
    }

    @Test
    void aChapterWithoutSpringBeginsOnItsNextIslandAndEveryChapterBeginsOpen() throws Exception {
        save(1, chapter(1, "启程", "", house(1, 10), house(2, 20)), chapter(null, "归航", house(5, 30)))
                .andExpect(status().isOk());
        map().andExpect(jsonPath("$.data[0].islands[*].steps[*].status", contains("ready", "locked")))
                .andExpect(jsonPath("$.data[1].islands[*].steps[*].status", contains("ready")));
        // Begun while the house stood elsewhere
        db.update("INSERT INTO learning_instances VALUES(18,1,20,22,'paused',NULL,'B1')");
        map().andExpect(jsonPath("$.data[0].islands[2].steps[0].status").value("started"));
    }

    @Test
    void brokenArrangementsAndOldMapsAreRefused() throws Exception {
        for (String bad : List.of(chapter(1, "启程", house(0, 10)), chapter(1, "启程", house(7, 10)),
                chapter(1, "启程", house(1, 10) + "," + house(1, 20)), chapter(1, "启程", house(1, 10), house(1, 10)),
                chapter(1, "启程", house(1, 40)), chapter(1, "启程", house(1, 99)), chapter(1, " "),
                chapter(1, "一个超过十二个字的很长的名字"), chapter(1, "启程") + "," + chapter(null, "启程"),
                chapter(1, "启程") + "," + chapter(1, "归航"), "")) {
            save(1, bad).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        save(0, chapter(1, "启程")).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        save(1, chapter(5, "启程")).andExpect(jsonPath("$.error.code").value("CONFLICT"));
        wholeMap().andExpect(jsonPath("$.data.revision").value(1))
                .andExpect(jsonPath("$.data.chapters[0].islands[0].houses[*].scenarioId", contains(10, 20)));
        mvc.perform(put("/api/v1/admin/study-map").header("Authorization", user).contentType("application/json")
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void anotherChapterIsNamedFilledAndGivenUpAgain() throws Exception {
        db.update("INSERT INTO learning_instances VALUES(18,1,10,11,'completed',TRUE,'A2')");
        wholeMap().andExpect(jsonPath("$.data.waiting[*].scenarioId", contains(30)));
        save(1, chapter(1, "启程", house(1, 10)), chapter(null, "归航")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.revision").value(2))
                .andExpect(jsonPath("$.data.chapters[*].id", contains(1, 2)))
                .andExpect(jsonPath("$.data.waiting[*].scenarioId", contains(30, 20)));
        // Nothing to do there yet, so learners cannot travel to it.
        map().andExpect(jsonPath("$.data", hasSize(1)));

        // A house keeps its progress in another chapter.
        save(2, chapter(1, "启程", house(1, 20)), chapter(2, "晚归", "", house(2, 10))).andExpect(status().isOk());
        map().andExpect(jsonPath("$.data[*].title", contains("启程", "晚归")))
                .andExpect(jsonPath("$.data[1].islands[1].title").value("晚归1"))
                .andExpect(jsonPath("$.data[1].islands[1].steps[0].status").value("done"));

        save(3, chapter(1, "启程", house(1, 20))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.waiting[*].scenarioId", contains(30, 10)));
        assertEquals(4, db.queryForObject("SELECT COUNT(*) FROM study_islands", Integer.class));
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM learning_instances", Integer.class));
    }

    @Test
    void aScenarioTakenDownHidesOnlyItsOwnHouse() throws Exception {
        db.update("UPDATE scenarios SET publish_status='archived' WHERE id=10");
        map().andExpect(jsonPath(SPRING + "[*].scenarioId", contains(20)))
                .andExpect(jsonPath(SPRING + "[0].status").value("ready"));
        wholeMap().andExpect(jsonPath("$.data.chapters[0].islands[0].houses[*].open", contains(false, true)));
        // It may keep its plot, but once it is taken off it cannot come back.
        save(1, chapter(1, "启程", house(4, 10))).andExpect(status().isOk());
        save(2, chapter(1, "启程")).andExpect(status().isOk());
        save(3, chapter(1, "启程", house(4, 10))).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void theNextHouseOpensOnlyAfterTheOneBeforeWasPassed() throws Exception {
        mvc.perform(get("/api/v1/admin/study-map").header("Authorization", user)).andExpect(status().isForbidden());
        map().andExpect(jsonPath(SPRING + "[*].hasPrep", contains(true, false)));
        save(1, chapter(1, "启程", house(2, 10), house(5, 20))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/study-map/20").header("Authorization", user))
                .andExpect(jsonPath("$.error.code").value("STEP_LOCKED"));
        mvc.perform(post("/api/v1/study-map/30").header("Authorization", user))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        // Finished with too much help: the level can be tried again and the next one stays locked.
        db.update("INSERT INTO learning_instances VALUES(16,1,10,11,'completed',FALSE,'A2')");
        map().andExpect(jsonPath("$.data[0].islands[*].steps[*].status", contains("ready", "locked")));
        db.update("INSERT INTO learning_instances VALUES(18,1,10,11,'completed',TRUE,'A2'),(19,1,10,11,'completed',FALSE,'B2')");
        map().andExpect(jsonPath(SPRING + "[0].instanceId").value(18))
                .andExpect(jsonPath(SPRING + "[0].passedLevels", contains("A2")))
                .andExpect(jsonPath("$.data[0].islands[1].steps[0].status").value("ready"));
    }
}
