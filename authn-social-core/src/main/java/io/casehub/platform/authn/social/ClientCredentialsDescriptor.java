package io.casehub.platform.authn.social;

import java.util.Set;

public record ClientCredentialsDescriptor(
    String tokenEndpoint,
    Set<String> defaultScopes
) {
    public ClientCredentialsDescriptor {
        if (tokenEndpoint == null || tokenEndpoint.isBlank()) {
            throw new IllegalArgumentException("tokenEndpoint is required");
        }
        defaultScopes = defaultScopes != null ? Set.copyOf(defaultScopes) : Set.of();
    }
}
