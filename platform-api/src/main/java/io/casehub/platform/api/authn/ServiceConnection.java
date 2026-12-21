package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Set;

public record ServiceConnection(
        String actorId,
        String provider,
        String tenancyId,
        ServiceConnectionStatus status,
        Set<String> grantedScopes,
        Set<String> missingScopes,
        Instant connectedAt,
        String name,
        boolean isDefault,
        String email
) {
    public ServiceConnection(String actorId, String provider, String tenancyId,
                             ServiceConnectionStatus status, Set<String> grantedScopes,
                             Set<String> missingScopes, Instant connectedAt,
                             String name, boolean isDefault) {
        this(actorId, provider, tenancyId, status, grantedScopes,
             missingScopes, connectedAt, name, isDefault, null);
    }

    public ServiceConnection(String actorId, String provider, String tenancyId,
                             ServiceConnectionStatus status, Set<String> grantedScopes,
                             Set<String> missingScopes, Instant connectedAt) {
        this(actorId, provider, tenancyId, status, grantedScopes,
             missingScopes, connectedAt, "default", true, null);
    }
}
