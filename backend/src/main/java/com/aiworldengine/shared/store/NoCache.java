package com.aiworldengine.shared.store;

import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Without Redis everything is read from the database, as it always was. */
@Component
@ConditionalOnProperty(name = "app.store", havingValue = "memory", matchIfMissing = true)
class NoCache implements ReadCache {
    @Override
    public <T> T get(String key, Duration life, TypeReference<T> type, Supplier<T> load) {
        return load.get();
    }

    @Override
    public void drop(String key) {
    }
}
