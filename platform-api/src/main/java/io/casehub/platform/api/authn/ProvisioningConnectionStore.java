package io.casehub.platform.api.authn;

import java.util.Optional;

public interface ProvisioningConnectionStore {
    void store(ProvisioningConnectionRecord record);
    Optional<ProvisioningConnectionRecord> load(String actorId, String provider, String tenancyId);
    void delete(String actorId, String provider, String tenancyId);
}
