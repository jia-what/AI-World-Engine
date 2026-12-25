package com.aiworldengine.modules.leveltest.infrastructure;

import java.time.LocalDateTime;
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
public interface LevelTestMapper {
    record StoredTest(long id, long userId, int stage, boolean listening, String resultLevel, LocalDateTime finishedAt) {
    }

    /** kind and body belong to the text the question is about; a question of its own has the kind "use". */
    record StoredQuestion(int number, int stage, String level, Long passageId, String kind, String body, String prompt,
                          String optionA, String optionB, String optionC, String optionD, int answerIndex,
                          String explanation, Integer chosenIndex) {
    }

    record Stock(String level, String kind, int amount) {
    }

    record PathLink(String id, String title, String difficulty) {
    }

    record ScenarioLink(long id, String title, String difficulty) {
    }

    @Select("SELECT id FROM users WHERE id = #{user} FOR UPDATE")
    Long lockUser(long user);

    String TEST = "SELECT id, user_id, stage, listening, result_level, finished_at FROM level_tests ";

    @Select(TEST + "WHERE user_id = #{user} AND finished_at IS NULL ORDER BY id DESC LIMIT 1")
    StoredTest unfinished(long user);

    @Select(TEST + "WHERE user_id = #{user} AND finished_at IS NOT NULL ORDER BY id DESC LIMIT 1")
    StoredTest latest(long user);

    @Select(TEST + "WHERE id = #{id} FOR UPDATE")
    StoredTest lock(long id);

    @Insert("INSERT INTO level_tests(user_id, stage) VALUES (#{user}, 1)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertTest(Map<String, Object> row);

    @Select("""
            SELECT level, 'use' AS kind, COUNT(*) AS amount FROM level_questions
            WHERE passage_id IS NULL AND active = TRUE GROUP BY level
            UNION ALL
            SELECT level, kind, COUNT(*) FROM level_passages GROUP BY level, kind
            """)
    List<Stock> stock();

    /** Questions the learner has met least often come first. */
    @Select("""
            SELECT q.id FROM level_questions q
            WHERE q.level = #{level} AND q.passage_id IS NULL AND q.active = TRUE
            ORDER BY (SELECT COUNT(*) FROM level_test_answers a JOIN level_tests t ON t.id = a.test_id
                      WHERE a.question_id = q.id AND t.user_id = #{user}), RAND()
            LIMIT #{count}
            """)
    List<Long> drawQuestions(@Param("user") long user, @Param("level") String level, @Param("count") int count);

    /** The same for texts. A text never comes up twice in one test. */
    @Select("""
            SELECT p.id FROM level_passages p
            WHERE p.level = #{level} AND p.kind = #{kind} AND NOT EXISTS (
                SELECT 1 FROM level_test_answers a JOIN level_questions q ON q.id = a.question_id
                WHERE a.test_id = #{test} AND q.passage_id = p.id)
            ORDER BY (SELECT COUNT(*) FROM level_test_answers a JOIN level_tests t ON t.id = a.test_id
                      JOIN level_questions q ON q.id = a.question_id
                      WHERE q.passage_id = p.id AND t.user_id = #{user}), RAND()
            LIMIT #{count}
            """)
    List<Long> drawPassages(@Param("user") long user, @Param("test") long test, @Param("level") String level,
                            @Param("kind") String kind, @Param("count") int count);

    @Select("SELECT id FROM level_questions WHERE passage_id = #{passage} ORDER BY id")
    List<Long> questionsAbout(long passage);

    @Insert("""
            INSERT INTO level_test_answers(test_id, position, stage, question_id)
            VALUES (#{test}, #{position}, #{stage}, #{question})
            """)
    void addQuestion(@Param("test") long test, @Param("position") int position, @Param("stage") int stage,
                     @Param("question") long question);

    @Select("""
            SELECT a.position, a.stage, q.level, q.passage_id, COALESCE(p.kind, 'use') AS kind, p.body, q.prompt,
                   q.option_a, q.option_b, q.option_c, q.option_d, q.answer_index, q.explanation, a.chosen_index
            FROM level_test_answers a JOIN level_questions q ON q.id = a.question_id
            LEFT JOIN level_passages p ON p.id = q.passage_id
            WHERE a.test_id = #{test} ORDER BY a.position
            """)
    List<StoredQuestion> questions(long test);

    @Update("UPDATE level_test_answers SET chosen_index = #{chosen} WHERE test_id = #{test} AND position = #{position}")
    void answer(@Param("test") long test, @Param("position") int position, @Param("chosen") int chosen);

    @Delete("DELETE FROM level_test_answers WHERE test_id = #{test} AND position = #{position}")
    void removeQuestion(@Param("test") long test, @Param("position") int position);

    @Update("UPDATE level_tests SET listening = FALSE WHERE id = #{id}")
    void skipListening(long id);

    @Update("UPDATE level_tests SET stage = #{stage} WHERE id = #{id}")
    void moveOn(@Param("id") long id, @Param("stage") int stage);

    @Update("UPDATE level_tests SET result_level = #{level}, finished_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void finish(@Param("id") long id, @Param("level") String level);

    /** Paths of the closest level that is not above the result. */
    @Select("""
            SELECT id, title, difficulty FROM study_paths
            WHERE published = TRUE AND difficulty = (
                SELECT MAX(difficulty) FROM study_paths WHERE published = TRUE AND difficulty <= #{level})
            ORDER BY id
            """)
    List<PathLink> paths(String level);

    @Select("""
            SELECT id, title, difficulty FROM scenarios
            WHERE publish_status = 'published' AND current_version_id IS NOT NULL AND difficulty = (
                SELECT MAX(difficulty) FROM scenarios
                WHERE publish_status = 'published' AND current_version_id IS NOT NULL AND difficulty <= #{level})
            ORDER BY id LIMIT 6
            """)
    List<ScenarioLink> scenarios(String level);
}
