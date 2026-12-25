package com.aiworldengine.modules.vocabulary.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface VocabularyMapper {
    record Word(Long id, String word, String meaning, String example, int reviewCount, LocalDate dueDate) {
    }

    @Select("""
            SELECT w.id, w.word, w.meaning, w.example, COALESCE(c.review_count, 0) AS review_count, c.due_date
            FROM vocabulary_words w
            LEFT JOIN review_cards c ON c.user_id = w.user_id AND c.item_type = 'word' AND c.item_id = w.id
            WHERE w.user_id = #{user}
              AND (#{keyword} = '' OR INSTR(LOWER(w.word), LOWER(#{keyword})) > 0 OR INSTR(w.meaning, #{keyword}) > 0)
            ORDER BY w.id DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<Word> list(@Param("user") long user, @Param("keyword") String keyword,
                    @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT id FROM vocabulary_words WHERE user_id = #{user} AND LOWER(word) = LOWER(#{word})")
    Long findId(@Param("user") long user, @Param("word") String word);

    @Insert("""
            INSERT INTO vocabulary_words(user_id, word, meaning, example)
            VALUES (#{user}, #{word}, #{meaning}, #{example,jdbcType=VARCHAR})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Map<String, Object> row);

    @Update("""
            UPDATE vocabulary_words SET word = #{word}, meaning = #{meaning}, example = #{example,jdbcType=VARCHAR}
            WHERE id = #{id} AND user_id = #{user}
            """)
    int update(@Param("user") long user, @Param("id") long id, @Param("word") String word,
               @Param("meaning") String meaning, @Param("example") String example);

    @Delete("DELETE FROM vocabulary_words WHERE id = #{id} AND user_id = #{user}")
    int delete(@Param("user") long user, @Param("id") long id);
}
