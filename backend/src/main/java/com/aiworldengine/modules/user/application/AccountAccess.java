package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.store.ReadCache;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Whether an account may be used and which tokens it accepts. Every request asks for it. */
@Component
public class AccountAccess {
    /** Short, because it also bounds how long a disabled account could go on if Redis failed at that very moment. */
    private static final Duration LIFE = Duration.ofMinutes(1);
    private static final TypeReference<UserMapper.Access> TYPE = new TypeReference<>() {
    };
    private final UserMapper users;
    private final ReadCache cache;

    public AccountAccess(UserMapper users, ReadCache cache) {
        this.users = users;
        this.cache = cache;
    }

    /** @return null when there is no such account */
    public UserMapper.Access of(long user) {
        return cache.get(key(user), LIFE, TYPE, () -> users.findAccess(user));
    }

    /** After a new password or a new status */
    public void changed(long user) {
        cache.drop(key(user));
    }

    private static String key(long user) {
        return "access:" + user;
    }
}
