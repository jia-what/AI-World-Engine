package com.aiworldengine.modules.runtime.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogueLevelTest {
    private static String words(int count) {
        return "word ".repeat(count).strip() + ".";
    }

    @Test
    void aReplyIsMeasuredByItsLongestSentenceAndItsWholeLength() {
        assertEquals(0, DialogueLevel.A1.excess("Hi. " + words(10)));
        assertEquals(3, DialogueLevel.A1.excess("Hi! \"Really?\" " + words(13) + "\nBye."));
        assertEquals(5, DialogueLevel.A1.excess((words(10) + " ").repeat(3)));
        // Dashes and other marks on their own are no words.
        assertEquals(0, DialogueLevel.A1.excess("One two three — four five six - seven eight nine ten."));
    }

    @Test
    void aFewWordsTooManyAreToleratedAndHigherLevelsAllowMore() {
        assertFalse(DialogueLevel.A1.tooHard(words(12)));
        assertTrue(DialogueLevel.A1.tooHard(words(13)));
        assertFalse(DialogueLevel.A2.tooHard(words(13)));
        assertFalse(DialogueLevel.C1.tooHard(words(40)));
    }

    @Test
    void everyLevelButTheHighestMayReachOneLevelUp() {
        assertTrue(DialogueLevel.A1.rules().contains("CEFR level A1") && DialogueLevel.A1.rules().contains("one word of level A2"));
        assertTrue(DialogueLevel.B2.rules().contains("one word of level C1"));
        assertFalse(DialogueLevel.C1.rules().contains("Now and then"));
        assertEquals(DialogueLevel.C1, DialogueLevel.of("C2"));
        assertThrows(IllegalArgumentException.class, () -> DialogueLevel.of("D1"));
    }

    @ParameterizedTest
    @CsvSource({"A1, 0, 1, 2, 3", "A2, 0, 1, 1, 2", "B1, 0, 1, 1, 2", "B2, 0, 0, 0, 1", "C1, 0, 0, 0, 0"})
    void easierLevelsAllowMoreModelAnswersButNeverForEveryTask(DialogueLevel level, int one, int two, int three, int four) {
        int[] limits = {one, two, three, four};
        for (int tasks = 1; tasks <= 4; tasks++) {
            var progress = new ObjectMapper().createObjectNode();
            for (int i = 0; i < tasks; i++) {
                progress.put("task" + i, false);
            }
            assertEquals(limits[tasks - 1], PassRule.exampleLimit(progress, level));
        }
    }
}
