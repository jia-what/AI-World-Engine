package com.aiworldengine.modules.correction.infrastructure;

import com.aiworldengine.modules.correction.domain.SentenceCorrection;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SentenceCorrectionMapper {
    @Select("""
            SELECT id, original_text, corrected_text, explanation, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId} AND client_request_id = #{requestId}
            """)
    SentenceCorrection findByRequest(@Param("userId") Long userId, @Param("requestId") String requestId);

    @Select("""
            SELECT id, original_text, corrected_text, explanation, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId} AND id = #{id}
            """)
    SentenceCorrection findById(@Param("userId") Long userId, @Param("id") Long id);

    @Insert("""
            INSERT INTO sentence_corrections
                (user_id, client_request_id, original_text, corrected_text, explanation, source)
            VALUES (#{userId}, #{requestId}, #{originalText}, #{correctedText}, #{explanation}, #{source})
            """)
    void insert(
            @Param("userId") Long userId,
            @Param("requestId") String requestId,
            @Param("originalText") String originalText,
            @Param("correctedText") String correctedText,
            @Param("explanation") String explanation,
            @Param("source") String source
    );

    @Select("""
            SELECT id, original_text, corrected_text, explanation, source, created_at,
                   EXISTS(SELECT 1 FROM review_cards r WHERE r.user_id = sentence_corrections.user_id
                       AND r.item_type = 'correction' AND r.item_id = sentence_corrections.id) AS in_review
            FROM sentence_corrections
            WHERE user_id = #{userId}
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<SentenceCorrection> list(
            @Param("userId") Long userId,
            @Param("limit") int limit,
            @Param("offset") long offset
    );

    @Select("SELECT COUNT(*) FROM sentence_corrections WHERE user_id = #{userId}")
    int count(Long userId);
}
