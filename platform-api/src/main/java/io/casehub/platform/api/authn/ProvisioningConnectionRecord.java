package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record ProvisioningConnectionRecord(
        String actorId,
        String provider,
        String tenancyId,
        Map<String, Object> connectionData,
        Instant createdAt) {

    public ProvisioningConnectionRecord {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(tenancyId, "tenancyId");
        connectionData = connectionData != null ? Map.copyOf(connectionData) : Map.of();
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
