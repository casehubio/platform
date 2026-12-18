package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.api.expression.SecretNotFoundException;

import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Singleton;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Singleton
@Alternative
@Priority(1)
public class CountingSecretManager implements SecretManager {

    private final AtomicInteger counter = new AtomicInteger();

    @Override
    public Map<String, Object> secret(String secretName) {
        counter.incrementAndGet();
        if ("openai".equals(secretName)) {
            return Map.of("apiKey", "sk-test-cached", "orgId", "org-test");
        }
        throw new SecretNotFoundException(secretName);
    }

    public int callCount() {
        return counter.get();
    }

    public void reset() {
        counter.set(0);
    }
}
