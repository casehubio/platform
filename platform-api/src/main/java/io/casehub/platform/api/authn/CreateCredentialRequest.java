package io.casehub.platform.api.authn;

import java.time.Instant;

public record CreateCredentialRequest(
    String provider,
    CredentialType type,
    Instant expiresAt
) {}
