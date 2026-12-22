package io.casehub.platform.credentials;

import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.credentials.AppCredentialProvider;
import io.casehub.platform.api.credentials.CredentialAvailability;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@DefaultBean
@ApplicationScoped
public class NoOpAppCredentialProvider implements AppCredentialProvider {

    @Override
    public Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId) {
        return Optional.empty();
    }

    @Override
    public List<CredentialAvailability> listAvailable(String tenancyId) {
        return List.of();
    }
}
