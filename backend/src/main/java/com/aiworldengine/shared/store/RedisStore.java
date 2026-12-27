package com.aiworldengine.shared.store;

import com.aiworldengine.shared.error.BusinessException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/** Keeps the values in Redis, so they survive a restart and every server sees the same ones. */
@Component
@ConditionalOnProperty(name = "app.store", havingValue = "redis")
class RedisStore implements ShortLivedStore {
    static final String PREFIX = "awe:";
    private static final Logger log = LoggerFactory.getLogger(RedisStore.class);
    /** In one step: a counter that lost its end between two commands would lock an account for ever. */
    private static final RedisScript<Long> COUNT = RedisScript.of("""
            local n = redis.call('INCR', KEYS[1])
            if n == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
            return n""", Long.class);
    private final StringRedisTemplate redis;

    RedisStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void put(String key, String value, Duration life) {
        ask(r -> {
            r.opsForValue().set(PREFIX + key, value, life);
            return null;
        });
    }

    @Override
    public String get(String key) {
        return ask(r -> r.opsForValue().get(PREFIX + key));
    }

    @Override
    public String take(String key) {
        return ask(r -> r.opsForValue().getAndDelete(PREFIX + key));
    }

    @Override
    public void remove(String key) {
        ask(r -> r.delete(PREFIX + key));
    }

    @Override
    public long count(String key, Duration life) {
        return ask(r -> r.execute(COUNT, List.of(PREFIX + key), String.valueOf(life.toMillis())));
    }

    @Override
    public Duration left(String key) {
        Long millis = ask(r -> r.getExpire(PREFIX + key, TimeUnit.MILLISECONDS));
        return millis == null || millis < 0 ? Duration.ZERO : Duration.ofMillis(millis);
    }

    /** These values are nowhere else, so without Redis the learner is asked to come back. */
    private <T> T ask(Function<StringRedisTemplate, T> question) {
        try {
            return question.apply(redis);
        } catch (DataAccessException unavailable) {
            log.warn("Redis cannot be used: {}", unavailable.getMessage());
            throw new BusinessException("SERVICE_UNAVAILABLE", "服务暂时不可用，请稍后重试");
        }
    }
}
