package com.aiworldengine.modules.user.infrastructure;

import com.aiworldengine.modules.user.domain.User;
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
    @Select(value={"SELECT id, username, email, password_hash AS passwordHash, role, status\nFROM users\nWHERE username = #{username}\nLIMIT 1\n"})
    public User findByUsername(String var1);

    @Select(value={"SELECT COUNT(1) FROM users WHERE username = #{username}"})
    public int countByUsername(String var1);

    @Insert(value={"INSERT INTO users(username, email, password_hash, role, status)\nVALUES(#{username}, #{email}, #{passwordHash}, #{role}, #{status})\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(User var1);

    @Select("SELECT id, username, email, role, created_at FROM users WHERE id = #{id}")
    Profile findProfile(Long id);

    @Update("UPDATE users SET email = #{email,jdbcType=VARCHAR} WHERE id = #{id}")
    int updateEmail(@Param("id") Long id, @Param("email") String email);

    @Select("SELECT status FROM users WHERE id = #{id}")
    String findStatus(Long id);

    @Update("UPDATE users SET status = #{status} WHERE id = #{id}")
    int setStatus(@Param("id") Long id, @Param("status") String status);

    @Select("SELECT COUNT(*) FROM users WHERE id = #{id} AND role = 'admin' AND status = 'active'")
    int countActiveAdmin(Long id);

    @Select("""
            SELECT id, username, role, status, created_at
            FROM users ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<AccountSummary> listAccounts(@Param("limit") int limit, @Param("offset") long offset);

    record Profile(Long userId, String username, String email, String role, LocalDateTime createdAt) {
    }

    record AccountSummary(Long userId, String username, String role, String status, LocalDateTime createdAt) {
    }
}

