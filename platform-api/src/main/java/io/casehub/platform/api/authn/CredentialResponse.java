package io.casehub.platform.api.authn;

import java.time.Instant;

public record CredentialResponse(
        String provider,
        CredentialType type,
        CredentialState state,
        String credential,
        Instant createdAt,
        Instant expiresAt,
        String name,
        boolean isDefault
) {
    public static CredentialResponse fromRecord(StaticCredentialRecord record) {
        return new CredentialResponse(
                record.provider(), record.type(), record.state(),
                record.credential(), record.createdAt(), record.expiresAt(),
                record.name(), record.isDefault());
    }

    public static CredentialResponse masked(StaticCredentialRecord record) {
        return new CredentialResponse(
                record.provider(), record.type(), record.state(),
                null, record.createdAt(), record.expiresAt(),
                record.name(), record.isDefault());
    }
}
