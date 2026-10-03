package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.InteractionTurnEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InteractionTurnMapper {
    @Insert(value={"INSERT INTO interaction_turns(instance_id, user_id, client_turn_key, status, input_text, attempt_token, attempt_started_at)\nVALUES(#{instanceId}, #{userId}, #{clientTurnKey}, #{status}, #{inputText}, #{attemptToken}, CURRENT_TIMESTAMP)\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(InteractionTurnEntity var1);

    @Select(value={"SELECT id, instance_id AS instanceId, user_id AS userId, client_turn_key AS clientTurnKey,\n       status, input_text AS inputText, failure_code AS failureCode,\n       failure_message AS failureMessage, committed_event_id AS committedEventId,\n       created_at AS createdAt, finished_at AS finishedAt\nFROM interaction_turns\nWHERE instance_id = #{instanceId} AND client_turn_key = #{clientTurnKey}\nLIMIT 1\n"})
    public InteractionTurnEntity findByClientKey(@Param(value="instanceId") Long var1, @Param(value="clientTurnKey") String var2);

    @Update(value={"UPDATE interaction_turns\nSET status = 'committed',\n    committed_event_id = #{committedEventId},\n    finished_at = CURRENT_TIMESTAMP,\n    failure_code = NULL,\n    failure_message = NULL\nWHERE id = #{turnId} AND status = 'processing' AND attempt_token = #{attemptToken}\n"})
    public int markCommitted(@Param(value="turnId") Long var1, @Param(value="committedEventId") Long var2, @Param("attemptToken") String attemptToken);

    @Update(value={"UPDATE interaction_turns\nSET status = 'failed',\n    failure_code = #{failureCode},\n    failure_message = #{failureMessage},\n    finished_at = CURRENT_TIMESTAMP\nWHERE id = #{turnId} AND status = 'processing' AND attempt_token = #{attemptToken}\n"})
    public int markFailed(@Param(value="turnId") Long var1, @Param(value="failureCode") String var2, @Param(value="failureMessage") String var3, @Param("attemptToken") String attemptToken);

    @Update("UPDATE interaction_turns SET status='processing', failure_code=NULL, failure_message=NULL, "
            + "finished_at=NULL, attempt_token=#{attemptToken}, attempt_started_at=CURRENT_TIMESTAMP "
            + "WHERE id=#{turnId} AND (status='failed' OR (status='processing' AND "
            + "(attempt_started_at IS NULL OR TIMESTAMPDIFF(SECOND,attempt_started_at,CURRENT_TIMESTAMP) >= #{leaseSeconds})))")
    int claimRetry(@Param("turnId") Long turnId, @Param("attemptToken") String attemptToken,
                   @Param("leaseSeconds") int leaseSeconds);
}