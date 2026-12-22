package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.FlowRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryFlowStateStoreTest {

    private final InMemoryFlowStateStore store = new InMemoryFlowStateStore();

    @Test
    void storeAndLoadReturnsRecord() {
        var record = new FlowRecord("f1", "signal", "actor", "t1",
                Instant.now(), Instant.now().plusSeconds(300));
        store.store(record);
        assertThat(store.load("f1")).isPresent().contains(record);
    }

    @Test
    void loadIsNonDestructive() {
        var record = new FlowRecord("f1", "signal", "actor", "t1",
                Instant.now(), Instant.now().plusSeconds(300));
        store.store(record);
        store.load("f1");
        assertThat(store.load("f1")).isPresent();
    }

    @Test
    void loadReturnsEmptyForUnknown() {
        assertThat(store.load("unknown")).isEmpty();
    }

    @Test
    void completeRemovesRecord() {
        var record = new FlowRecord("f1", "signal", "actor", "t1",
                Instant.now(), Instant.now().plusSeconds(300));
        store.store(record);
        store.complete("f1");
        assertThat(store.load("f1")).isEmpty();
    }

    @Test
    void purgeExpiredRemovesOldRecords() {
        var now = Instant.now();
        var expired = new FlowRecord("f1", "signal", "actor", "t1",
                now.minusSeconds(600), now.minusSeconds(300));
        var active = new FlowRecord("f2", "signal", "actor", "t1",
                now, now.plusSeconds(300));
        store.store(expired);
        store.store(active);
        int purged = store.purgeExpired(now);
        assertThat(purged).isEqualTo(1);
        assertThat(store.load("f1")).isEmpty();
        assertThat(store.load("f2")).isPresent();
    }
}
