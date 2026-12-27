package com.aiworldengine.modules.review;

import com.aiworldengine.modules.review.domain.AnswerText;
import com.aiworldengine.modules.review.domain.Growth;
import com.aiworldengine.modules.review.domain.ReviewSchedule;
import io.github.openspacedrepetition.Rating;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "i have a reservation  | I have a reservation.",
            "I’d like to check-in! | I'd like to check in",
            "Hello,world           | hello world",
            "Okay, I will take it  | Okay - I’ll take it.",
            "I cannot go           | I can't go",
            "it is fine, let us go | It's fine, let's go",
            "I had better go       | I'd better go",
            "They do not, he won't | They don't. He will not."
    })
    void formattingDifferencesAreAccepted(String answer, String expected) {
        assertTrue(AnswerText.same(answer, expected));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I has a reservation.  | I have a reservation.",
            "a reservation I have  | I have a reservation",
            "well                  | we'll",
            "its colour            | it's colour",
            "Johns book            | John's book",
            "John is book          | John's book",
            "''                    | reserve"
    })
    void wordingDifferencesAreNot(String answer, String expected) {
        assertFalse(AnswerText.same(answer, expected));
    }

    @Test
    void examplesHideTheWordAndItsEndings() {
        assertEquals("I ____ a room. ____ early!", AnswerText.hideWord("I reserved a room. Reserve early!", "reserve"));
        assertEquals("Please ____ now.", AnswerText.hideWord("Please check in now.", "check in"));
        assertEquals("A preserved room", AnswerText.hideWord("A preserved room", "reserve"));
        assertNull(AnswerText.hideWord(" ", "reserve"));
        assertNull(AnswerText.hideWord(null, "reserve"));
    }

    @Test
    void betterRecallNeverComesBackSoonerAndForgottenCardsReturnTomorrow() {
        ReviewSchedule card = ReviewSchedule.first(TODAY);
        LocalDate day = TODAY;
        for (int round = 0; round < 6; round++) {
            assertEquals(1, days(card, Rating.AGAIN, day), "round " + round);
            assertTrue(days(card, Rating.HARD, day) <= days(card, Rating.GOOD, day));
            assertTrue(days(card, Rating.GOOD, day) <= days(card, Rating.EASY, day));
            card = card.review(Rating.GOOD, day);
            day = card.due();
        }
    }

    @Test
    void repeatedSuccessSpreadsReviewsOut() {
        ReviewSchedule card = ReviewSchedule.first(TODAY);
        long previous = 0;
        for (int round = 0; round < 5; round++) {
            LocalDate day = card.due();
            card = card.review(Rating.GOOD, day);
            long interval = ChronoUnit.DAYS.between(day, card.due());
            assertTrue(interval > previous, interval + " should exceed " + previous);
            previous = interval;
        }
    }

    @Test
    void rememberedWordsGrowAndForgottenOnesShrink() {
        ReviewSchedule card = ReviewSchedule.first(TODAY);
        assertEquals(0, Growth.stage(card.stability()));
        for (Rating poor : new Rating[]{Rating.AGAIN, Rating.HARD}) {
            assertEquals(0, Growth.stage(card.review(poor, TODAY).stability()));
        }
        assertEquals(2, Growth.stage(card.review(Rating.EASY, TODAY).stability()));
        for (int stage = 1; stage <= 3; stage++) {
            card = card.review(Rating.GOOD, card.due());
            assertEquals(stage, Growth.stage(card.stability()), "stability " + card.stability());
        }
        assertTrue(Growth.stage(card.review(Rating.AGAIN, card.due()).stability()) < 3);

        ReviewSchedule forgotten = ReviewSchedule.first(TODAY);
        for (int i = 0; i < 10; i++) {
            forgotten = forgotten.review(Rating.AGAIN, forgotten.due());
            assertEquals(0, Growth.stage(forgotten.stability()));
        }
    }

    @ParameterizedTest
    @EnumSource(Rating.class)
    void overdueCardsAreScheduledFromTheDayTheyAreReviewed(Rating rating) {
        ReviewSchedule card = ReviewSchedule.first(TODAY).review(Rating.GOOD, TODAY);
        LocalDate late = card.due().plusDays(60);
        ReviewSchedule next = card.review(rating, late);
        assertEquals(late, next.lastReview());
        assertTrue(next.due().isAfter(late) && !next.due().isAfter(late.plusDays(365)));
    }

    private static long days(ReviewSchedule card, Rating rating, LocalDate day) {
        return ChronoUnit.DAYS.between(day, card.review(rating, day).due());
    }
}
