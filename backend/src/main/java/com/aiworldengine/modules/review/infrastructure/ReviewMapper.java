package com.aiworldengine.modules.review.infrastructure;

import com.aiworldengine.modules.review.domain.ReviewSchedule;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ReviewMapper {
    record StoredCard(Long id, String itemType, Long itemId, int reviewCount, Double stability, Double difficulty,
                      LocalDate dueDate, LocalDate lastReviewDate, String originalText, String correctedText,
                      String explanation, String errorType, String word, String meaning, String example) {
    }

    /** @param nextDate the first day after today with something to review, or null */
    record Summary(int words, int sentences, int reviewedCount, LocalDate nextDate) {
    }

    String CARD = """
            SELECT c.id, c.item_type, c.item_id, c.review_count, c.stability, c.difficulty, c.due_date, c.last_review_date,
                   s.original_text, s.corrected_text, s.explanation, s.error_type, w.word, w.meaning, w.example
            FROM review_cards c
            LEFT JOIN sentence_corrections s ON c.item_type = 'correction' AND s.id = c.item_id
            LEFT JOIN vocabulary_words w ON c.item_type = 'word' AND w.id = c.item_id
            WHERE c.user_id = #{user}
            """;

    /** A null type stands for every kind of item. */
    String OF_TYPE = " AND (#{type,jdbcType=VARCHAR} IS NULL OR item_type = #{type,jdbcType=VARCHAR}) ";

    @Select(CARD + OF_TYPE + "AND c.due_date <= #{today} ORDER BY c.due_date, c.id LIMIT #{limit}")
    List<StoredCard> due(@Param("user") long user, @Param("type") String type, @Param("today") LocalDate today,
                         @Param("limit") int limit);

    @Select(CARD + " AND c.id = #{id}")
    StoredCard find(@Param("user") long user, @Param("id") long id);

    @Select("SELECT COUNT(*) FROM review_cards WHERE user_id = #{user} AND due_date <= #{today}" + OF_TYPE)
    int countDue(@Param("user") long user, @Param("type") String type, @Param("today") LocalDate today);

    @Select("SELECT COUNT(*) FROM review_logs WHERE user_id = #{user} AND review_date = #{today}" + OF_TYPE)
    int countReviewed(@Param("user") long user, @Param("type") String type, @Param("today") LocalDate today);

    @Select("""
            SELECT COUNT(CASE WHEN item_type = 'word' AND due_date <= #{today} THEN 1 END) AS words,
                   COUNT(CASE WHEN item_type = 'correction' AND due_date <= #{today} THEN 1 END) AS sentences,
                   (SELECT COUNT(*) FROM review_logs WHERE user_id = #{user} AND review_date = #{today}) AS reviewed_count,
                   MIN(CASE WHEN due_date > #{today} THEN due_date END) AS next_date
            FROM review_cards WHERE user_id = #{user}
            """)
    Summary summary(@Param("user") long user, @Param("today") LocalDate today);

    @Insert("""
            INSERT INTO review_cards(user_id, item_type, item_id, due_date)
            VALUES (#{user}, #{type}, #{item}, #{today})
            ON DUPLICATE KEY UPDATE item_id = #{item}
            """)
    void add(@Param("user") long user, @Param("type") String type, @Param("item") long item,
             @Param("today") LocalDate today);

    @Delete("DELETE FROM review_cards WHERE user_id = #{user} AND item_type = #{type} AND item_id = #{item}")
    int remove(@Param("user") long user, @Param("type") String type, @Param("item") long item);

    /** The review count is the version: a repeated or outdated submission changes nothing. */
    @Update("""
            UPDATE review_cards
            SET stability = #{next.stability}, difficulty = #{next.difficulty}, due_date = #{next.due},
                last_review_date = #{next.lastReview}, review_count = review_count + 1,
                lapse_count = lapse_count + #{lapse}
            WHERE id = #{id} AND user_id = #{user} AND review_count = #{count}
            """)
    int reschedule(@Param("user") long user, @Param("id") long id, @Param("count") int count,
                   @Param("lapse") int lapse, @Param("next") ReviewSchedule next);

    @Insert("""
            INSERT INTO review_logs(user_id, card_id, item_type, rating, matched, answer_text, review_date)
            VALUES (#{user}, #{card}, #{type}, #{rating}, #{matched}, #{answer}, #{today})
            """)
    void log(@Param("user") long user, @Param("card") long card, @Param("type") String type,
             @Param("rating") String rating, @Param("matched") boolean matched, @Param("answer") String answer,
             @Param("today") LocalDate today);
}
