package io.casehub.platform.api.credentials;

import io.casehub.platform.api.authn.ServiceAccessToken;

import java.util.List;
import java.util.Optional;

public interface AppCredentialProvider {
    Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId);
    List<CredentialAvailability> listAvailable(String tenancyId);
    default void invalidate(String provider, String tenancyId) {}
}
