package io.casehub.platform.api.authn;

import java.time.Instant;

public record CreateCredentialRequest(
        String provider,
        CredentialType type,
        Instant expiresAt,
        String name
) {
    public CreateCredentialRequest(String provider, CredentialType type, Instant expiresAt) {
        this(provider, type, expiresAt, null);
    }
}
