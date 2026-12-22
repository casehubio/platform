package io.casehub.platform.api.authn;

import java.util.Set;

public record AuthenticationProviderDescriptor(
        String providerId,
        String displayName,
        AuthenticationMethodType type,
        Set<String> defaultScopes,
        String consoleUrl,
        String consoleLabel,
        String instructions,
        String category,
        String iconUrl,
        java.util.List<CredentialField> credentialSchema) {

    public AuthenticationProviderDescriptor {
        defaultScopes    = defaultScopes != null ? Set.copyOf(defaultScopes) : Set.of();
        credentialSchema = credentialSchema != null ? java.util.List.copyOf(credentialSchema) : java.util.List.of();
    }

    public AuthenticationProviderDescriptor(String providerId, String displayName,
                                            AuthenticationMethodType type, Set<String> defaultScopes) {
        this(providerId, displayName, type, defaultScopes, null, null, null, null, null, null);
    }

    public AuthenticationProviderDescriptor(String providerId, String displayName,
                                            AuthenticationMethodType type, Set<String> defaultScopes,
                                            String category) {
        this(providerId, displayName, type, defaultScopes, null, null, null, category, null, null);
    }
}
