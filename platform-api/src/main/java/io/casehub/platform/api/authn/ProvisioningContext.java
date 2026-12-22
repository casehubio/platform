package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Objects;

public record ProvisioningContext(
        String actorId,
        String tenancyId,
        String provider,
        Map<String, Object> hints) {

    public ProvisioningContext {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        Objects.requireNonNull(provider, "provider");
        hints = hints != null ? Map.copyOf(hints) : Map.of();
    }
}
