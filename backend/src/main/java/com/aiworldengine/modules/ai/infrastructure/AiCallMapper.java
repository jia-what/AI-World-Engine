package com.aiworldengine.modules.ai.infrastructure;

import java.time.LocalDate;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiCallMapper {
    /** @param instanceId and turnId are null for calls outside of a practice */
    record Call(long userId, String kind, Long instanceId, Long turnId, String provider, String status, int latencyMs,
                Integer promptTokens, Integer completionTokens, String errorSummary) {
    }

    @Insert("""
            INSERT INTO ai_call_logs(user_id, kind, instance_id, turn_id, provider, status, latency_ms,
                                     prompt_tokens, completion_tokens, error_summary)
            VALUES(#{userId}, #{kind}, #{instanceId,jdbcType=BIGINT}, #{turnId,jdbcType=BIGINT}, #{provider}, #{status},
                   #{latencyMs}, #{promptTokens,jdbcType=INTEGER}, #{completionTokens,jdbcType=INTEGER},
                   #{errorSummary,jdbcType=VARCHAR})
            """)
    void insert(Call call);

    @Select("SELECT COUNT(*) FROM ai_call_logs WHERE user_id = #{user} AND created_at >= #{day}")
    int countSince(@Param("user") long user, @Param("day") LocalDate day);

    @Select("SELECT COUNT(*) FROM ai_call_logs WHERE user_id = #{user} AND kind = #{kind} AND created_at >= #{day}"
            + " AND status = 'success' AND error_summary IS NULL")
    int countKind(@Param("user") long user, @Param("kind") String kind, @Param("day") LocalDate day);
}
