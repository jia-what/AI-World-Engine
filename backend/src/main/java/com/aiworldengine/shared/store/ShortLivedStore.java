package com.aiworldengine.shared.store;

import java.time.Duration;

/**
 * Small values that nobody misses after a few minutes: picture codes, mail codes, failed sign-ins.
 * Every operation is atomic. {@code app.store} decides whether they are kept in this process or in Redis.
 */
public interface ShortLivedStore {
    void put(String key, String value, Duration life);

    /** @return null when there is none, or when its time is over */
    String get(String key);

    /** Removes what it returns, so a code can be used only once. */
    String take(String key);

    void remove(String key);

    /** Counts up from 1. The time starts with the first count and is not extended by the next ones. */
    long count(String key, Duration life);

    /** @return zero when there is no such key */
    Duration left(String key);
}
