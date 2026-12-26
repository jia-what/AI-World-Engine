package com.aiworldengine.modules.scenario.infrastructure;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OwnScenarioMapper {
    /** @param open false after an administrator has taken it down */
    record Own(long scenarioId, String title, String idea, String summary, String difficulty, String topic, String place,
               String room, String learnerRole, String aiRole, String communicationGoal, boolean open, int practices) {
    }

    @Select("""
            SELECT s.id, s.title, s.idea, s.summary, s.difficulty, s.topic, s.place, s.room, v.learner_role, v.ai_role,
                   v.communication_goal, s.publish_status = 'published' AS open,
                   (SELECT COUNT(*) FROM learning_instances i WHERE i.scenario_id = s.id) AS practices
            FROM scenarios s JOIN scenario_versions v ON v.id = s.current_version_id
            WHERE s.owner_id = #{owner} AND s.publish_status <> 'removed' ORDER BY s.id DESC
            """)
    List<Own> list(long owner);

    /** Two requests at once must not get past the limit together. */
    @Select("SELECT id FROM users WHERE id = #{user} FOR UPDATE")
    Long lockUser(long user);
}
