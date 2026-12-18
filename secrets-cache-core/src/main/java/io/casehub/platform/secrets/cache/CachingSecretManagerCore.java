package io.casehub.platform.secrets.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.casehub.platform.api.expression.SecretManager;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class CachingSecretManagerCore implements SecretManager {

    private final SecretManager delegate;
    private final Cache<String, Map<String, Object>> cache;

    public CachingSecretManagerCore(SecretManager delegate, int ttlSeconds, int maxSize) {
        this.delegate = Objects.requireNonNull(delegate);
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(ttlSeconds, TimeUnit.SECONDS)
                .maximumSize(maxSize)
                .build();
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return cache.get(secretName, delegate::secret);
    }

    public void invalidate(String secretName) {
        cache.invalidate(secretName);
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }
}
