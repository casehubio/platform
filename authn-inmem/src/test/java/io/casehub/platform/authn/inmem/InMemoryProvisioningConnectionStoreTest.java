package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.ProvisioningConnectionRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryProvisioningConnectionStoreTest {

    private final InMemoryProvisioningConnectionStore store =
            new InMemoryProvisioningConnectionStore();

    @Test
    void storeAndLoadReturnsRecord() {
        var record = new ProvisioningConnectionRecord(
                "actor", "signal", "t1",
                Map.of("deviceId", "dev-1"), Instant.now());
        store.store(record);
        assertThat(store.load("actor", "signal", "t1"))
                .isPresent().contains(record);
    }

    @Test
    void loadReturnsEmptyForUnknown() {
        assertThat(store.load("actor", "signal", "t1")).isEmpty();
    }

    @Test
    void deleteRemovesRecord() {
        var record = new ProvisioningConnectionRecord(
                "actor", "signal", "t1",
                Map.of("deviceId", "dev-1"), Instant.now());
        store.store(record);
        store.delete("actor", "signal", "t1");
        assertThat(store.load("actor", "signal", "t1")).isEmpty();
    }

    @Test
    void storeOverwritesExisting() {
        var r1 = new ProvisioningConnectionRecord(
                "actor", "signal", "t1",
                Map.of("deviceId", "dev-1"), Instant.now());
        var r2 = new ProvisioningConnectionRecord(
                "actor", "signal", "t1",
                Map.of("deviceId", "dev-2"), Instant.now());
        store.store(r1);
        store.store(r2);
        assertThat(store.load("actor", "signal", "t1"))
                .isPresent()
                .hasValueSatisfying(r ->
                        assertThat(r.connectionData()).containsEntry("deviceId", "dev-2"));
    }

    @Test
    void isolatesByActorProviderAndTenant() {
        var r1 = new ProvisioningConnectionRecord(
                "actor1", "signal", "t1", Map.of(), Instant.now());
        var r2 = new ProvisioningConnectionRecord(
                "actor2", "signal", "t1", Map.of(), Instant.now());
        store.store(r1);
        store.store(r2);
        assertThat(store.load("actor1", "signal", "t1")).isPresent();
        assertThat(store.load("actor2", "signal", "t1")).isPresent();
        store.delete("actor1", "signal", "t1");
        assertThat(store.load("actor1", "signal", "t1")).isEmpty();
        assertThat(store.load("actor2", "signal", "t1")).isPresent();
    }
}
