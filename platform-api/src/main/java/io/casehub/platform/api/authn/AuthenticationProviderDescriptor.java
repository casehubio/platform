package io.casehub.platform.api.authn;

import java.util.Set;

public record AuthenticationProviderDescriptor(
        String providerId,
        String displayName,
        AuthenticationMethodType type,
        Set<String> defaultScopes) {

    public AuthenticationProviderDescriptor {
        defaultScopes = defaultScopes != null ? Set.copyOf(defaultScopes) : Set.of();
    }
}
