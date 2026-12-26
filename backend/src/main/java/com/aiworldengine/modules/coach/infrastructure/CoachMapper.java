package com.aiworldengine.modules.coach.infrastructure;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CoachMapper {
    record StoredHint(String taskLabel, String hintText, String exampleText, boolean exampleShown) {
    }

    record StoredComment(String requestId, Long id, String originalText, String correctedText, String explanation,
                         String errorType, String source, boolean inReview) {
    }

    @Select("""
            SELECT task_label, hint_text, example_text, example_shown FROM interaction_hints
            WHERE instance_id = #{instance} AND state_version = #{version}
            """)
    StoredHint hint(@Param("instance") long instance, @Param("version") int version);

    /** The first hint for a state wins, so a double click never counts twice. */
    @Insert("""
            INSERT INTO interaction_hints(instance_id, state_version, task_label, hint_text, example_text, source)
            VALUES (#{instance}, #{version}, #{hint.taskLabel}, #{hint.hintText},
                    #{hint.exampleText,jdbcType=VARCHAR}, #{source})
            ON DUPLICATE KEY UPDATE state_version = #{version}
            """)
    void saveHint(@Param("instance") long instance, @Param("version") int version,
                  @Param("hint") StoredHint hint, @Param("source") String source);

    @Update("UPDATE interaction_hints SET example_shown = TRUE WHERE instance_id = #{instance} AND state_version = #{version}")
    void showExample(@Param("instance") long instance, @Param("version") int version);

    @Select("SELECT COUNT(*) FROM interaction_hints WHERE instance_id = #{instance}")
    int countHints(long instance);

    @Select("""
            <script>
            SELECT c.client_request_id AS request_id, c.id, c.original_text, c.corrected_text, c.explanation, c.error_type, c.source,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = c.user_id
                       AND r.item_type = 'correction' AND r.item_id = c.id) AS in_review
            FROM sentence_corrections c
            WHERE c.user_id = #{user} AND c.client_request_id IN
            <foreach collection="requests" item="request" open="(" separator="," close=")">#{request}</foreach>
            </script>
            """)
    List<StoredComment> comments(@Param("user") long user, @Param("requests") List<String> requests);
}
