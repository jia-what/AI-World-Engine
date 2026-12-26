package com.aiworldengine.modules.user.infrastructure;

import com.aiworldengine.modules.user.domain.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {
    @Select(value={"SELECT id, username, email, password_hash AS passwordHash, role, status, stamp, token_version AS tokenVersion\nFROM users\nWHERE username = #{username}\nLIMIT 1\n"})
    public User findByUsername(String var1);

    @Select(value={"SELECT COUNT(1) FROM users WHERE username = #{username}"})
    public int countByUsername(String var1);

    @Insert(value={"INSERT INTO users(username, email, password_hash, role, status)\nVALUES(#{username}, #{email}, #{passwordHash}, #{role}, #{status})\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(User var1);

    @Select("SELECT id, username, email, role, created_at, stamp, daily_turns, daily_reviews, toured, start_level FROM users WHERE id = #{id}")
    Profile findProfile(Long id);

    @Update("""
            UPDATE users SET stamp = #{stamp}, daily_turns = #{dailyTurns}, daily_reviews = #{dailyReviews}
            WHERE id = #{id}
            """)
    int updateProfile(@Param("id") Long id, @Param("stamp") String stamp, @Param("dailyTurns") int dailyTurns,
                      @Param("dailyReviews") int dailyReviews);

    @Update("UPDATE users SET daily_turns = #{turns}, daily_reviews = #{reviews} WHERE id = #{id}")
    int setGoals(@Param("id") Long id, @Param("turns") int turns, @Param("reviews") int reviews);

    /** Skipping the introduction keeps an earlier choice. */
    @Update("UPDATE users SET toured = TRUE, start_level = COALESCE(#{level,jdbcType=VARCHAR}, start_level) WHERE id = #{id}")
    void finishTour(@Param("id") Long id, @Param("level") String level);

    @Select("SELECT id FROM users WHERE email = #{email}")
    Long findIdByEmail(String email);

    @Update("UPDATE users SET email = #{email} WHERE id = #{id}")
    int setEmail(@Param("id") Long id, @Param("email") String email);

    /** Keeps the row locked, so that two changes at once cannot both use the old password. */
    @Select("SELECT password_hash, token_version FROM users WHERE id = #{id} FOR UPDATE")
    Credentials lockCredentials(Long id);

    @Update("UPDATE users SET password_hash = #{hash}, token_version = #{version} WHERE id = #{id}")
    int setPassword(@Param("id") Long id, @Param("hash") String hash, @Param("version") int version);

    @Select("SELECT status, token_version FROM users WHERE id = #{id}")
    Access findAccess(Long id);

    @Select("SELECT username FROM users WHERE id = #{id}")
    String findUsername(Long id);

    @Select("SELECT status FROM users WHERE id = #{id}")
    String findStatus(Long id);

    @Update("UPDATE users SET status = #{status} WHERE id = #{id}")
    int setStatus(@Param("id") Long id, @Param("status") String status);

    @Select("SELECT COUNT(*) FROM users WHERE id = #{id} AND role = 'admin' AND status = 'active'")
    int countActiveAdmin(Long id);

    String NAMED = " (#{keyword,jdbcType=VARCHAR} IS NULL OR LOCATE(LOWER(#{keyword,jdbcType=VARCHAR}), LOWER(u.username)) > 0) ";

    /** The last day of study is the last one with a conversation, a review or a correction. */
    @Select("""
            SELECT u.id, u.username, u.role, u.status, u.created_at, u.stamp,
                   (SELECT COUNT(*) FROM learning_instances i WHERE i.user_id = u.id) AS practices,
                   NULLIF(GREATEST(
                     COALESCE((SELECT CAST(MAX(t.created_at) AS DATE) FROM interaction_turns t
                               WHERE t.user_id = u.id AND t.status = 'committed'), DATE '1970-01-01'),
                     COALESCE((SELECT MAX(r.review_date) FROM review_logs r WHERE r.user_id = u.id), DATE '1970-01-01'),
                     COALESCE((SELECT CAST(MAX(c.created_at) AS DATE) FROM sentence_corrections c
                               WHERE c.user_id = u.id), DATE '1970-01-01')), DATE '1970-01-01') AS last_study
            FROM users u
            WHERE (#{filter,jdbcType=VARCHAR} IS NULL OR #{filter,jdbcType=VARCHAR} IN (u.role, u.status)) AND
            """ + NAMED + "ORDER BY u.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<AccountSummary> listAccounts(@Param("filter") String filter, @Param("keyword") String keyword,
                                      @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            SELECT COUNT(*) AS every_one, COUNT(CASE WHEN u.role = 'learner' THEN 1 END) AS learners,
                   COUNT(CASE WHEN u.role = 'admin' THEN 1 END) AS admins,
                   COUNT(CASE WHEN u.status = 'disabled' THEN 1 END) AS disabled
            FROM users u WHERE
            """ + NAMED)
    AccountCounts countAccounts(@Param("keyword") String keyword);

    record Profile(Long userId, String username, String email, String role, LocalDateTime createdAt, String stamp,
                   int dailyTurns, int dailyReviews, boolean toured, String startLevel) {
    }

    record Credentials(String passwordHash, int tokenVersion) {
    }

    record Access(String status, int tokenVersion) {
    }

    record AccountSummary(Long userId, String username, String role, String status, LocalDateTime createdAt, String stamp,
                          int practices, LocalDate lastStudy) {
    }

    record AccountCounts(int all, int learner, int admin, int disabled) {
    }
}

