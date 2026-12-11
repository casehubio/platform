package io.casehub.platform.api.authn;

import java.time.Instant;

public record CredentialResponse(
    String provider,
    CredentialType type,
    CredentialState state,
    String credential,
    Instant createdAt,
    Instant expiresAt
) {
    public static CredentialResponse fromRecord(StaticCredentialRecord record) {
        return new CredentialResponse(
            record.provider(), record.type(), record.state(),
            record.credential(), record.createdAt(), record.expiresAt());
    }

    public static CredentialResponse masked(StaticCredentialRecord record) {
        return new CredentialResponse(
            record.provider(), record.type(), record.state(),
            null, record.createdAt(), record.expiresAt());
    }
}
