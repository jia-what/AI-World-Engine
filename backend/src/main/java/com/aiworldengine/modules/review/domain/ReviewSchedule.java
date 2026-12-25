package com.aiworldengine.modules.review.domain;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;
import io.github.openspacedrepetition.State;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Memory state of one card. The FSRS algorithm decides the next date.
 * Cards are planned in whole days, so there are no minute-level steps: a forgotten card returns tomorrow.
 */
public record ReviewSchedule(Double stability, Double difficulty, LocalDate lastReview, LocalDate due) {
    private static final int MAX_INTERVAL_DAYS = 365;
    // No random spread: the interval shown on a button is the interval the learner gets.
    private static final Scheduler SCHEDULER = Scheduler.builder()
            .learningSteps(new Duration[0]).relearningSteps(new Duration[0])
            .maximumInterval(MAX_INTERVAL_DAYS).enableFuzzing(false).build();

    public static ReviewSchedule first(LocalDate today) {
        return new ReviewSchedule(null, null, null, today);
    }

    public ReviewSchedule review(Rating rating, LocalDate today) {
        Card card = Card.builder().cardId(0).state(lastReview == null ? State.LEARNING : State.REVIEW)
                .stability(stability).difficulty(difficulty).due(startOf(due))
                .lastReview(lastReview == null ? null : startOf(lastReview)).build();
        Card next = SCHEDULER.reviewCard(card, rating, startOf(today)).card();
        // Without relearning steps FSRS may wait longer, but a forgotten card should be seen again tomorrow.
        LocalDate nextDue = rating == Rating.AGAIN ? today.plusDays(1) : LocalDate.ofInstant(next.getDue(), ZoneOffset.UTC);
        return new ReviewSchedule(next.getStability(), next.getDifficulty(), today, nextDue);
    }

    // One fixed offset for every date, so differences are always whole days.
    private static Instant startOf(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
