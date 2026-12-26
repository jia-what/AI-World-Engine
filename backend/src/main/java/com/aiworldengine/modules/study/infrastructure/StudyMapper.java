package com.aiworldengine.modules.study.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;

@Mapper
public interface StudyMapper {
    @Insert("""
            INSERT INTO daily_checkins(user_id, check_date) VALUES(#{user}, #{day})
            ON DUPLICATE KEY UPDATE check_date = #{day}
            """)
    void checkIn(@Param("user") long user, @Param("day") LocalDate day);

    @Select("SELECT check_date FROM daily_checkins WHERE user_id=#{user} AND check_date <= #{day} ORDER BY check_date DESC")
    List<LocalDate> dates(@Param("user") long user, @Param("day") LocalDate day);

    record IslandRow(long id, long chapterId, String chapterTitle, int revision, String season, String title) {}

    /** The four islands of a chapter are created in the order of the seasons. */
    @Select("""
            SELECT i.id, c.id AS chapter_id, c.title AS chapter_title, c.revision, i.season, i.title
            FROM study_chapters c JOIN study_islands i ON i.chapter_id=c.id
            ORDER BY c.position, c.id, i.id
            """)
    List<IslandRow> islands();

    record HouseRow(long islandId, int plot, long scenarioId, String title, String goal,
                    Long completedId, Long currentId, boolean hasPrep, String place, String rules,
                    String progress, String level, String passedLevels, String focus, String room) {}

    /** Houses the learner can see. Only an attempt of the current version is gone on with. */
    @Select("""
            SELECT h.island_id, h.plot, s.id AS scenario_id, s.title, v.communication_goal AS goal,
                   a.completed_id, a.current_id,
                   EXISTS(SELECT 1 FROM scenario_prep_items m WHERE m.scenario_id=s.id) AS has_prep,
                   s.place, v.rules_json AS rules, i.task_progress_json AS progress, c.level, a.passed_levels, s.focus, s.room
            FROM study_places h JOIN scenarios s ON s.id=h.scenario_id AND s.publish_status='published'
            JOIN scenario_versions v ON v.id=s.current_version_id
            LEFT JOIN (
              SELECT l.scenario_id,
                GROUP_CONCAT(DISTINCT CASE WHEN l.passed=TRUE THEN l.level END) AS passed_levels,
                MAX(CASE WHEN l.lifecycle_status='completed' AND l.passed=TRUE THEN l.id END) AS completed_id,
                MAX(CASE WHEN l.lifecycle_status IN ('active','paused')
                    AND l.scenario_version_id=sc.current_version_id THEN l.id END) AS current_id
              FROM learning_instances l JOIN scenarios sc ON sc.id=l.scenario_id
              WHERE l.user_id=#{user} GROUP BY l.scenario_id
            ) a ON a.scenario_id=s.id
            LEFT JOIN instance_states i ON i.instance_id=a.current_id
            LEFT JOIN learning_instances c ON c.id=a.current_id
            ORDER BY h.island_id, h.plot
            """)
    List<HouseRow> houses(long user);

    record SkillAverage(String skill, double average, long total) {}

    /** Average stars of every skill over the last conversations that have been judged. */
    @Select("""
            SELECT s.skill, AVG(1.0 * s.stars) AS average, COUNT(*) AS total FROM learning_scores s
            JOIN (SELECT DISTINCT i.id FROM learning_instances i JOIN learning_scores r ON r.instance_id = i.id
                  WHERE i.user_id = #{user} ORDER BY i.id DESC LIMIT #{recent}) last ON last.id = s.instance_id
            GROUP BY s.skill
            """)
    List<SkillAverage> skills(@Param("user") long user, @Param("recent") int recent);

    record ScenarioStars(long scenarioId, int stars) {}

    /** The latest conversation first. */
    @Select("""
            SELECT i.scenario_id, s.stars FROM learning_scores s JOIN learning_instances i ON i.id = s.instance_id
            WHERE i.user_id = #{user} AND s.skill = #{skill} ORDER BY i.id DESC LIMIT 200
            """)
    List<ScenarioStars> starsByScenario(@Param("user") long user, @Param("skill") String skill);

    record PlacedRow(long islandId, int plot, long scenarioId, String title, String place, boolean open) {}

    /** Every house on the map, with those whose scenario has been taken down. */
    @Select("""
            SELECT h.island_id, h.plot, s.id AS scenario_id, s.title, s.place,
                   (s.publish_status='published' AND s.current_version_id IS NOT NULL) AS open
            FROM study_places h JOIN scenarios s ON s.id=h.scenario_id ORDER BY h.island_id, h.plot
            """)
    List<PlacedRow> placed();

    record WaitingRow(long scenarioId, String title, String place) {}

    @Select("""
            SELECT s.id, s.title, s.place FROM scenarios s
            WHERE s.publish_status='published' AND s.current_version_id IS NOT NULL AND s.owner_id IS NULL
              AND NOT EXISTS (SELECT 1 FROM study_places h WHERE h.scenario_id=s.id)
            ORDER BY s.id DESC
            """)
    List<WaitingRow> waiting();

    @Select("SELECT id FROM users WHERE id=#{user} FOR UPDATE")
    Long lockUser(long user);

    record ChapterRow(long id, int revision) {}

    @Select("SELECT id, revision FROM study_chapters ORDER BY position, id FOR UPDATE")
    List<ChapterRow> lockChapters();

    @Delete("DELETE FROM study_places")
    void clearPlaces();

    @Delete("DELETE FROM study_islands WHERE chapter_id=#{id}")
    void deleteIslands(long id);

    @Delete("DELETE FROM study_chapters WHERE id=#{id}")
    void deleteChapter(long id);

    /** Puts the new id into the map under "id". */
    @Insert("INSERT INTO study_chapters(title, position, revision) VALUES(#{title}, #{position}, #{revision})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertChapter(Map<String, Object> chapter);

    @Update("UPDATE study_chapters SET title=#{title}, position=#{position}, revision=#{revision} WHERE id=#{id}")
    void updateChapter(@Param("id") long id, @Param("title") String title, @Param("position") int position,
                       @Param("revision") int revision);

    @Insert("INSERT INTO study_islands(chapter_id, season, title) VALUES(#{chapter}, #{season}, #{title})")
    void insertIsland(@Param("chapter") long chapter, @Param("season") String season, @Param("title") String title);

    @Update("UPDATE study_islands SET title=#{title} WHERE chapter_id=#{chapter} AND season=#{season}")
    void renameIsland(@Param("chapter") long chapter, @Param("season") String season, @Param("title") String title);

    @Insert("""
            INSERT INTO study_places(scenario_id, island_id, plot)
            SELECT #{scenario}, id, #{plot} FROM study_islands WHERE chapter_id=#{chapter} AND season=#{season}
            """)
    void place(@Param("chapter") long chapter, @Param("season") String season, @Param("plot") int plot,
               @Param("scenario") long scenario);
}
