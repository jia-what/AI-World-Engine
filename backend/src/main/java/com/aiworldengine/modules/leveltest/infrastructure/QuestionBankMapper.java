package com.aiworldengine.modules.leveltest.infrastructure;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * The bank is managed in units: a question of its own (kind "use"), or a text with all its questions. Units of the
 * first sort are numbered by their question, the others by their text.
 */
@Mapper
public interface QuestionBankMapper {
    /** @param text whether the number is that of a text */
    record Unit(long id, boolean text, String level, String kind, String body, boolean active) {
    }

    record Question(long unitId, String prompt, String optionA, String optionB, String optionC, String optionD,
                    int answerIndex, String explanation) {
    }

    /** How a unit did in tests: answers given, and how many of them were right */
    record Use(long unitId, int tests, int answers, int correct) {
    }

    record Counts(int all, int active, int stopped) {
    }

    String UNITS = """
            (SELECT q.id, FALSE AS is_text, q.level, 'use' AS kind, NULL AS body, q.active, q.created_at, q.prompt AS words
             FROM level_questions q WHERE q.passage_id IS NULL
             UNION ALL
             SELECT p.id, TRUE, p.level, p.kind, p.body, p.active, p.created_at, p.body FROM level_passages p) u
            WHERE (#{level,jdbcType=VARCHAR} IS NULL OR u.level = #{level,jdbcType=VARCHAR})
              AND (#{kind,jdbcType=VARCHAR} IS NULL OR u.kind = #{kind,jdbcType=VARCHAR})
              AND (#{keyword,jdbcType=VARCHAR} IS NULL OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(u.words)) > 0
                OR (u.is_text AND EXISTS (SELECT 1 FROM level_questions about WHERE about.passage_id = u.id
                  AND LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(about.prompt)) > 0)))
            """;

    /** New units come first, those the system came with in the order they were written. */
    @Select("SELECT u.id, u.is_text, u.level, u.kind, u.body, u.active FROM " + UNITS + """
              AND (#{active,jdbcType=BOOLEAN} IS NULL OR u.active = #{active,jdbcType=BOOLEAN})
            ORDER BY u.created_at DESC, u.is_text, u.id LIMIT #{limit} OFFSET #{offset}
            """)
    List<Unit> list(@Param("level") String level, @Param("kind") String kind, @Param("active") Boolean active,
                    @Param("keyword") String keyword, @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT COUNT(*) AS every_one, COUNT(CASE WHEN u.active THEN 1 END) AS active, "
            + "COUNT(CASE WHEN NOT u.active THEN 1 END) AS stopped FROM " + UNITS)
    Counts count(@Param("level") String level, @Param("kind") String kind, @Param("keyword") String keyword);

    /** The questions of the given units, texts and single questions apart because their numbers overlap */
    @Select("""
            <script>
            SELECT CASE WHEN passage_id IS NULL THEN id ELSE passage_id END AS unit_id, prompt, option_a, option_b, option_c,
                   option_d, answer_index, explanation
            FROM level_questions WHERE
            <if test="text">passage_id</if><if test="!text">passage_id IS NULL AND id</if>
            IN <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach> ORDER BY id
            </script>
            """)
    List<Question> questions(@Param("text") boolean text, @Param("ids") List<Long> ids);

    @Select("""
            <script>
            SELECT CASE WHEN q.passage_id IS NULL THEN q.id ELSE q.passage_id END AS unit_id, COUNT(DISTINCT a.test_id) AS tests,
                   COUNT(a.chosen_index) AS answers, COUNT(CASE WHEN a.chosen_index = q.answer_index THEN 1 END) AS correct
            FROM level_test_answers a JOIN level_questions q ON q.id = a.question_id WHERE
            <if test="text">q.passage_id</if><if test="!text">q.passage_id IS NULL AND q.id</if>
            IN <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY CASE WHEN q.passage_id IS NULL THEN q.id ELSE q.passage_id END
            </script>
            """)
    List<Use> uses(@Param("text") boolean text, @Param("ids") List<Long> ids);

    @Select("SELECT id, TRUE AS is_text, level, kind, body, active FROM level_passages WHERE id = #{id} FOR UPDATE")
    Unit lockText(long id);

    @Select("""
            SELECT id, FALSE AS is_text, level, 'use' AS kind, NULL AS body, active FROM level_questions
            WHERE id = #{id} AND passage_id IS NULL FOR UPDATE
            """)
    Unit lockQuestion(long id);

    /** Locking them keeps a test from drawing one in the meantime. */
    @Select("SELECT id FROM level_questions WHERE passage_id = #{text} ORDER BY id FOR UPDATE")
    List<Long> lockQuestionsOf(long text);

    /** An active unit that asks the same, by its text or, without one, by its question */
    @Select("SELECT COUNT(*) FROM level_passages WHERE body = #{body} AND active = TRUE AND id <> #{except}")
    int sameText(@Param("body") String body, @Param("except") long except);

    @Select("""
            SELECT COUNT(*) FROM level_questions
            WHERE passage_id IS NULL AND prompt = #{prompt} AND active = TRUE AND id <> #{except}
            """)
    int sameQuestion(@Param("prompt") String prompt, @Param("except") long except);

    @Insert("INSERT INTO level_passages(code, level, kind, body) VALUES (#{code}, #{level}, #{kind}, #{body})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertText(Map<String, Object> row);

    @Insert("""
            INSERT INTO level_questions(code, level, passage_id, prompt, option_a, option_b, option_c, option_d, answer_index,
                                        explanation)
            VALUES (#{code}, #{level}, #{text,jdbcType=BIGINT}, #{prompt}, #{a}, #{b}, #{c}, #{d,jdbcType=VARCHAR}, #{answer},
                    #{explanation})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertQuestion(Map<String, Object> row);

    @Update("UPDATE level_passages SET level = #{level}, body = #{body} WHERE id = #{id}")
    void updateText(@Param("id") long id, @Param("level") String level, @Param("body") String body);

    @Update("""
            UPDATE level_questions SET level = #{level}, prompt = #{prompt}, option_a = #{a}, option_b = #{b}, option_c = #{c},
                option_d = #{d,jdbcType=VARCHAR}, answer_index = #{answer}, explanation = #{explanation} WHERE id = #{id}
            """)
    void updateQuestion(Map<String, Object> row);

    @Update("UPDATE level_passages SET active = #{active} WHERE id = #{id}")
    void useText(@Param("id") long id, @Param("active") boolean active);

    @Update("UPDATE level_questions SET active = #{active} WHERE id = #{id}")
    void useQuestion(@Param("id") long id, @Param("active") boolean active);

    @Delete("DELETE FROM level_questions WHERE passage_id = #{text}")
    void deleteQuestionsOf(long text);

    @Delete("DELETE FROM level_passages WHERE id = #{id}")
    void deleteText(long id);

    @Delete("DELETE FROM level_questions WHERE id = #{id}")
    void deleteQuestion(long id);
}
