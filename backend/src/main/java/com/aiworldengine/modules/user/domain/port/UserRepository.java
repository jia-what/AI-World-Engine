package com.aiworldengine.modules.user.domain.port;

import com.aiworldengine.modules.user.domain.User;
import java.util.Optional;

public interface UserRepository {
    public Optional<User> findByUsername(String var1);

    public boolean existsByUsername(String var1);

    public User save(User var1);
}

