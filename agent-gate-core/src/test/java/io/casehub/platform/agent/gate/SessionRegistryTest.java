package io.casehub.platform.agent.gate;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class SessionRegistryTest {

    @Test
    void registerAndDeregister() {
        var registry = new SessionRegistry();
        long id = registry.register(noOp());
        assertThat(registry.snapshot()).containsKey(id);

        registry.deregister(id);
        assertThat(registry.snapshot()).doesNotContainKey(id);
    }

    @Test
    void snapshotIsIsolatedFromMutations() {
        var registry = new SessionRegistry();
        long id = registry.register(noOp());

        var snapshot = registry.snapshot();
        registry.deregister(id);

        assertThat(snapshot).containsKey(id);
        assertThat(registry.snapshot()).doesNotContainKey(id);
    }

    @Test
    void deregisterIsIdempotent() {
        var registry = new SessionRegistry();
        long id = registry.register(noOp());
        registry.deregister(id);
        registry.deregister(id);
        assertThat(registry.snapshot()).isEmpty();
    }

    @Test
    void idsAreMonotonicallyIncreasing() {
        var registry = new SessionRegistry();
        long id1 = registry.register(noOp());
        long id2 = registry.register(noOp());
        long id3 = registry.register(noOp());
        assertThat(id2).isGreaterThan(id1);
        assertThat(id3).isGreaterThan(id2);
    }

    @Test
    void trackedSessionContainsCreationTimestamp() {
        var registry = new SessionRegistry();
        long id = registry.register(noOp());

        var tracked = registry.snapshot().get(id);
        assertThat(tracked).isNotNull();
        assertThat(tracked.createdAt()).isNotNull();
        assertThat(tracked.id()).isEqualTo(id);
    }

    @Test
    void concurrentRegisterDeregister() throws Exception {
        var registry = new SessionRegistry();
        int threads = 20;
        var latch = new CountDownLatch(threads);
        var ids = new long[threads];

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            Thread.ofVirtual().start(() -> {
                ids[idx] = registry.register(noOp());
                latch.countDown();
            });
        }
        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(registry.snapshot()).hasSize(threads);

        var deregLatch = new CountDownLatch(threads);
        for (int i = 0; i < threads; i++) {
            final long id = ids[i];
            Thread.ofVirtual().start(() -> {
                registry.deregister(id);
                deregLatch.countDown();
            });
        }
        assertThat(deregLatch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(registry.snapshot()).isEmpty();
    }

    @Test
    void nextIdAndRegisterWithExplicitId() {
        var registry = new SessionRegistry();
        long id = registry.nextId();
        var session = noOp();
        registry.register(id, session);

        var tracked = registry.snapshot().get(id);
        assertThat(tracked).isNotNull();
        assertThat(tracked.session()).isSameAs(session);
    }

    private static AutoCloseable noOp() {
        return () -> {};
    }
}
