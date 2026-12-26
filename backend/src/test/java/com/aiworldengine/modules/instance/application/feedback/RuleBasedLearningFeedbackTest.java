package com.aiworldengine.modules.instance.application.feedback;

import com.aiworldengine.modules.correction.domain.ErrorType;
import com.aiworldengine.modules.correction.domain.Skill;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Line;
import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackDraft.Tasks;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleBasedLearningFeedbackTest {
    @Test
    void mistakesAreSortedByKindAndCostStars() {
        var draft = RuleBasedLearningFeedback.fromTranscript("酒店入住", List.of(new Line(1, "Hello, I has a reservation."),
                new Line(2, "It's Kang, and here is my ID card."), new Line(3, "I want a room on the second floor."), new Line(4, "Ths u very much!")));
        assertEquals(List.of(ErrorType.AGREEMENT, ErrorType.TONE, ErrorType.WORD),
                draft.mistakes().stream().map(LearningFeedbackDraft.Mistake::type).toList());
        assertEquals(List.of(1, 3, 4), draft.mistakes().stream().map(item -> item.line().number()).toList());
        assertEquals("Could I have a room on the second floor, please?", draft.mistakes().get(1).corrected());
        for (Skill skill : List.of(Skill.GRAMMAR, Skill.WORDS, Skill.TONE)) {
            assertEquals(3, draft.scores().get(skill).stars());
        }
        assertTrue(draft.goalCompletionSummary().contains("酒店入住"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I want a window seat.            | Could I have a window seat, please?",
            "I want to order an egg pasta.    | Could I order an egg pasta, please?",
            "Oh, sorry, I need to pay by card | Could I pay by card, please?",
            "Give me that!                    | Could I have that, please?"
    })
    void bluntRequestsBecomeQuestions(String line, String polite) {
        assertEquals(polite, RuleBasedLearningFeedback.politer(line));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Can I change a room?", "I want some tea, please.", "I want to be an engineer.", "I need help.", "Hello, I want to check in."})
    void whatIsNoBluntRequestStaysAsItIs(String line) {
        assertNull(RuleBasedLearningFeedback.politer(line));
    }

    @ParameterizedTest
    @CsvSource({"4,4,0,5", "4,4,1,4", "4,4,2,3", "4,4,4,2", "4,3,0,3", "1,1,1,2", "0,0,0,5"})
    void aTaskSolvedWithTheModelAnswerCountsHalf(int total, int done, int withExample, int stars) {
        assertEquals(stars, RuleBasedLearningFeedback.taskScore(new Tasks(total, done, withExample)).stars());
    }
}
