package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.Optional;

@DefaultBean
@ApplicationScoped
public class NoOpProviderConfigStore implements ProviderConfigStore {

    @Override
    public Optional<ProviderCredentials> get(String provider) {
        return Optional.empty();
    }

    @Override
    public void store(String provider, ProviderCredentials credentials) {}

    @Override
    public void remove(String provider) {}

    @Override
    public Map<String, ProviderCredentials> all() {
        return Map.of();
    }

    @Override
    public boolean isConfigured(String provider) {
        return false;
    }
}
