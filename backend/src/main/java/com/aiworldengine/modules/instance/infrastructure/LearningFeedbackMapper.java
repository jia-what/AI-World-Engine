package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.application.feedback.LearningFeedbackService.SkillScore;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LearningFeedbackMapper {
    @Insert("INSERT INTO learning_feedbacks(instance_id,status) VALUES(#{instanceId},'pending') "
            + "ON DUPLICATE KEY UPDATE instance_id=VALUES(instance_id)")
    int ensurePending(Long instanceId);

    @org.apache.ibatis.annotations.Update("UPDATE learning_feedbacks SET status='processing', generation_token=#{token}, "
            + "generation_started_at=CURRENT_TIMESTAMP WHERE instance_id=#{instanceId} "
            + "AND (status IN ('pending','failed') OR (status='processing' AND "
            + "(generation_started_at IS NULL OR TIMESTAMPDIFF(SECOND,generation_started_at,CURRENT_TIMESTAMP) >= #{leaseSeconds})))")
    int claimGeneration(@Param("instanceId") Long instanceId, @Param("token") String token,
                        @Param("leaseSeconds") int leaseSeconds);

    @org.apache.ibatis.annotations.Update("UPDATE learning_feedbacks SET goal_completion_summary=#{summary}, "
            + "strengths_json=CAST(#{strengths} AS JSON), improvements_json=CAST(#{improvements} AS JSON), "
            + "detail_json=CAST(#{detail} AS JSON), status='generated' "
            + "WHERE instance_id=#{instanceId} AND status='processing' AND generation_token=#{token}")
    int saveGenerated(@Param("instanceId") Long instanceId, @Param("summary") String summary,
                      @Param("strengths") String strengths, @Param("improvements") String improvements,
                      @Param("detail") String detail, @Param("token") String token);

    @org.apache.ibatis.annotations.Update("UPDATE learning_feedbacks SET status='failed' "
            + "WHERE instance_id=#{instanceId} AND status='processing' AND generation_token=#{token}")
    int markGenerationFailed(@Param("instanceId") Long instanceId, @Param("token") String token);
    @Select(value={"SELECT instance_id AS instanceId,\n       goal_completion_summary AS goalCompletionSummary,\n       CAST(strengths_json AS CHAR) AS strengthsJson,\n       CAST(improvements_json AS CHAR) AS improvementsJson,\n       CAST(detail_json AS CHAR) AS detailJson,\n       helpful_mark AS helpfulMark,\n       status\nFROM learning_feedbacks\nWHERE instance_id = #{instanceId}\nLIMIT 1\n"})
    public Map<String, Object> findByInstanceId(Long var1);

    /** Called in the transaction of {@link #saveGenerated}, which lets only one of two parallel attempts through. */
    @Insert("INSERT INTO learning_scores(instance_id, skill, stars, reason) VALUES(#{instance}, #{skill}, #{stars}, #{reason})")
    void saveScore(@Param("instance") long instance, @Param("skill") String skill, @Param("stars") int stars,
                   @Param("reason") String reason);

    @Select("SELECT skill, stars, reason FROM learning_scores WHERE instance_id = #{instance}")
    List<SkillScore> scores(long instance);
}

