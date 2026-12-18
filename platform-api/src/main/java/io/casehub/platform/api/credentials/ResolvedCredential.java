package io.casehub.platform.api.credentials;

import io.casehub.platform.api.authn.CredentialType;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

public sealed interface ResolvedCredential {

    String provider();

    String token();

    Optional<Instant> expiresAt();

    record OAuthCredential(String provider, String token,
                           Optional<Instant> expiresAt, Set<String> scopes)
            implements ResolvedCredential {}

    record StaticCredential(String provider, String token, String name,
                            CredentialType credentialType, Optional<Instant> expiresAt)
            implements ResolvedCredential {}
}
