package com.aiworldengine.modules.notice.infrastructure;

import java.time.LocalDateTime;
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
public interface NoticeMapper {
    /**
     * @param body    the blocks as JSON
     * @param endsAt  null for a notice that stays
     * @param readers accounts that have opened it
     */
    record Stored(long id, String title, String body, boolean pinned, LocalDateTime startsAt, LocalDateTime endsAt,
                  LocalDateTime createdAt, int readers) {
    }

    record Shown(long id, String title, String body, boolean pinned, LocalDateTime startsAt, boolean read) {
    }

    record Counts(int all, int showing, int waiting, int ended) {
    }

    String STATE = """
            CASE WHEN n.starts_at > #{now} THEN 'waiting' WHEN n.ends_at <= #{now} THEN 'ended' ELSE 'showing' END
            """;
    String NAMED = " (#{keyword,jdbcType=VARCHAR} IS NULL OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(n.title)) > 0) ";

    @Select("""
            SELECT n.id, n.title, n.body, n.pinned, n.starts_at, n.ends_at, n.created_at,
                   (SELECT COUNT(*) FROM notice_reads r WHERE r.notice_id = n.id) AS readers
            FROM notices n WHERE (#{state,jdbcType=VARCHAR} IS NULL OR #{state,jdbcType=VARCHAR} =
            """ + STATE + ") AND" + NAMED + "ORDER BY n.pinned DESC, n.starts_at DESC, n.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Stored> list(@Param("state") String state, @Param("keyword") String keyword, @Param("now") LocalDateTime now,
                      @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) AS every_one, COUNT(CASE WHEN state = 'showing' THEN 1 END) AS showing,
                   COUNT(CASE WHEN state = 'waiting' THEN 1 END) AS waiting,
                   COUNT(CASE WHEN state = 'ended' THEN 1 END) AS ended
            FROM (SELECT
            """ + STATE + " AS state FROM notices n WHERE" + NAMED + ") s")
    Counts count(@Param("keyword") String keyword, @Param("now") LocalDateTime now);

    @Select("SELECT title FROM notices WHERE id = #{id} FOR UPDATE")
    String lockTitle(long id);

    @Insert("""
            INSERT INTO notices(title, body, pinned, starts_at, ends_at)
            VALUES (#{title}, #{body}, #{pinned}, #{startsAt}, #{endsAt,jdbcType=TIMESTAMP})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Map<String, Object> row);

    @Update("""
            UPDATE notices SET title = #{title}, body = #{body}, pinned = #{pinned}, starts_at = #{startsAt},
                ends_at = #{endsAt,jdbcType=TIMESTAMP} WHERE id = #{id}
            """)
    void update(Map<String, Object> row);

    @Delete("DELETE FROM notice_reads WHERE notice_id = #{id}")
    void deleteReads(long id);

    @Delete("DELETE FROM notices WHERE id = #{id}")
    void delete(long id);

    @Select("""
            SELECT n.id, n.title, n.body, n.pinned, n.starts_at,
                   EXISTS(SELECT 1 FROM notice_reads r WHERE r.notice_id = n.id AND r.user_id = #{user}) AS seen
            FROM notices n WHERE n.starts_at <= #{now} AND (n.ends_at IS NULL OR n.ends_at > #{now})
            ORDER BY n.pinned DESC, n.starts_at DESC, n.id DESC LIMIT 20
            """)
    List<Shown> showing(@Param("user") long user, @Param("now") LocalDateTime now);

    /** Nothing happens when it was read before or is gone. */
    @Insert("""
            INSERT INTO notice_reads(notice_id, user_id)
            SELECT n.id, #{user} FROM notices n WHERE n.id = #{id}
              AND NOT EXISTS (SELECT 1 FROM notice_reads r WHERE r.notice_id = n.id AND r.user_id = #{user})
            """)
    void read(@Param("user") long user, @Param("id") long id);
}
