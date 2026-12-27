package com.aiworldengine.shared.store;

import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Duration;
import java.util.function.Supplier;

/** Copies of what is read often and seldom changes. The database stays the truth: without a copy it is asked. */
public interface ReadCache {
    /** @param load asks the database; null is passed on and not kept */
    <T> T get(String key, Duration life, TypeReference<T> type, Supplier<T> load);

    /** To be called by whoever changes the data. Inside a transaction it takes effect with the commit. */
    void drop(String key);
}
