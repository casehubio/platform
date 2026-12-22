package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Objects;

public record FlowRecord(
        String flowId,
        String provider,
        String actorId,
        String tenancyId,
        Instant createdAt,
        Instant expiresAt) {

    public FlowRecord {
        Objects.requireNonNull(flowId, "flowId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }
}
