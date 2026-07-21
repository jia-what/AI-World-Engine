package com.aiworldengine.modules.user.infrastructure;

import com.aiworldengine.modules.user.domain.User;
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
}

