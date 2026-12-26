package com.aiworldengine.modules.scenario.infrastructure;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ScenarioMapper {
    /** In the order of the map. Scenarios without a place there come last and have no chapter. */
    @Select("""
            SELECT s.id AS scenarioId, s.title, s.summary, s.difficulty, s.topic, s.place,
                   sv.communication_goal AS communicationGoal, c.position AS chapter, c.title AS chapterTitle
            FROM scenarios s
            LEFT JOIN scenario_versions sv ON sv.id = s.current_version_id
            LEFT JOIN study_places h ON h.scenario_id = s.id
            LEFT JOIN study_islands i ON i.id = h.island_id
            LEFT JOIN study_chapters c ON c.id = i.chapter_id
            WHERE s.publish_status = 'published'
            ORDER BY CASE WHEN c.id IS NULL THEN 1 ELSE 0 END, c.position, i.id, h.plot, s.id
            """)
    public List<Map<String, Object>> listPublished();

    @Select(value={"SELECT s.id AS scenarioId, s.title, s.summary, s.difficulty, s.topic, s.place,\n       sv.learner_role AS learnerRole, sv.ai_role AS aiRole,\n       sv.background, sv.communication_goal AS communicationGoal,\n       sv.opening_text AS openingPreview\nFROM scenarios s\nLEFT JOIN scenario_versions sv ON sv.id = s.current_version_id\nWHERE s.id = #{scenarioId} AND s.publish_status = 'published'\nLIMIT 1\n"})
    public Map<String, Object> findPublishedDetail(Long var1);

    @Select(value={"SELECT s.id AS scenarioId,\n       s.title, s.difficulty,\n       s.publish_status AS publishStatus,\n       s.current_version_id AS currentVersionId,\n       sv.id AS versionId,\n       CAST(sv.rules_json AS CHAR) AS rulesJson,\n       CAST(sv.initial_state_json AS CHAR) AS initialStateJson,\n       CAST(sv.completion_rules_json AS CHAR) AS completionRulesJson,\n       sv.opening_text AS openingText,\n       sv.communication_goal AS communicationGoal,\n       sv.learner_role AS learnerRole,\n       sv.ai_role AS aiRole,\n       sv.background AS background\nFROM scenarios s\nJOIN scenario_versions sv ON sv.id = s.current_version_id\nWHERE s.id = #{scenarioId}\nLIMIT 1\n"})
    public Map<String, Object> findCurrentVersionBundle(Long var1);

    @Select(value={"SELECT s.id AS scenarioId,\n       s.title, s.place, s.difficulty,\n       CAST(sv.rules_json AS CHAR) AS rulesJson,\n       CAST(sv.completion_rules_json AS CHAR) AS completionRulesJson,\n       sv.opening_text AS openingText,\n       sv.communication_goal AS communicationGoal,\n       sv.learner_role AS learnerRole,\n       sv.ai_role AS aiRole, sv.background\nFROM scenario_versions sv\nJOIN scenarios s ON s.id = sv.scenario_id\nWHERE sv.id = #{versionId}\nLIMIT 1\n"})
    public Map<String, Object> findVersionBundle(Long var1);
}

