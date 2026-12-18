package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.CachingSecretManagerCore;

import jakarta.annotation.Priority;
import jakarta.decorator.Decorator;
import jakarta.decorator.Delegate;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;

@Decorator
@Priority(1700)
public class CachedSecretManager implements SecretManager {

    private final CachingSecretManagerCore caching;

    @Inject
    CachedSecretManager(
            @Delegate SecretManager delegate,
            SecretCacheRegistry registry,
            @ConfigProperty(name = "casehub.secrets.cache.ttl-seconds",
                            defaultValue = "300") int ttlSeconds,
            @ConfigProperty(name = "casehub.secrets.cache.max-size",
                            defaultValue = "100") int maxSize) {
        this.caching = new CachingSecretManagerCore(delegate, ttlSeconds, maxSize);
        registry.register(this.caching);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return caching.secret(secretName);
    }

}
