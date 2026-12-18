package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.secrets.cache.CachingSecretManagerCore;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SecretCacheRegistry {

    private volatile CachingSecretManagerCore cache;

    void register(CachingSecretManagerCore cache) {
        this.cache = cache;
    }

    void invalidate(String secretName) {
        var c = cache;
        if (c != null) {
            c.invalidate(secretName);
        }
    }

    void invalidateAll() {
        var c = cache;
        if (c != null) {
            c.invalidateAll();
        }
    }
}
