package com.aiworldengine.modules.leveltest.infrastructure;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface LevelTestMapper {
    record StoredTest(long id, long userId, String resultLevel, LocalDateTime finishedAt) {
    }

    record StoredQuestion(int number, String level, String prompt, String optionA, String optionB, String optionC,
                          String optionD, int answerIndex, String explanation, Integer chosenIndex) {
    }

    record PathLink(String id, String title, String difficulty) {
    }

    record ScenarioLink(long id, String title, String difficulty) {
    }

    @Select("SELECT id FROM users WHERE id = #{user} FOR UPDATE")
    Long lockUser(long user);

    String TEST = "SELECT id, user_id, result_level, finished_at FROM level_tests ";

    @Select(TEST + "WHERE user_id = #{user} AND finished_at IS NULL ORDER BY id DESC LIMIT 1")
    StoredTest unfinished(long user);

    @Select(TEST + "WHERE user_id = #{user} AND finished_at IS NOT NULL ORDER BY id DESC LIMIT 1")
    StoredTest latest(long user);

    @Select(TEST + "WHERE id = #{id} FOR UPDATE")
    StoredTest lock(long id);

    @Insert("INSERT INTO level_tests(user_id) VALUES (#{user})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertTest(Map<String, Object> row);

    @Select("SELECT id FROM level_questions WHERE level = #{level} ORDER BY RAND() LIMIT #{count}")
    List<Long> draw(@Param("level") String level, @Param("count") int count);

    @Insert("INSERT INTO level_test_answers(test_id, position, question_id) VALUES (#{test}, #{position}, #{question})")
    void addQuestion(@Param("test") long test, @Param("position") int position, @Param("question") long question);

    @Select("""
            SELECT a.position, q.level, q.prompt, q.option_a, q.option_b, q.option_c, q.option_d,
                   q.answer_index, q.explanation, a.chosen_index
            FROM level_test_answers a JOIN level_questions q ON q.id = a.question_id
            WHERE a.test_id = #{test} ORDER BY a.position
            """)
    List<StoredQuestion> questions(long test);

    @Update("UPDATE level_test_answers SET chosen_index = #{chosen} WHERE test_id = #{test} AND position = #{position}")
    void answer(@Param("test") long test, @Param("position") int position, @Param("chosen") int chosen);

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
