package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.secrets.cache.SecretChangedEvent;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.ObservesAsync;
import jakarta.inject.Inject;

@ApplicationScoped
public class SecretCacheInvalidator {

    private final SecretCacheRegistry registry;

    @Inject
    SecretCacheInvalidator(SecretCacheRegistry registry) {
        this.registry = registry;
    }

    void onSecretChanged(@ObservesAsync SecretChangedEvent event) {
        registry.invalidate(event.secretName());
    }
}
