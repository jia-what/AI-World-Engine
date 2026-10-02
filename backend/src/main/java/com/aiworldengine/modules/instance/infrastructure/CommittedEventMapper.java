package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.CommittedEventEntity;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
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

    String COLUMNS = "id, instance_id AS instanceId, turn_id AS turnId, sequence_no AS sequenceNo, "
            + "event_type AS eventType, input_text AS inputText, presentation_text AS presentationText, "
            + "CAST(accepted_effects_json AS CHAR) AS acceptedEffectsJson, "
            + "state_version_after AS stateVersionAfter, created_at AS createdAt";

    @Select("SELECT " + COLUMNS + " FROM committed_events WHERE instance_id = #{instanceId} "
            + "AND (#{beforeSequenceNo} IS NULL OR sequence_no < #{beforeSequenceNo}) "
            + "ORDER BY sequence_no DESC LIMIT #{limit}")
    List<CommittedEventEntity> listBeforeDescending(@Param("instanceId") Long instanceId,
            @Param("beforeSequenceNo") Integer beforeSequenceNo, @Param("limit") int limit);

    default EventPage historyPage(Long instanceId, Integer beforeSequenceNo, int limit) {
        List<CommittedEventEntity> rows = listBeforeDescending(instanceId, beforeSequenceNo, limit + 1);
        boolean hasMore = rows.size() > limit;
        List<CommittedEventEntity> items = new ArrayList<>(rows.subList(0, Math.min(rows.size(), limit)));
        Collections.reverse(items);
        return new EventPage(items, hasMore, hasMore ? items.get(0).getSequenceNo() : null);
    }

    record EventPage(List<CommittedEventEntity> items, boolean hasMore, Integer nextBeforeSequenceNo) {}

    @Select("SELECT " + COLUMNS + " FROM (SELECT * FROM committed_events WHERE instance_id = #{instanceId} "
            + "AND event_type IN ('OPENING', 'TURN_COMMITTED') ORDER BY sequence_no DESC LIMIT #{limit}) recent "
            + "ORDER BY sequence_no ASC")
    List<CommittedEventEntity> recentDialogue(@Param("instanceId") Long instanceId, @Param("limit") int limit);

    @Select("SELECT " + COLUMNS + " FROM committed_events WHERE instance_id = #{instanceId} "
            + "AND event_type IN ('OPENING', 'TURN_COMMITTED') ORDER BY sequence_no ASC")
    List<CommittedEventEntity> allDialogue(Long instanceId);

    @Select("SELECT CAST(accepted_effects_json AS CHAR) FROM committed_events "
            + "WHERE instance_id = #{instanceId} AND event_type = 'TURN_COMMITTED' ORDER BY sequence_no ASC")
    List<String> allTurnEffects(Long instanceId);

    @Select(value={"SELECT COALESCE(MAX(sequence_no), -1)\nFROM committed_events\nWHERE instance_id = #{instanceId}\n"})
    public int maxSequenceNo(Long var1);

    @Select(value={"SELECT id, instance_id AS instanceId, turn_id AS turnId, sequence_no AS sequenceNo,\n       event_type AS eventType, input_text AS inputText,\n       presentation_text AS presentationText,\n       CAST(accepted_effects_json AS CHAR) AS acceptedEffectsJson,\n       state_version_after AS stateVersionAfter, created_at AS createdAt\nFROM committed_events\nWHERE id = #{id}\nLIMIT 1\n"})
    public CommittedEventEntity findById(Long var1);
}

