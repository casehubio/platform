package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Objects;

public record StaticCredentialRecord(
        String actorId,
        String tenancyId,
        String provider,
        String credential,
        CredentialType type,
        Instant createdAt,
        Instant updatedAt,
        CredentialState state,
        Instant expiresAt,
        String name,
        boolean isDefault
) {
    public StaticCredentialRecord {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(type, "type");
        if (state == null) {state = CredentialState.ACTIVE;}
        if (name == null || name.isBlank()) {name = "default";}
    }

    public StaticCredentialRecord(String actorId, String tenancyId, String provider,
                                  String credential, CredentialType type, Instant createdAt, Instant updatedAt,
                                  CredentialState state, Instant expiresAt) {
        this(actorId, tenancyId, provider, credential, type, createdAt, updatedAt,
             state, expiresAt, "default", true);
    }

    public StaticCredentialRecord(String actorId, String tenancyId, String provider,
                                  String credential, CredentialType type, Instant createdAt, Instant updatedAt) {
        this(actorId, tenancyId, provider, credential, type, createdAt, updatedAt,
             CredentialState.ACTIVE, null, "default", true);
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
}
