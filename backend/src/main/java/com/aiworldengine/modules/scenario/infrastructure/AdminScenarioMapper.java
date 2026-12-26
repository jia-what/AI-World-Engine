package com.aiworldengine.modules.scenario.infrastructure;

import com.aiworldengine.modules.scenario.application.ScenarioDraft;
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
public interface AdminScenarioMapper {
    String MATCHES = """
             (#{keyword,jdbcType=VARCHAR} IS NULL OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(s.title)) > 0
               OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(s.topic)) > 0)
            """;

    /** A null status stands for all of them. The figures are only looked up for the rows of the page. */
    @Select("""
            SELECT s.id, s.title, s.difficulty, s.topic, s.publish_status, s.current_version_id, sv.version_no,
                   s.code LIKE 'ai-%' AS ai_generated, s.place,
                   (SELECT COUNT(*) FROM scenario_prep_items m WHERE m.scenario_id = s.id) AS prep_items,
                   (SELECT COUNT(*) FROM learning_instances i WHERE i.scenario_id = s.id) AS practices,
                   EXISTS(SELECT 1 FROM study_places h WHERE h.scenario_id = s.id) AS on_map
            FROM scenarios s LEFT JOIN scenario_versions sv ON sv.id = s.current_version_id
            WHERE (#{status,jdbcType=VARCHAR} IS NULL OR s.publish_status = #{status,jdbcType=VARCHAR}) AND
            """ + MATCHES + "ORDER BY s.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<ScenarioSummary> list(@Param("status") String status, @Param("keyword") String keyword,
                               @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) AS every_one, COUNT(CASE WHEN s.publish_status = 'published' THEN 1 END) AS published,
                   COUNT(CASE WHEN s.publish_status = 'draft' THEN 1 END) AS draft,
                   COUNT(CASE WHEN s.publish_status = 'archived' THEN 1 END) AS archived
            FROM scenarios s WHERE
            """ + MATCHES)
    ScenarioCounts count(@Param("keyword") String keyword);

    @Select("""
            SELECT s.id AS scenario_id, s.publish_status, sv.id AS version_id, sv.version_no,
                   s.title, s.summary, s.difficulty, s.topic, sv.background,
                   sv.learner_role, sv.ai_role, sv.communication_goal, sv.opening_text,
                   CAST(sv.rules_json AS CHAR), CAST(sv.initial_state_json AS CHAR),
                   CAST(sv.completion_rules_json AS CHAR), CAST(sv.feedback_policy_json AS CHAR),
                   s.place, s.focus
            FROM scenarios s JOIN scenario_versions sv ON sv.id = s.current_version_id
            WHERE s.id = #{id}
            """)
    StoredScenario detail(Long id);

    @Select("SELECT place FROM scenarios")
    List<String> places();

    @Select("SELECT current_version_id FROM scenarios WHERE id = #{id} FOR UPDATE")
    LockedScenario lock(Long id);

    @Insert("""
            INSERT INTO scenarios(code, title, summary, difficulty, topic, place, focus, created_by)
            VALUES(#{code}, #{draft.title}, #{draft.summary}, #{draft.difficulty}, #{draft.topic},
                #{draft.place}, #{draft.focus,jdbcType=VARCHAR}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertScenario(Map<String, Object> params);

    @Insert("""
            INSERT INTO scenario_versions(
                scenario_id, version_no, background, learner_role, ai_role, communication_goal, opening_text,
                rules_json, initial_state_json, completion_rules_json, feedback_policy_json
            ) VALUES (
                #{scenarioId}, #{versionNo}, #{draft.background}, #{draft.learnerRole}, #{draft.aiRole},
                #{draft.communicationGoal}, #{draft.openingText}, CAST(#{rules} AS JSON),
                CAST(#{initialState} AS JSON), CAST(#{completionRules} AS JSON),
                CAST(#{feedbackPolicy,jdbcType=VARCHAR} AS JSON)
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertVersion(Map<String, Object> params);

    @Update("""
            UPDATE scenarios
            SET current_version_id = #{versionId}, title = #{draft.title}, summary = #{draft.summary},
                difficulty = #{draft.difficulty}, topic = #{draft.topic}, place = #{draft.place},
                focus = #{draft.focus,jdbcType=VARCHAR}
            WHERE id = #{id}
            """)
    void useVersion(@Param("id") Long id, @Param("versionId") Long versionId, @Param("draft") ScenarioDraft draft);

    @Update("UPDATE scenarios SET publish_status = #{status} WHERE id = #{id}")
    void setStatus(@Param("id") Long id, @Param("status") String status);

    @Select("""
            SELECT s.title, s.publish_status, (SELECT COUNT(*) FROM learning_instances i WHERE i.scenario_id = s.id) AS practices,
                   EXISTS(SELECT 1 FROM study_places h WHERE h.scenario_id = s.id) AS on_map
            FROM scenarios s WHERE s.id = #{id}
            """)
    Leavable leavable(Long id);

    @Delete("DELETE FROM scenario_prep_items WHERE scenario_id = #{id}")
    void deletePrepItems(Long id);

    @Delete("DELETE FROM scenario_preps WHERE scenario_id = #{id}")
    void deletePrep(Long id);

    @Update("UPDATE scenarios SET current_version_id = NULL WHERE id = #{id}")
    void forgetVersion(Long id);

    @Delete("DELETE FROM scenario_versions WHERE scenario_id = #{id}")
    void deleteVersions(Long id);

    @Delete("DELETE FROM scenarios WHERE id = #{id}")
    void deleteScenario(Long id);

    /** What decides whether a scenario can go */
    record Leavable(String title, String publishStatus, int practices, boolean onMap) {
    }

    record ScenarioSummary(Long scenarioId, String title, String difficulty, String topic, String publishStatus,
                           Long versionId, Integer versionNumber, boolean generated, String place,
                           int prepItems, int practices, boolean onMap) {
    }

    record ScenarioCounts(int all, int published, int draft, int archived) {
    }

    record LockedScenario(Long versionId) {
    }

    record StoredScenario(Long scenarioId, String publishStatus, Long versionId, int versionNumber,
                          String title, String summary, String difficulty, String topic, String background,
                          String learnerRole, String aiRole, String communicationGoal, String openingText,
                          String rules, String initialState, String completionRules, String feedbackPolicy,
                          String place, String focus) {
    }
}
