package io.casehub.platform.api.identity;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record UserProfile(
        String actorId,
        String tenancyId,
        Set<String> groups,
        String userStatus,
        String displayName,
        String email,
        List<String> connectedProviders,
        int passkeyCount,
        int staticCredentialCount
) {
    public UserProfile {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        groups             = groups != null ? Set.copyOf(groups) : Set.of();
        connectedProviders = connectedProviders != null ? List.copyOf(connectedProviders) : List.of();
    }
}
