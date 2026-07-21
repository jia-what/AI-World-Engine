package com.aiworldengine.modules.user.infrastructure;

import com.aiworldengine.modules.user.domain.User;
import com.aiworldengine.modules.user.domain.port.UserRepository;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MyBatisUserRepository
implements UserRepository {
    private final UserMapper userMapper;

    public MyBatisUserRepository(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(this.userMapper.findByUsername(username));
    }

    @Override
    public boolean existsByUsername(String username) {
        return this.userMapper.countByUsername(username) > 0;
    }

    @Override
    public User save(User user) {
        this.userMapper.insert(user);
        return user;
    }
}

