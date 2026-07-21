package com.aiworldengine.modules.instance.infrastructure;

import java.util.Map;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LearningFeedbackMapper {
    @Insert(value={"INSERT INTO learning_feedbacks(\n  instance_id, goal_completion_summary, strengths_json, improvements_json,\n  detail_json, status)\nVALUES(\n  #{instanceId}, #{goalCompletionSummary}, CAST(#{strengthsJson} AS JSON),\n  CAST(#{improvementsJson} AS JSON), CAST(#{detailJson} AS JSON), #{status})\nON DUPLICATE KEY UPDATE\n  goal_completion_summary = VALUES(goal_completion_summary),\n  strengths_json = VALUES(strengths_json),\n  improvements_json = VALUES(improvements_json),\n  detail_json = VALUES(detail_json),\n  status = VALUES(status)\n"})
    public int upsert(@Param(value="instanceId") Long var1, @Param(value="goalCompletionSummary") String var2, @Param(value="strengthsJson") String var3, @Param(value="improvementsJson") String var4, @Param(value="detailJson") String var5, @Param(value="status") String var6);

    @Select(value={"SELECT instance_id AS instanceId,\n       goal_completion_summary AS goalCompletionSummary,\n       CAST(strengths_json AS CHAR) AS strengthsJson,\n       CAST(improvements_json AS CHAR) AS improvementsJson,\n       CAST(detail_json AS CHAR) AS detailJson,\n       helpful_mark AS helpfulMark,\n       status\nFROM learning_feedbacks\nWHERE instance_id = #{instanceId}\nLIMIT 1\n"})
    public Map<String, Object> findByInstanceId(Long var1);
}

