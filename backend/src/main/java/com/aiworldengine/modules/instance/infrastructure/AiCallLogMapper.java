package com.aiworldengine.modules.instance.infrastructure;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AiCallLogMapper {
    @Insert(value={"INSERT INTO ai_call_logs(turn_id, instance_id, provider, status, latency_ms, error_summary)\nVALUES(#{turnId}, #{instanceId}, #{provider}, #{status}, #{latencyMs}, #{errorSummary})\n"})
    public int insert(@Param(value="turnId") Long var1, @Param(value="instanceId") Long var2, @Param(value="provider") String var3, @Param(value="status") String var4, @Param(value="latencyMs") Integer var5, @Param(value="errorSummary") String var6);
}

