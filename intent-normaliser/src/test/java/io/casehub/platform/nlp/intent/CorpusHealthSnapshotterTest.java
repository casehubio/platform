package io.casehub.platform.nlp.intent;

import io.casehub.platform.nlp.DefaultVariationCorpusRegistry;
import io.casehub.platform.nlp.InMemoryManagedVariationCorpus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CorpusHealthSnapshotterTest {

    private DefaultVariationCorpusRegistry corpusRegistry;
    private IntentMetrics metrics;
    private CorpusHealthSnapshotter snapshotter;

    @BeforeEach
    void setUp() {
        corpusRegistry = new DefaultVariationCorpusRegistry();
        metrics = new IntentMetrics();
        Clock clock = Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC);
        snapshotter = new CorpusHealthSnapshotter(corpusRegistry, metrics, clock);
    }

    @Test
    void initiallyEmpty() {
        assertThat(snapshotter.snapshots()).isEmpty();
    }

    @Test
    void captureCreatesSnapshot() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("hello", Set.of("hi", "hey"));
        corpusRegistry.register("banking", corpus);
        metrics.recordCorpusHit("banking");

        snapshotter.capture();

        var snapshots = snapshotter.snapshots();
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.get(0).timestamp()).isEqualTo(Instant.parse("2026-06-01T10:00:00Z"));
        assertThat(snapshots.get(0).totalVariations()).isEqualTo(1);
        assertThat(snapshots.get(0).canonicalCount()).isEqualTo(1);
    }

    @Test
    void captureIncludesPerNamespaceMetrics() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("hello", Set.of("hi"));
        corpusRegistry.register("banking", corpus);
        metrics.recordCorpusHit("banking");
        metrics.recordStructuralHit("banking");

        snapshotter.capture();

        var ns = snapshotter.snapshots().get(0).perNamespace().get("banking");
        assertThat(ns).isNotNull();
        assertThat(ns.corpusCoverage()).isCloseTo(0.5, org.assertj.core.data.Offset.offset(0.01));
        assertThat(ns.promotions()).isEqualTo(0);
    }

    @Test
    void ringBufferBoundsTo168() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpusRegistry.register("test", corpus);

        for (int i = 0; i < 200; i++) {
            snapshotter.capture();
        }

        assertThat(snapshotter.snapshots()).hasSize(168);
    }

    @Test
    void promotionVelocityReturnsZeroWithOneSnapshot() {
        metrics.recordPromotion("banking");
        snapshotter.capture();

        assertThat(snapshotter.promotionVelocity("banking")).isEqualTo(0.0);
    }

    @Test
    void promotionVelocityReturnsZeroWithNoSnapshots() {
        assertThat(snapshotter.promotionVelocity("banking")).isEqualTo(0.0);
    }

    @Test
    void snapshotsReturnsDefensiveCopy() {
        snapshotter.capture();
        var list = snapshotter.snapshots();
        assertThat(list).hasSize(1);
        // List.copyOf is unmodifiable
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> list.add(null));
    }
}
