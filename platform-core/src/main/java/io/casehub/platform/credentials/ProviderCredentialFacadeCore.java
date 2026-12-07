package io.casehub.platform.credentials;

import io.casehub.platform.api.credentials.CredentialResolver;
import io.casehub.platform.api.credentials.CredentialSource;
import io.casehub.platform.api.credentials.LlmCredentialStore;
import io.casehub.platform.api.credentials.ProviderCredentialFacade;
import io.casehub.platform.api.identity.CurrentPrincipal;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ProviderCredentialFacadeCore implements ProviderCredentialFacade {

    private final LlmCredentialStore credentialStore;
    private final CredentialResolver credentialResolver;
    private final CurrentPrincipal principal;

    public ProviderCredentialFacadeCore(LlmCredentialStore credentialStore,
                                       CredentialResolver credentialResolver,
                                       CurrentPrincipal principal) {
        this.credentialStore = credentialStore;
        this.credentialResolver = credentialResolver;
        this.principal = principal;
    }

    @Override
    public Optional<String> resolve(String providerId, String field) {
        if (providerId == null || providerId.isBlank() || field == null || field.isBlank()) {
            return Optional.empty();
        }
        Map<String, String> storeResult = credentialStore.resolve(principal.tenancyId(), providerId);
        if (!storeResult.isEmpty()) {
            return Optional.ofNullable(storeResult.get(field));
        }
        Map<String, String> configResult = credentialResolver.resolve(providerId);
        if (!configResult.isEmpty()) {
            return Optional.ofNullable(configResult.get(field));
        }
        return Optional.empty();
    }

    @Override
    public Map<String, String> resolveAll(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            return Map.of();
        }
        Map<String, String> storeResult = credentialStore.resolve(principal.tenancyId(), providerId);
        if (!storeResult.isEmpty()) {
            return storeResult;
        }
        Map<String, String> configResult = credentialResolver.resolve(providerId);
        if (!configResult.isEmpty()) {
            return configResult;
        }
        return Map.of();
    }

    @Override
    public boolean isConfigured(String providerId, List<String> requiredFields) {
        if (requiredFields == null || requiredFields.isEmpty()) {
            return true;
        }
        Map<String, String> all = resolveAll(providerId);
        return requiredFields.stream()
                .allMatch(f -> all.containsKey(f) && !all.get(f).isBlank());
    }

    @Override
    public CredentialSource source(String providerId, String field) {
        if (providerId == null || providerId.isBlank() || field == null || field.isBlank()) {
            return CredentialSource.NONE;
        }
        Map<String, String> storeResult = credentialStore.resolve(principal.tenancyId(), providerId);
        if (!storeResult.isEmpty() && storeResult.containsKey(field)) {
            return CredentialSource.CREDENTIAL_STORE;
        }
        Map<String, String> configResult = credentialResolver.resolve(providerId);
        if (!configResult.isEmpty() && configResult.containsKey(field)) {
            return CredentialSource.CONFIG;
        }
        return CredentialSource.NONE;
    }
}
