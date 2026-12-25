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
            SELECT id, original_text, corrected_text, explanation, source, created_at
            FROM sentence_corrections
            WHERE user_id = #{userId} AND client_request_id = #{requestId}
            """)
    SentenceCorrection findByRequest(@Param("userId") Long userId, @Param("requestId") String requestId);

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
            <script>
            SELECT id, original_text, corrected_text, explanation, source, created_at
            FROM sentence_corrections
            WHERE user_id = #{userId}
            <if test="beforeId != null">AND id &lt; #{beforeId}</if>
            ORDER BY id DESC
            LIMIT #{limit}
            </script>
            """)
    List<SentenceCorrection> list(
            @Param("userId") Long userId,
            @Param("beforeId") Long beforeId,
            @Param("limit") int limit
    );
}
