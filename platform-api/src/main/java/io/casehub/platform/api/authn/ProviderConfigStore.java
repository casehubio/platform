package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Optional;

public interface ProviderConfigStore {
    Optional<ProviderCredentials> get(String provider);
    void store(String provider, ProviderCredentials credentials);
    void remove(String provider);
    Map<String, ProviderCredentials> all();
    boolean isConfigured(String provider);

    default Optional<ProviderCredentials> get(String provider, String tenancyId) {
        return get(provider);
    }

    default void store(String provider, String tenancyId, ProviderCredentials credentials) {
        store(provider, credentials);
    }
}
