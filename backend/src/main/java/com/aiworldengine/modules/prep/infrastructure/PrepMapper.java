package com.aiworldengine.modules.prep.infrastructure;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PrepMapper {
    /** @param ownerId the learner who has it to themselves, or null */
    record Scenario(Long id, String title, String goal, String publishStatus, Long ownerId) {
    }

    record StoredItem(String kind, String content, String meaning, String note, boolean saved, String band) {
    }

    @Select("""
            SELECT s.id, s.title, v.communication_goal AS goal, s.publish_status, s.owner_id
            FROM scenarios s JOIN scenario_versions v ON v.id = s.current_version_id
            WHERE s.id = #{id}
            """)
    Scenario scenario(long id);

    @Select("SELECT id FROM scenarios WHERE id = #{id} FOR UPDATE")
    Long lockScenario(long id);

    @Select("SELECT revision FROM scenario_preps WHERE scenario_id = #{id}")
    Integer revision(long id);

    /** Also tells whether the learner already has each word in the word list. */
    @Select("""
            SELECT i.kind, i.content, i.meaning, i.note,
                   (i.kind = 'word' AND EXISTS(SELECT 1 FROM vocabulary_words w
                       WHERE w.user_id = #{user} AND LOWER(w.word) = LOWER(i.content))) AS saved, i.band
            FROM scenario_prep_items i WHERE i.scenario_id = #{id} ORDER BY i.position
            """)
    List<StoredItem> items(@Param("id") long id, @Param("user") long user);

    @Insert("""
            INSERT INTO scenario_preps(scenario_id, revision) VALUES (#{id}, #{revision})
            ON DUPLICATE KEY UPDATE revision = #{revision}
            """)
    void saveRevision(@Param("id") long id, @Param("revision") int revision);

    @Delete("DELETE FROM scenario_prep_items WHERE scenario_id = #{id}")
    void clearItems(long id);

    @Insert("""
            INSERT INTO scenario_prep_items(scenario_id, position, kind, content, meaning, note, band)
            VALUES (#{id}, #{position}, #{kind}, #{content}, #{meaning,jdbcType=VARCHAR}, #{note,jdbcType=VARCHAR},
                #{band,jdbcType=VARCHAR})
            """)
    void addItem(@Param("id") long id, @Param("position") int position, @Param("kind") String kind,
                 @Param("content") String content, @Param("meaning") String meaning, @Param("note") String note,
                 @Param("band") String band);
}
