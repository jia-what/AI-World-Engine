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
    String user;
    String admin;

    @BeforeEach
    void setup() {
        user = "Bearer " + tokens.createToken(1L, "learner", "learner");
        admin = "Bearer " + tokens.createToken(2L, "admin", "admin");
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY,role VARCHAR,status VARCHAR);
                INSERT INTO users VALUES(1,'learner','active'),(2,'admin','active');
                CREATE TABLE daily_checkins(user_id BIGINT,check_date DATE, PRIMARY KEY(user_id,check_date));
                CREATE TABLE study_paths(id VARCHAR PRIMARY KEY,title VARCHAR,difficulty VARCHAR,published BOOLEAN,revision INT DEFAULT 1);
                CREATE TABLE study_steps(path_id VARCHAR, step_no INT,scenario_id BIGINT, PRIMARY KEY(path_id,step_no));
                CREATE TABLE scenarios(id BIGINT,title VARCHAR,publish_status VARCHAR,current_version_id BIGINT,place VARCHAR);
                CREATE TABLE scenario_prep_items(scenario_id BIGINT);
                INSERT INTO scenario_prep_items VALUES(10);
                CREATE TABLE scenario_versions(id BIGINT, communication_goal VARCHAR, rules_json VARCHAR);
                CREATE TABLE instance_states(instance_id BIGINT PRIMARY KEY, task_progress_json VARCHAR);
                CREATE TABLE learning_instances(id BIGINT,user_id BIGINT,scenario_id BIGINT,scenario_version_id BIGINT,lifecycle_status VARCHAR);
                INSERT INTO study_paths VALUES('a','旅行','A2',true,1);
                INSERT INTO study_steps VALUES('a',1,10),('a',2,20);
                INSERT INTO scenarios VALUES(10,'Hotel','published',11,'hotel'),(20,'Cafe','published',22,'coffee');
                INSERT INTO scenario_versions VALUES(11,'Check in',
                  '{"mustStayInRole":true,"taskLabels":[{"key":"name","label":"报姓名"},{"key":"key","label":"拿房卡"}]}'),(22,'Order','{}');
                INSERT INTO learning_instances VALUES(17,2,10,11,'completed');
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
        String tasks = "$.data[0].steps[0].tasks";
        paths().andExpect(jsonPath("$.data[0].steps[0].place").value("hotel"))
                .andExpect(jsonPath(tasks + "[*].label", contains("报姓名", "拿房卡")))
                .andExpect(jsonPath(tasks + "[*].done", contains(false, false)))
                .andExpect(jsonPath("$.data[0].steps[1].tasks").isEmpty())
                .andExpect(content().string(not(containsString("mustStayInRole"))));
        db.update("INSERT INTO learning_instances VALUES(18,1,10,11,'paused')");
        db.update("INSERT INTO instance_states VALUES(18,'{\"name\":true,\"key\":false}')");
        paths().andExpect(jsonPath("$.data[0].steps[0].status").value("started"))
                .andExpect(jsonPath(tasks + "[*].done", contains(true, false)));
        db.update("UPDATE learning_instances SET lifecycle_status='completed' WHERE id=18");
        paths().andExpect(jsonPath(tasks + "[*].done", contains(true, true)));
    }

    private ResultActions paths() throws Exception {
        return mvc.perform(get("/api/v1/study-paths").header("Authorization", user));
    }

    @Test
    void routeChecksOwnerAndUnlocksOnlyAfterCompletion() throws Exception {
        mvc.perform(get("/api/v1/admin/study-paths").header("Authorization", user)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/study-paths").header("Authorization", user))
                .andExpect(jsonPath("$.data[0].steps[0].hasPrep").value(true))
                .andExpect(jsonPath("$.data[0].steps[1].hasPrep").value(false))
                .andExpect(jsonPath("$.data[0].steps[1].status").value("locked"));
        mvc.perform(post("/api/v1/study-paths/a/steps/20").header("Authorization", user))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        db.update("INSERT INTO learning_instances VALUES(18,1,10,11,'completed')");
        mvc.perform(get("/api/v1/study-paths").header("Authorization", user))
                .andExpect(jsonPath("$.data[0].steps[0].instanceId").value(18))
                .andExpect(jsonPath("$.data[0].steps[1].status").value("ready"));
        db.update("UPDATE scenarios SET publish_status='archived' WHERE id=20");
        mvc.perform(get("/api/v1/study-paths").header("Authorization", user)).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/v1/admin/study-paths").header("Authorization", admin)).andExpect(jsonPath("$.data[0].id").value("a"));
    }
}
