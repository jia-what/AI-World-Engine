package com.aiworldengine.modules.vocabulary.infrastructure;

import com.aiworldengine.modules.review.domain.Growth;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface VocabularyMapper {
    record Word(Long id, String word, String meaning, String example, int reviewCount, LocalDate dueDate,
                int stage) {
    }

    record Counts(int all, int due, int sprout, int leaf, int bud, int bloom) {
    }

    String WORDS = """
             FROM vocabulary_words w
            LEFT JOIN review_cards c ON c.user_id = w.user_id AND c.item_type = 'word' AND c.item_id = w.id
            WHERE w.user_id = #{user}
              AND (#{keyword} = '' OR INSTR(LOWER(w.word), LOWER(#{keyword})) > 0 OR INSTR(w.meaning, #{keyword}) > 0)
            """;

    /** The same steps as {@link Growth#stage}, for filtering and counting. */
    String STAGE = "CASE WHEN c.stability >= " + Growth.BLOOM_DAYS + " THEN 3 WHEN c.stability >= " + Growth.BUD_DAYS
            + " THEN 2 WHEN c.stability >= " + Growth.LEAF_DAYS + " THEN 1 ELSE 0 END";

    @Select("SELECT w.id, w.word, w.meaning, w.example, COALESCE(c.review_count, 0) AS review_count, c.due_date, "
            + STAGE + " AS stage" + WORDS
            + " AND (#{due} = FALSE OR c.due_date <= #{today})"
            + " AND (#{stage,jdbcType=INTEGER} IS NULL OR " + STAGE + " = #{stage,jdbcType=INTEGER})"
            + " ORDER BY w.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Word> list(@Param("user") long user, @Param("keyword") String keyword, @Param("due") boolean due,
                    @Param("stage") Integer stage, @Param("today") LocalDate today,
                    @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT COUNT(*), COUNT(CASE WHEN c.due_date <= #{today} THEN 1 END)"
            + ", COUNT(CASE WHEN " + STAGE + " = 0 THEN 1 END), COUNT(CASE WHEN " + STAGE + " = 1 THEN 1 END)"
            + ", COUNT(CASE WHEN " + STAGE + " = 2 THEN 1 END), COUNT(CASE WHEN " + STAGE + " = 3 THEN 1 END)" + WORDS)
    Counts count(@Param("user") long user, @Param("keyword") String keyword, @Param("today") LocalDate today);

    @Select("SELECT id FROM vocabulary_words WHERE user_id = #{user} AND LOWER(word) = LOWER(#{word})")
    Long findId(@Param("user") long user, @Param("word") String word);

    @Insert("""
            INSERT INTO vocabulary_words(user_id, word, meaning, example)
            VALUES (#{user}, #{word}, #{meaning}, #{example,jdbcType=VARCHAR})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Map<String, Object> row);

    @Update("""
            UPDATE vocabulary_words SET word = #{word}, meaning = #{meaning}, example = #{example,jdbcType=VARCHAR}
            WHERE id = #{id} AND user_id = #{user}
            """)
    int update(@Param("user") long user, @Param("id") long id, @Param("word") String word,
               @Param("meaning") String meaning, @Param("example") String example);

    @Delete("DELETE FROM vocabulary_words WHERE id = #{id} AND user_id = #{user}")
    int delete(@Param("user") long user, @Param("id") long id);
}
