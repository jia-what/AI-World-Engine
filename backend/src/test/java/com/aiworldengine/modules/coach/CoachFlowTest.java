package com.aiworldengine.modules.coach;

import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Tasks;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackService;
import com.aiworldengine.modules.instance.infrastructure.CommittedEventMapper;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import com.aiworldengine.modules.instance.infrastructure.InstanceStateMapper;
import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.JwtTokenService;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** H2 truncates CAST(json AS CHAR), so the practice state and scenario version come from mocked mappers. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:coach-flow;MODE=MySQL;DB_CLOSE_DELAY=-1;"
                + "DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.ai.provider=llm"
})
@AutoConfigureMockMvc
class CoachFlowTest {
    private static final long OWNER = 7;
    private static final long STRANGER = 8;

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate db;
    @Autowired private JwtTokenService tokens;
    @Autowired private LearningFeedbackService feedbacks;
    @Autowired private CommittedEventMapper events;
    @MockBean private OpenAiCompatibleChatClient model;
    @MockBean private InstanceStateMapper states;
    @MockBean private ScenarioMapper scenarios;

    @BeforeEach
    void setUp() {
        db.execute("DROP ALL OBJECTS");
        db.execute("""
                CREATE TABLE users(id BIGINT PRIMARY KEY, status VARCHAR(16), token_version INT DEFAULT 0);
                INSERT INTO users(id, status) VALUES(7,'active'),(8,'active');
                CREATE TABLE learning_instances(id BIGINT PRIMARY KEY, user_id BIGINT, scenario_id BIGINT,
                    scenario_version_id BIGINT, level VARCHAR(2) DEFAULT 'A2', lifecycle_status VARCHAR(32), passed BOOLEAN, started_at DATETIME,
                    last_interacted_at DATETIME, completed_at DATETIME, abandoned_at DATETIME);
                INSERT INTO learning_instances(id, user_id, scenario_id, scenario_version_id, lifecycle_status)
                    VALUES(1, 7, 10, 11, 'active');
                CREATE TABLE committed_events(id BIGINT PRIMARY KEY AUTO_INCREMENT, instance_id BIGINT, turn_id BIGINT,
                    sequence_no INT, event_type VARCHAR(64), input_text TEXT, presentation_text TEXT,
                    accepted_effects_json VARCHAR(100), state_version_after INT, created_at DATETIME);
                INSERT INTO committed_events(instance_id, sequence_no, event_type, input_text, presentation_text,
                    accepted_effects_json, state_version_after) VALUES
                    (1, 0, 'OPENING', NULL, 'How may I help you?', '{}', 0),
                    (1, 1, 'TURN_COMMITTED', 'I has a reservation.', 'Your name, please?', '{}', 1),
                    (1, 2, 'TURN_COMMITTED', 'Li Ming.', 'Thank you.', '{}', 2);
                CREATE TABLE interaction_hints(id BIGINT PRIMARY KEY AUTO_INCREMENT, instance_id BIGINT NOT NULL,
                    state_version INT NOT NULL, task_label VARCHAR(64) NOT NULL, hint_text VARCHAR(300) NOT NULL,
                    example_text VARCHAR(300), example_shown BOOLEAN NOT NULL DEFAULT FALSE, source VARCHAR(8) NOT NULL, UNIQUE(instance_id, state_version));
                CREATE TABLE sentence_corrections(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    client_request_id CHAR(36) NOT NULL, original_text VARCHAR(500) NOT NULL,
                    corrected_text VARCHAR(1000) NOT NULL, explanation VARCHAR(1000) NOT NULL, error_type VARCHAR(16), source VARCHAR(8) NOT NULL,
                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(user_id, client_request_id));
                CREATE TABLE learning_feedbacks(instance_id BIGINT PRIMARY KEY, status VARCHAR(32), goal_completion_summary TEXT,
                    strengths_json JSON, improvements_json JSON, detail_json JSON, generation_token VARCHAR(36), generation_started_at TIMESTAMP);
                CREATE TABLE learning_scores(instance_id BIGINT, skill VARCHAR(8), stars TINYINT, reason VARCHAR(200),
                    PRIMARY KEY(instance_id, skill));
                CREATE TABLE review_cards(id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL,
                    item_type VARCHAR(16) NOT NULL, item_id BIGINT NOT NULL, due_date DATE NOT NULL,
                    UNIQUE(user_id, item_type, item_id));
                """);
        when(scenarios.findVersionBundle(11L)).thenReturn(Map.of(
                "communicationGoal", "Check in", "difficulty", "C1", "background", "Hotel", "learnerRole", "Guest", "aiRole", "Clerk",
                "rulesJson", "{\"taskLabels\":[{\"key\":\"named\",\"label\":\"告知姓名\"},{\"key\":\"identified\","
                        + "\"label\":\"出示证件\"}],\"taskExamples\":{\"identified\":\"Here is my passport.\"}}",
                "completionRulesJson", "{\"requiredFlags\":[\"named\",\"identified\"]}"));
        useState(2, "{\"identified\":false,\"named\":true}");
    }

    private void useState(int version, String progress) {
        var state = new InstanceStateEntity();
        state.setStateVersion(version);
        state.setTaskProgressJson(progress);
        when(states.findByInstanceId(1L)).thenReturn(state);
    }

    @Test
    void oneHintPerStateIsGeneratedForTheNextTaskAndCounted() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"hint\":\"把护照递给前台。\",\"example\":\"Here you are.\"}");
        for (int i = 0; i < 2; i++) {
            call(OWNER, HttpMethod.POST, "/hints").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.task").value("出示证件"))
                    .andExpect(jsonPath("$.data.starter").value("Here you"))
                    .andExpect(jsonPath("$.data.example").isEmpty())
                    .andExpect(jsonPath("$.data.hintCount").value(1));
        }
        var input = ArgumentCaptor.forClass(String.class);
        verify(model, times(1)).completeJson(anyString(), input.capture());
        assertTrue(input.getValue().contains("I has a reservation.") && input.getValue().contains("\"nextTask\":\"出示证件\"")
                && input.getValue().contains("\"level\":\"A2\""));

        useState(3, "{\"identified\":false,\"named\":true}");
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.data.hintCount").value(2));
        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.hintCount").value(2));
    }

    @Test
    void presetSentenceHelpsWhenTheModelFailsOrAnswersBadly() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenThrow(new BusinessException("AI_UNAVAILABLE", "down"));
        call(OWNER, HttpMethod.POST, "/hints").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.starter").value("Here is my"));
        call(OWNER, HttpMethod.POST, "/hints/example").andExpect(jsonPath("$.data.example").value("Here is my passport."));
        useState(3, "{\"identified\":true,\"named\":false}");
        org.mockito.Mockito.doReturn("{\"hint\":\"\"}").when(model).completeJson(anyString(), anyString());
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.data.task").value("告知姓名"))
                .andExpect(jsonPath("$.data.starter").isEmpty());
        call(OWNER, HttpMethod.POST, "/hints/example").andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM interaction_hints WHERE source='preset'", Integer.class));
    }

    @Test
    void readingModelAnswersIsCountedOncePerTaskAndNeverBeforeTheLearnerAsks() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"hint\":\"递上护照。\",\"example\":\"Here is my passport.\"}");
        useState(2, "{\"identified\":false,\"named\":true}");
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.data.help.usedTasks", hasSize(0)))
                .andExpect(jsonPath("$.data.help.limit").value(1)).andExpect(jsonPath("$.data.help.free").value(false));
        for (int version : new int[]{2, 2, 3}) {
            useState(version, "{\"identified\":false,\"named\":true}");
            call(OWNER, HttpMethod.POST, "/hints/example").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.example").value("Here is my passport."))
                    .andExpect(jsonPath("$.data.help.usedTasks", hasSize(1)));
        }
        // Asking for the tip again keeps showing an answer that was already read.
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.data.example").value("Here is my passport."));
        useState(4, "{\"identified\":true,\"named\":false}");
        call(OWNER, HttpMethod.POST, "/hints/example").andExpect(jsonPath("$.data.help.usedTasks", hasSize(2)));

        db.update("INSERT INTO learning_instances(id,user_id,scenario_id,lifecycle_status,passed) VALUES(2,8,10,'completed',TRUE),(3,7,10,'completed',FALSE)");
        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.help.free").value(false));
        db.update("INSERT INTO learning_instances(id,user_id,scenario_id,level,lifecycle_status,passed) VALUES(4,7,10,'A1','completed',TRUE)");
        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.help.free").value(false));
        db.update("INSERT INTO learning_instances(id,user_id,scenario_id,level,lifecycle_status,passed) VALUES(5,7,10,'B1','completed',TRUE)");
        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.help.free").value(true))
                .andExpect(jsonPath("$.data.help.usedTasks", hasSize(2)));
        call(STRANGER, HttpMethod.POST, "/hints/example").andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void aTipThatGivesTheAnswerAwayIsReplaced() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"hint\":\"说 here is my ID.\",\"example\":\"Here is my ID.\"}");
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.data.starter").value("Here is my"))
                .andExpect(jsonPath("$.data.hint").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ID"))));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM interaction_hints WHERE source='preset'", Integer.class));
    }

    @Test
    void hintsAreOnlyForTheOwnerOfAnUnfinishedPractice() throws Exception {
        call(STRANGER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        useState(4, "{\"identified\":true,\"named\":true}");
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.error.code").value("HINT_NOT_NEEDED"));
        db.update("UPDATE learning_instances SET lifecycle_status='paused'");
        call(OWNER, HttpMethod.POST, "/hints").andExpect(jsonPath("$.error.code").value("INSTANCE_NOT_ACTIVE"));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM interaction_hints", Integer.class));
    }

    @Test
    void commentsAreStoredOnceUseTheContextAndEnterReviewOnlyWhenSomethingChanged() throws Exception {
        when(model.completeJson(anyString(), anyString())).thenReturn(
                "{\"correctedText\":\"I have a reservation.\",\"explanation\":\"用 have。\"}",
                "{\"correctedText\":\"Li Ming.\",\"explanation\":\"表达正确。\"}");
        for (int i = 0; i < 2; i++) {
            call(OWNER, HttpMethod.POST, "/events/1/comment").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.changed").value(true)).andExpect(jsonPath("$.data.inReview").value(true));
        }
        call(OWNER, HttpMethod.POST, "/events/2/comment")
                .andExpect(jsonPath("$.data.changed").value(false)).andExpect(jsonPath("$.data.inReview").value(false));
        var input = ArgumentCaptor.forClass(String.class);
        verify(model, times(2)).completeJson(anyString(), input.capture());
        assertTrue(input.getAllValues().get(0).contains("How may I help you?"));
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM review_cards", Integer.class));

        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.comments", hasSize(2)))
                .andExpect(jsonPath("$.data.comments[0].sequenceNo").value(1));
        call(OWNER, HttpMethod.POST, "/events/0/comment").andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
        call(STRANGER, HttpMethod.POST, "/events/1/comment").andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        call(STRANGER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void aFinishedConversationIsScoredAndItsMistakesEnterTheReviewOnce() throws Exception {
        db.update("INSERT INTO committed_events(instance_id, sequence_no, event_type, input_text, presentation_text, accepted_effects_json,"
                + " state_version_after) VALUES(1, 3, 'TURN_COMMITTED', 'I want room.', 'Sure.', '{}', 3)");
        when(model.completeJson(anyString(), anyString())).thenReturn(
                "{\"correctedText\":\"I have a reservation.\",\"explanation\":\"用 have。\",\"errorType\":\"agreement\"}", """
                {"summary":"顺利入住。","strengths":["报了姓名"],
                 "scores":{"grammar":{"stars":3,"reason":"has 用错了。"},"words":{"stars":5,"reason":"够用。"},"tone":{"stars":5,"reason":"还行。"}},
                 "mistakes":[{"line":1,"corrected":"I've got a booking.","type":"word","explanation":"另一种说法"},
                  {"line":3,"corrected":"I'd like a room, please.","type":"tone","explanation":"更客气"},
                  {"line":2,"corrected":"li ming","type":"spelling","explanation":"没有改动"},{"line":9,"corrected":"Hi.","type":"word","explanation":"没有这句"}]}""");
        call(OWNER, HttpMethod.POST, "/events/1/comment").andExpect(jsonPath("$.data.errorType").value("agreement"));
        var practice = new LearningFeedbackService.Practice(OWNER, 1, "酒店入住", "Check in", "A2", events.allDialogue(1L), new Tasks(4, 4, 1));
        feedbacks.generateAfterComplete(practice);
        feedbacks.generateAfterComplete(practice);

        verify(model, times(2)).completeJson(anyString(), anyString());
        // The answer given during the conversation stays, and full marks do not stand beside a mistake.
        assertEquals("I have a reservation.|I'd like a room, please.", db.queryForObject(
                "SELECT GROUP_CONCAT(corrected_text ORDER BY id SEPARATOR '|') FROM sentence_corrections", String.class));
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM review_cards WHERE user_id=7", Integer.class));
        assertEquals(java.util.List.of(3, 5, 4, 4), feedbacks.scores(1).stream().map(LearningFeedbackService.SkillScore::stars).toList());
        String shown = new String(db.queryForObject("SELECT improvements_json FROM learning_feedbacks", byte[].class), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(shown.contains("I have a reservation.") && shown.contains("tone") && !shown.contains("booking"), shown);
        call(OWNER, HttpMethod.GET, "/coaching").andExpect(jsonPath("$.data.comments", hasSize(2)));
    }

    @Test
    void withoutAUsableAnswerFixedRulesJudgeCarefully() {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"summary\":\"好\",\"scores\":{\"grammar\":{\"stars\":9}}}");
        feedbacks.generateAfterComplete(new LearningFeedbackService.Practice(OWNER, 1, "酒店入住", "Check in", "A2", events.allDialogue(1L),
                new Tasks(4, 4, 4)));
        // One of two lines is wrong; nothing was found in the others, which is no proof that they are perfect.
        assertEquals(java.util.List.of(2, 4, 4, 2), feedbacks.scores(1).stream().map(LearningFeedbackService.SkillScore::stars).toList());
        assertEquals("agreement/mock", db.queryForObject("SELECT CONCAT(error_type, '/', source) FROM sentence_corrections", String.class));
    }

    private ResultActions call(long user, HttpMethod method, String path) throws Exception {
        return mvc.perform(request(method, "/api/v1/instances/1" + path)
                .header("Authorization", "Bearer " + tokens.createToken(user, "user" + user, "learner", 0)));
    }
}
