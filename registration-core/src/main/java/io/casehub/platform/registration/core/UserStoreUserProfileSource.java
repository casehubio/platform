package io.casehub.platform.registration.core;

import io.casehub.platform.api.identity.UserProfileData;
import io.casehub.platform.api.identity.UserProfileSource;
import io.casehub.platform.registration.UserStore;

import java.util.Objects;
import java.util.Optional;

public class UserStoreUserProfileSource implements UserProfileSource {

    private final UserStore userStore;

    public UserStoreUserProfileSource(UserStore userStore) {
        this.userStore = Objects.requireNonNull(userStore);
    }

    @Override
    public Optional<UserProfileData> lookup(String actorId, String tenancyId) {
        return userStore.findById(actorId, tenancyId)
                .map(user -> new UserProfileData(user.displayName(), user.email()));
    }
}
