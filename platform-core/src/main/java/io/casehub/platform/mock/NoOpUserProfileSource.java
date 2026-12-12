package io.casehub.platform.mock;

import io.casehub.platform.api.identity.UserProfileData;
import io.casehub.platform.api.identity.UserProfileSource;

import java.util.Optional;

public class NoOpUserProfileSource implements UserProfileSource {

    @Override
    public Optional<UserProfileData> lookup(String actorId, String tenancyId) {
        return Optional.empty();
    }
}
