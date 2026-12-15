package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.nlp.DefaultVariationCorpusRegistry;
import io.casehub.platform.nlp.InMemoryManagedVariationCorpus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CorpusHealthReportProviderTest {

    private DefaultVariationCorpusRegistry corpusRegistry;
    private IntentMetrics metrics;
    private CorpusHealthSnapshotter snapshotter;
    private CorpusHealthReportProvider provider;

    @BeforeEach
    void setUp() {
        corpusRegistry = new DefaultVariationCorpusRegistry();
        metrics = new IntentMetrics();
        var clock = Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC);
        snapshotter = new CorpusHealthSnapshotter(corpusRegistry, metrics, clock);
        provider = new CorpusHealthReportProvider(corpusRegistry, metrics, snapshotter, clock);
    }

    @Test
    void reportDomainAndStatus() {
        DomainReport report = provider.report("corpus-health");
        assertThat(report.domain()).isEqualTo("corpus-health");
        assertThat(report.status()).isEqualTo(ComponentStatus.AVAILABLE);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesCorporaSection() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("hello", Set.of("hi", "hey"), "MANUAL");
        corpus.register("goodbye", Set.of("bye"), "GENERATED");
        corpusRegistry.register("banking", corpus);

        DomainReport report = provider.report("corpus-health");

        Map<String, Object> corpora = (Map<String, Object>) report.metadata().get("corpora");
        assertThat(corpora).containsKey("banking");

        Map<String, Object> banking = (Map<String, Object>) corpora.get("banking");
        assertThat(banking).containsEntry("size", 2);
        assertThat(banking).containsEntry("canonicalCount", 2);

        Map<String, Long> sourceDist = (Map<String, Long>) banking.get("sourceDistribution");
        assertThat(sourceDist).containsEntry("MANUAL", 3L);
        assertThat(sourceDist).containsEntry("GENERATED", 2L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesResolutionSection() {
        metrics.recordCorpusHit("banking");
        metrics.recordStructuralHit("banking");

        DomainReport report = provider.report("corpus-health");

        Map<String, Object> resolution = (Map<String, Object>) report.metadata().get("resolution");
        assertThat(resolution).containsKey("banking");
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesGaps() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("well-covered", Set.of("a", "b", "c"));
        corpus.register("under-covered", Set.of("x"));
        corpusRegistry.register("test", corpus);

        DomainReport report = provider.report("corpus-health");

        Map<String, Object> corpora = (Map<String, Object>) report.metadata().get("corpora");
        Map<String, Object> test = (Map<String, Object>) corpora.get("test");
        List<Map<String, Object>> gaps = (List<Map<String, Object>>) test.get("gaps");

        assertThat(gaps).anyMatch(g -> g.get("canonical").equals("under-covered"));
        assertThat(gaps).noneMatch(g -> g.get("canonical").equals("well-covered"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void emptyCorpusProducesEmptyReport() {
        DomainReport report = provider.report("corpus-health");
        Map<String, Object> corpora = (Map<String, Object>) report.metadata().get("corpora");
        assertThat(corpora).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesSnapshots() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpusRegistry.register("test", corpus);
        snapshotter.capture();

        DomainReport report = provider.report("corpus-health");

        List<?> snapshots = (List<?>) report.metadata().get("snapshots");
        assertThat(snapshots).hasSize(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesStaleCount() {
        var pastClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        var oldCorpus = new InMemoryManagedVariationCorpus(pastClock);
        oldCorpus.register("hello", Set.of("hi", "hey"));
        corpusRegistry.register("test", oldCorpus);

        DomainReport report = provider.report("corpus-health");

        Map<String, Object> corpora = (Map<String, Object>) report.metadata().get("corpora");
        Map<String, Object> test    = (Map<String, Object>) corpora.get("test");
        assertThat((long) test.get("staleCount")).isEqualTo(3);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportIncludesTotalVariationCount() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("hello", Set.of("hi", "hey"));
        corpus.register("goodbye", Set.of("bye", "farewell", "see ya"));
        corpusRegistry.register("test", corpus);

        DomainReport report = provider.report("corpus-health");

        Map<String, Object> corpora = (Map<String, Object>) report.metadata().get("corpora");
        Map<String, Object> test    = (Map<String, Object>) corpora.get("test");
        assertThat(test).containsEntry("totalVariationCount", 5);
    }
}
