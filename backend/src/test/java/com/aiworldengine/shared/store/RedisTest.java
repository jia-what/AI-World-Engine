package com.aiworldengine.shared.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Against a real server: TEST_REDIS=host:port, without a password. Every run uses keys of its own. */
@EnabledIfEnvironmentVariable(named = "TEST_REDIS", matches = "[a-zA-Z0-9.\\-]+:[0-9]+")
class RedisTest {
    private static final Duration MINUTE = Duration.ofMinutes(1);
    private static final TypeReference<List<String>> WORDS = new TypeReference<>() {
    };
    private final String run = "test-" + UUID.randomUUID() + ":";
    private LettuceConnectionFactory connections;
    private StringRedisTemplate redis;
    private RedisStore store;
    private RedisCache cache;

    @BeforeEach
    void connect() {
        String[] server = System.getenv("TEST_REDIS").split(":");
        connections = new LettuceConnectionFactory(new RedisStandaloneConfiguration(server[0], Integer.parseInt(server[1])));
        connections.afterPropertiesSet();
        connections.start();
        redis = new StringRedisTemplate(connections);
        store = new RedisStore(redis);
        cache = new RedisCache(redis, new ObjectMapper());
    }

    @AfterEach
    void close() {
        connections.destroy();
    }

    @Test
    void aValueCanBeTakenOnceAndOnlyInTime() throws Exception {
        store.put(run + "code", "1234", MINUTE);
        assertEquals("1234", store.get(run + "code"));
        assertEquals("1234", store.take(run + "code"));
        assertNull(store.take(run + "code"));

        store.put(run + "code", "5678", Duration.ofMillis(200));
        Thread.sleep(400);
        assertNull(store.get(run + "code"));
        assertEquals(Duration.ZERO, store.left(run + "code"));
    }

    @Test
    void countingKeepsTheEndOfTheFirstCountAndLosesNone() throws Exception {
        assertEquals(1, store.count(run + "wrong", Duration.ofMillis(700)));
        Thread.sleep(300);
        assertEquals(2, store.count(run + "wrong", MINUTE));
        assertTrue(store.left(run + "wrong").toMillis() <= 400);
        Thread.sleep(600);
        assertEquals(1, store.count(run + "wrong", MINUTE));

        IntStream.range(0, 99).parallel().forEach(i -> store.count(run + "wrong", MINUTE));
        assertEquals(101, store.count(run + "wrong", MINUTE));
        store.remove(run + "wrong");
    }

    @Test
    void theDatabaseIsAskedOnceUntilTheDataChanges() {
        var asked = new AtomicInteger();
        String key = run + "list";
        for (int i = 0; i < 3; i++) {
            assertEquals(List.of("旧"), cache.get(key, MINUTE, WORDS, () -> List.of(asked.incrementAndGet() == 1 ? "旧" : "?")));
        }
        assertEquals(1, asked.get());

        cache.drop(key);
        assertEquals(List.of("新"), cache.get(key, MINUTE, WORDS, () -> List.of("新")));
        assertNull(cache.get(run + "nobody", MINUTE, WORDS, () -> null));
    }

    @Test
    void whoReadBeforeAChangeCannotPutTheOldDataBack() {
        String key = run + "late";
        assertEquals(List.of("旧"), cache.get(key, MINUTE, WORDS, () -> {
            // The change comes between reading the database and keeping the copy.
            cache.drop(key);
            return List.of("旧");
        }));
        assertEquals(List.of("新"), cache.get(key, MINUTE, WORDS, () -> List.of("新")));
    }

    @Test
    void aChangeCountsWithItsCommit() {
        String key = run + "commit";
        cache.get(key, MINUTE, WORDS, () -> List.of("旧"));
        TransactionSynchronizationManager.initSynchronization();
        try {
            cache.drop(key);
            assertEquals(List.of("旧"), cache.get(key, MINUTE, WORDS, () -> List.of("新")));
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertEquals(List.of("新"), cache.get(key, MINUTE, WORDS, () -> List.of("新")));
    }
}
