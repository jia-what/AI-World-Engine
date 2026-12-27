package com.aiworldengine.shared.store;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Keeps the values in this process. They are gone after a restart, and a second server would not see them. */
@Component
@ConditionalOnProperty(name = "app.store", havingValue = "memory", matchIfMissing = true)
public class MemoryStore implements ShortLivedStore {
    private static final Duration SWEEP = Duration.ofMinutes(1);
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final Clock clock;
    private volatile Instant nextSweep = Instant.MIN;

    private record Entry(String value, Instant until) {
    }

    public MemoryStore() {
        this(Clock.systemUTC());
    }

    MemoryStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void put(String key, String value, Duration life) {
        sweep();
        entries.put(key, new Entry(value, clock.instant().plus(life)));
    }

    @Override
    public String get(String key) {
        return valueOf(entries.get(key));
    }

    @Override
    public String take(String key) {
        return valueOf(entries.remove(key));
    }

    @Override
    public void remove(String key) {
        entries.remove(key);
    }

    @Override
    public long count(String key, Duration life) {
        sweep();
        Entry counted = entries.compute(key, (same, old) -> valueOf(old) == null
                ? new Entry("1", clock.instant().plus(life))
                : new Entry(String.valueOf(Long.parseLong(old.value()) + 1), old.until()));
        return Long.parseLong(counted.value());
    }

    @Override
    public Duration left(String key) {
        Entry entry = entries.get(key);
        return valueOf(entry) == null ? Duration.ZERO : Duration.between(clock.instant(), entry.until());
    }

    private String valueOf(Entry entry) {
        return entry == null || !clock.instant().isBefore(entry.until()) ? null : entry.value();
    }

    private void sweep() {
        Instant now = clock.instant();
        if (now.isBefore(nextSweep)) {
            return;
        }
        nextSweep = now.plus(SWEEP);
        entries.values().removeIf(entry -> valueOf(entry) == null);
    }
}
