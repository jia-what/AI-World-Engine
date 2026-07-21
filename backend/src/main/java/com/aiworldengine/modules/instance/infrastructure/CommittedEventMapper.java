package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CommittedEventMapper {
    @Insert(value={"INSERT INTO committed_events(\n  instance_id, turn_id, sequence_no, event_type, input_text,\n  presentation_text, accepted_effects_json, state_version_after)\nVALUES(\n  #{instanceId}, #{turnId}, #{sequenceNo}, #{eventType}, #{inputText},\n  #{presentationText}, CAST(#{acceptedEffectsJson} AS JSON), #{stateVersionAfter})\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(CommittedEventEntity var1);

    @Select(value={"SELECT id, instance_id AS instanceId, turn_id AS turnId, sequence_no AS sequenceNo,\n       event_type AS eventType, input_text AS inputText,\n       presentation_text AS presentationText,\n       CAST(accepted_effects_json AS CHAR) AS acceptedEffectsJson,\n       state_version_after AS stateVersionAfter, created_at AS createdAt\nFROM committed_events\nWHERE instance_id = #{instanceId}\nORDER BY sequence_no ASC\nLIMIT #{limit}\n"})
    public List<CommittedEventEntity> listByInstance(@Param(value="instanceId") Long var1, @Param(value="limit") int var2);

    @Select(value={"SELECT COALESCE(MAX(sequence_no), -1)\nFROM committed_events\nWHERE instance_id = #{instanceId}\n"})
    public int maxSequenceNo(Long var1);

    @Select(value={"SELECT id, instance_id AS instanceId, turn_id AS turnId, sequence_no AS sequenceNo,\n       event_type AS eventType, input_text AS inputText,\n       presentation_text AS presentationText,\n       CAST(accepted_effects_json AS CHAR) AS acceptedEffectsJson,\n       state_version_after AS stateVersionAfter, created_at AS createdAt\nFROM committed_events\nWHERE id = #{id}\nLIMIT 1\n"})
    public CommittedEventEntity findById(Long var1);
}

