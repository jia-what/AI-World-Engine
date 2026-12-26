package com.aiworldengine.modules.admin.infrastructure;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** Entries are only ever added and read. */
@Mapper
public interface AdminLogMapper {
    record Entry(long id, String username, String action, String target, String detail, LocalDateTime createdAt) {
    }

    record Counts(int all, int scenario, int map, int question, int notice, int user, int settings) {
    }

    @Insert("""
            INSERT INTO admin_logs(admin_id, action, target, detail)
            VALUES (#{admin}, #{action}, #{target}, #{detail,jdbcType=VARCHAR})
            """)
    void insert(@Param("admin") long admin, @Param("action") String action, @Param("target") String target,
                @Param("detail") String detail);

    String MATCHES = """
             (#{keyword,jdbcType=VARCHAR} IS NULL OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(u.username)) > 0
               OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(l.target)) > 0)
            """;

    @Select("""
            SELECT l.id, u.username, l.action, l.target, l.detail, l.created_at
            FROM admin_logs l JOIN users u ON u.id = l.admin_id
            WHERE (#{group,jdbcType=VARCHAR} IS NULL OR l.action LIKE CONCAT(#{group,jdbcType=VARCHAR}, '.%')) AND
            """ + MATCHES + "ORDER BY l.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Entry> list(@Param("group") String group, @Param("keyword") String keyword, @Param("limit") int limit,
                     @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) AS every_one, COUNT(CASE WHEN l.action LIKE 'scenario.%' THEN 1 END) AS scenario,
                   COUNT(CASE WHEN l.action LIKE 'map.%' THEN 1 END) AS map,
                   COUNT(CASE WHEN l.action LIKE 'question.%' THEN 1 END) AS question,
                   COUNT(CASE WHEN l.action LIKE 'notice.%' THEN 1 END) AS notice,
                   COUNT(CASE WHEN l.action LIKE 'user.%' THEN 1 END) AS user_actions,
                   COUNT(CASE WHEN l.action LIKE 'settings.%' THEN 1 END) AS settings
            FROM admin_logs l JOIN users u ON u.id = l.admin_id WHERE
            """ + MATCHES)
    Counts count(@Param("keyword") String keyword);
}
