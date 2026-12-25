package com.aiworldengine.modules.study.infrastructure;

import java.time.LocalDate;
import java.util.List;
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

    record Row(String id, String title, String difficulty, boolean published, int revision,
               int stepNo, long scenarioId, String scenarioTitle, String goal, boolean available,
               Long completedId, Long currentId, boolean hasPrep, String place, String rules,
               String progress) {}

    // A completed scenario counts across paths. Only resume an attempt of the current version.
    @Select("""
            SELECT p.id, p.title, p.difficulty, p.published, p.revision, t.step_no, s.id AS scenario_id,
                   s.title AS scenario_title, v.communication_goal AS goal,
                   (s.publish_status='published' AND v.id IS NOT NULL) AS available,
                   a.completed_id, a.current_id,
                   EXISTS(SELECT 1 FROM scenario_prep_items m WHERE m.scenario_id=s.id) AS has_prep,
                   s.place, v.rules_json AS rules, i.task_progress_json AS progress
            FROM study_paths p JOIN study_steps t ON t.path_id=p.id
            JOIN scenarios s ON s.id=t.scenario_id
            LEFT JOIN scenario_versions v ON v.id=s.current_version_id
            LEFT JOIN (
              SELECT l.scenario_id,
                MAX(CASE WHEN l.lifecycle_status='completed' THEN l.id END) AS completed_id,
                MAX(CASE WHEN l.lifecycle_status IN ('active','paused')
                    AND l.scenario_version_id=sc.current_version_id THEN l.id END) AS current_id
              FROM learning_instances l JOIN scenarios sc ON sc.id=l.scenario_id
              WHERE l.user_id=#{user} GROUP BY l.scenario_id
            ) a ON a.scenario_id=s.id
            LEFT JOIN instance_states i ON i.instance_id=a.current_id
            WHERE (p.published=TRUE OR #{admin}=TRUE) AND (#{id,jdbcType=VARCHAR} IS NULL OR p.id=#{id,jdbcType=VARCHAR})
            ORDER BY p.difficulty,p.id,t.step_no
            """)
    List<Row> paths(@Param("user") long user, @Param("admin") boolean admin, @Param("id") String id);

    @Select("SELECT id FROM users WHERE id=#{user} FOR UPDATE")
    Long lockUser(long user);

    @Select("SELECT revision FROM study_paths WHERE id=#{id} FOR UPDATE")
    Integer lockPath(String id);

    @Insert("INSERT INTO study_paths(id,title,difficulty,published) VALUES(#{id},#{title},#{level},#{published})")
    void insertPath(@Param("id") String id, @Param("title") String title, @Param("level") String level,
                    @Param("published") boolean published);

    @Update("UPDATE study_paths SET title=#{title}, difficulty=#{level}, published=#{published}, revision=revision+1 WHERE id=#{id}")
    void updatePath(@Param("id") String id, @Param("title") String title, @Param("level") String level,
                    @Param("published") boolean published);

    @Delete("DELETE FROM study_steps WHERE path_id=#{id}")
    void clearSteps(String id);

    @Insert("INSERT INTO study_steps(path_id,step_no,scenario_id) VALUES(#{id},#{step},#{scenario})")
    void addStep(@Param("id") String id, @Param("step") int step, @Param("scenario") long scenario);
}
