package com.aiworldengine.modules.correction.infrastructure;

import com.aiworldengine.modules.correction.application.SentenceCorrectionService;
import com.aiworldengine.modules.correction.domain.SentenceCorrection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SentenceCorrectionMapper {
    @Select("""
            SELECT id, original_text, corrected_text, explanation, error_type, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId} AND client_request_id = #{requestId}
            """)
    SentenceCorrection findByRequest(@Param("userId") Long userId, @Param("requestId") String requestId);

    @Select("""
            SELECT id, original_text, corrected_text, explanation, error_type, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId} AND id = #{id}
            """)
    SentenceCorrection findById(@Param("userId") Long userId, @Param("id") Long id);

    @Insert("""
            INSERT INTO sentence_corrections
                (user_id, client_request_id, original_text, corrected_text, explanation, error_type, source)
            VALUES (#{userId}, #{requestId}, #{originalText}, #{draft.correctedText}, #{draft.explanation},
                #{draft.errorType,jdbcType=VARCHAR}, #{draft.source})
            """)
    void insert(
            @Param("userId") Long userId,
            @Param("requestId") String requestId,
            @Param("originalText") String originalText,
            @Param("draft") SentenceCorrectionService.Draft draft
    );

    @Select("""
            SELECT id, original_text, corrected_text, explanation, error_type, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId} AND (#{type,jdbcType=VARCHAR} IS NULL OR error_type = #{type,jdbcType=VARCHAR})
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<SentenceCorrection> list(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("limit") int limit,
            @Param("offset") long offset
    );

    @Select("""
            SELECT COUNT(*) FROM sentence_corrections
            WHERE user_id = #{userId} AND (#{type,jdbcType=VARCHAR} IS NULL OR error_type = #{type,jdbcType=VARCHAR})
            """)
    int count(@Param("userId") Long userId, @Param("type") String type);

    @Delete("DELETE FROM sentence_corrections WHERE user_id = #{userId} AND id = #{id}")
    int delete(@Param("userId") Long userId, @Param("id") Long id);

    record TypeCount(String type, int total) {
    }

    @Select("""
            SELECT error_type, COUNT(*) AS total FROM sentence_corrections
            WHERE user_id = #{userId} AND error_type IS NOT NULL GROUP BY error_type ORDER BY total DESC, error_type
            """)
    List<TypeCount> types(Long userId);
}
