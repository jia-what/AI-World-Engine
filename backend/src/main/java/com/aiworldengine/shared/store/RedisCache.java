package com.aiworldengine.shared.store;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Copies as JSON in Redis. When Redis cannot be reached, the database answers instead. */
@Component
@ConditionalOnProperty(name = "app.store", havingValue = "redis")
class RedisCache implements ReadCache {
    private static final Logger log = LoggerFactory.getLogger(RedisCache.class);
    private static final String PREFIX = RedisStore.PREFIX + "cache:";
    /**
     * Takes the place of a dropped copy for a moment. Somebody who read the old data just before the change could
     * otherwise put it back afterwards, and it would stay for the whole life of a copy.
     */
    private static final String CHANGED = "";
    private static final Duration PAUSE = Duration.ofSeconds(5);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    RedisCache(StringRedisTemplate redis, ObjectMapper json) {
        this.redis = redis;
        this.json = json;
    }

    @Override
    public <T> T get(String key, Duration life, TypeReference<T> type, Supplier<T> load) {
        String kept;
        try {
            kept = redis.opsForValue().get(PREFIX + key);
        } catch (DataAccessException unavailable) {
            log.warn("Reading {} without Redis: {}", key, unavailable.getMessage());
            return load.get();
        }
        if (kept != null && !kept.equals(CHANGED)) {
            try {
                return json.readValue(kept, type);
            } catch (JsonProcessingException outdated) {
                // Written by another version of the program
                log.warn("The copy of {} cannot be read", key);
                return load.get();
            }
        }
        T fresh = load.get();
        if (kept == null && fresh != null) {
            try {
                redis.opsForValue().setIfAbsent(PREFIX + key, json.writeValueAsString(fresh), life);
            } catch (DataAccessException | JsonProcessingException ex) {
                log.warn("No copy of {}: {}", key, ex.getMessage());
            }
        }
        return fresh;
    }

    @Override
    public void drop(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            mark(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                mark(key);
            }
        });
    }

    private void mark(String key) {
        try {
            redis.opsForValue().set(PREFIX + key, CHANGED, PAUSE);
        } catch (DataAccessException unavailable) {
            log.warn("The copy of {} could not be dropped: {}", key, unavailable.getMessage());
        }
    }
}
