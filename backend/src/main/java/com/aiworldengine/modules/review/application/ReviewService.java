package com.aiworldengine.modules.review.application;

import com.aiworldengine.modules.review.domain.AnswerText;
import com.aiworldengine.modules.review.domain.Growth;
import com.aiworldengine.modules.review.domain.ReviewSchedule;
import com.aiworldengine.modules.review.infrastructure.ReviewMapper;
import com.aiworldengine.modules.review.infrastructure.ReviewMapper.StoredCard;
import com.aiworldengine.shared.error.BusinessException;
import io.github.openspacedrepetition.Rating;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One review queue for every kind of item. Other modules only add or remove cards. */
@Service
public class ReviewService {
    public static final String CORRECTION = "correction";
    public static final String WORD = "word";
    private static final int BATCH_SIZE = 20;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final ReviewMapper mapper;
    private final AnswerJudge judge;

    public ReviewService(ReviewMapper mapper, AnswerJudge judge) {
        this.mapper = mapper;
        this.judge = judge;
    }

    /** What the learner sees before answering. It never contains the answer. */
    public record Item(long cardId, String type, long itemId, int reviewCount, int stage, String originalText,
                       String errorType, String meaning, String example) {
    }

    public record Today(int dueCount, int reviewedCount, List<Item> items) {
    }

    /**
     * @param matched  the same as the stored answer, apart from spelling it out
     * @param accepted right, whether in these words or in others
     * @param note     what the model says about an answer in other words, or null when it was not asked or did not answer
     */
    public record Checked(boolean matched, boolean accepted, String note, String answer, String explanation,
                          Map<String, Long> intervals) {
    }

    /**
     * @param dueCount what is left of the same kind
     * @param stage how far the plant of a word has grown by this review, see {@link Growth}
     */
    public record Rated(LocalDate nextDate, int dueCount, int stage) {
    }

    public void add(long user, String type, long item) {
        mapper.add(user, type, item, today());
    }

    public boolean remove(long user, String type, long item) {
        return mapper.remove(user, type, item) == 1;
    }

    /** How much of each kind is due. Words and sentences are reviewed on pages of their own. */
    public ReviewMapper.Summary summary(long user) {
        return mapper.summary(user, today());
    }

    /** @param type only this kind of item, or null for all of them */
    public Today today(long user, String type) {
        if (type != null && !type.equals(CORRECTION) && !type.equals(WORD)) {
            throw new BusinessException("VALIDATION_ERROR", "复习类型无效");
        }
        LocalDate today = today();
        return new Today(mapper.countDue(user, type, today), mapper.countReviewed(user, type, today),
                mapper.due(user, type, today, BATCH_SIZE).stream().map(ReviewService::toItem).toList());
    }

    /** Reveals the answer without recording anything. The learner rates the result afterwards. */
    public Checked check(long user, long cardId, String answer) {
        LocalDate today = today();
        StoredCard card = requireDue(user, cardId, today);
        Map<String, Long> intervals = new LinkedHashMap<>();
        for (Rating rating : Rating.values()) {
            LocalDate next = schedule(card).review(rating, today).due();
            intervals.put(rating.name().toLowerCase(Locale.ROOT), ChronoUnit.DAYS.between(today, next));
        }
        boolean matched = matches(card, answer);
        AnswerJudge.Verdict verdict = matched || isWord(card) ? null : judge.judge(user, card, answer);
        return new Checked(matched, matched || verdict != null && verdict.accepted(),
                verdict == null ? null : verdict.note(), expected(card),
                isWord(card) ? card.example() : card.explanation(), intervals);
    }

    @Transactional
    public Rated rate(long user, long cardId, int reviewCount, String ratingName, String answer) {
        LocalDate today = today();
        StoredCard card = requireDue(user, cardId, today);
        Rating rating = Rating.valueOf(ratingName.toUpperCase(Locale.ROOT));
        ReviewSchedule next = schedule(card).review(rating, today);
        if (mapper.reschedule(user, cardId, reviewCount, rating == Rating.AGAIN ? 1 : 0, next) != 1) {
            throw alreadyReviewed();
        }
        AnswerJudge.Verdict verdict = judge.known(user, card, answer);
        mapper.log(user, cardId, card.itemType(), ratingName, matches(card, answer) || verdict != null && verdict.accepted(),
                answer, today);
        return new Rated(next.due(), mapper.countDue(user, card.itemType(), today), Growth.stage(next.stability()));
    }

    private StoredCard requireDue(long user, long cardId, LocalDate today) {
        StoredCard card = mapper.find(user, cardId);
        if (card == null) {
            throw new BusinessException("NOT_FOUND", "复习内容不存在或已移出");
        }
        if (card.dueDate().isAfter(today)) {
            throw alreadyReviewed();
        }
        return card;
    }

    private static Item toItem(StoredCard card) {
        return new Item(card.id(), card.itemType(), card.itemId(), card.reviewCount(),
                Growth.stage(card.stability()), card.originalText(), card.errorType(), card.meaning(),
                isWord(card) ? AnswerText.hideWord(card.example(), card.word()) : null);
    }

    private static ReviewSchedule schedule(StoredCard card) {
        return new ReviewSchedule(card.stability(), card.difficulty(), card.lastReviewDate(), card.dueDate());
    }

    private static boolean matches(StoredCard card, String answer) {
        return AnswerText.same(answer, expected(card));
    }

    private static String expected(StoredCard card) {
        return isWord(card) ? card.word() : card.correctedText();
    }

    private static boolean isWord(StoredCard card) {
        return WORD.equals(card.itemType());
    }

    /** The day by which every due date is judged. */
    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    private static BusinessException alreadyReviewed() {
        return new BusinessException("REVIEW_ALREADY_DONE", "这一项已经复习过了");
    }
}
