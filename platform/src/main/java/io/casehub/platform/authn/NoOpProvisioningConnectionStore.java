package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ProvisioningConnectionRecord;
import io.casehub.platform.api.authn.ProvisioningConnectionStore;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;

@DefaultBean
@ApplicationScoped
public class NoOpProvisioningConnectionStore implements ProvisioningConnectionStore {

    @Override
    public void store(ProvisioningConnectionRecord record) {}

    @Override
    public Optional<ProvisioningConnectionRecord> load(
            String actorId, String provider, String tenancyId) {
        return Optional.empty();
    }

    @Override
    public void delete(String actorId, String provider, String tenancyId) {}
}
