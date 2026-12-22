package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.ProvisioningConnectionRecord;
import io.casehub.platform.api.authn.ProvisioningConnectionStore;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryProvisioningConnectionStore implements ProvisioningConnectionStore {

    private final ConcurrentHashMap<String, ProvisioningConnectionRecord> connections =
            new ConcurrentHashMap<>();

    @Override
    public void store(ProvisioningConnectionRecord record) {
        connections.put(key(record.actorId(), record.provider(), record.tenancyId()), record);
    }

    @Override
    public Optional<ProvisioningConnectionRecord> load(
            String actorId, String provider, String tenancyId) {
        return Optional.ofNullable(connections.get(key(actorId, provider, tenancyId)));
    }

    @Override
    public void delete(String actorId, String provider, String tenancyId) {
        connections.remove(key(actorId, provider, tenancyId));
    }

    private static String key(String actorId, String provider, String tenancyId) {
        return actorId + "|" + provider + "|" + tenancyId;
    }
}
