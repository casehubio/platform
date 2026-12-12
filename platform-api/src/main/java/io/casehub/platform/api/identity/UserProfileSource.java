package io.casehub.platform.api.identity;

import java.util.Optional;

public interface UserProfileSource {

    Optional<UserProfileData> lookup(String actorId, String tenancyId);
}
