package com.aiworldengine.shared.store;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MemoryStoreTest {
    private static final Duration MINUTE = Duration.ofMinutes(1);
    private Instant now = Instant.parse("2027-01-03T08:00:00Z");
    private final MemoryStore store = new MemoryStore(new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    });

    @Test
    void aValueCanBeTakenOnceAndOnlyInTime() {
        store.put("code", "1234", MINUTE);
        assertEquals("1234", store.get("code"));
        assertEquals("1234", store.take("code"));
        assertNull(store.take("code"));

        store.put("code", "5678", MINUTE);
        now = now.plus(MINUTE);
        assertNull(store.get("code"));
        assertNull(store.take("code"));
        assertEquals(Duration.ZERO, store.left("code"));
    }

    @Test
    void countingStartsAgainAfterTheTimeOfTheFirstCount() {
        assertEquals(1, store.count("wrong", MINUTE));
        now = now.plusSeconds(40);
        assertEquals(2, store.count("wrong", MINUTE));
        assertEquals(Duration.ofSeconds(20), store.left("wrong"));
        now = now.plusSeconds(20);
        assertEquals(1, store.count("wrong", MINUTE));
    }
}
