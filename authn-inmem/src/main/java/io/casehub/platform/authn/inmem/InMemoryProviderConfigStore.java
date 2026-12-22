package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryProviderConfigStore implements ProviderConfigStore {

    private final ConcurrentHashMap<String, ProviderCredentials> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, ProviderCredentials>> tenantStore =
        new ConcurrentHashMap<>();

    @Override
    public Optional<ProviderCredentials> get(String provider) {
        return Optional.ofNullable(store.get(provider));
    }

    @Override
    public void store(String provider, ProviderCredentials credentials) {
        store.put(provider, credentials);
    }

    @Override
    public void remove(String provider) {
        store.remove(provider);
    }

    @Override
    public Map<String, ProviderCredentials> all() {
        return Map.copyOf(store);
    }

    @Override
    public boolean isConfigured(String provider) {
        return store.containsKey(provider);
    }

    @Override
    public Optional<ProviderCredentials> get(String provider, String tenancyId) {
        var perProvider = tenantStore.get(provider);
        if (perProvider != null) {
            var tenantCreds = perProvider.get(tenancyId);
            if (tenantCreds != null) {
                return Optional.of(tenantCreds);
            }
        }
        return get(provider);
    }

    @Override
    public void store(String provider, String tenancyId, ProviderCredentials credentials) {
        tenantStore.computeIfAbsent(provider, k -> new ConcurrentHashMap<>())
                   .put(tenancyId, credentials);
    }
}
