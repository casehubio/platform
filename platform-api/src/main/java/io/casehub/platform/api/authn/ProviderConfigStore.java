package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Optional;

public interface ProviderConfigStore {
    Optional<ProviderCredentials> get(String provider);
    void store(String provider, ProviderCredentials credentials);
    void remove(String provider);
    Map<String, ProviderCredentials> all();
    boolean isConfigured(String provider);
}
