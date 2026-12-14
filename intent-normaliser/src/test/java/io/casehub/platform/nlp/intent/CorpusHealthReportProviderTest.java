package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.api.nlp.VariationSource;
import io.casehub.platform.nlp.DefaultVariationCorpusRegistry;
import io.casehub.platform.nlp.InMemoryManagedVariationCorpus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CorpusHealthReportProviderTest {

    private InMemoryManagedVariationCorpus corpus;
    private IntentMetrics metrics;
    private CorpusHealthReportProvider provider;

    @BeforeEach
    void setUp() {
        var registry = new DefaultVariationCorpusRegistry();
        corpus = new InMemoryManagedVariationCorpus();
        registry.register("test-corpus", corpus);
        metrics = new IntentMetrics();
        provider = new CorpusHealthReportProvider(registry, metrics);
    }

    @Test
    void growthCountsVariationsByCreationDate() {
        corpus.register("intent-a", Set.of("hello", "hi"), VariationSource.MANUAL, "test");
        corpus.register("intent-b", Set.of("bye"), VariationSource.CONFIRMED, "test");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> growth = (Map<String, Object>) report.metadata().get("growth");
        @SuppressWarnings("unchecked")
        Map<String, Object> corpusGrowth = (Map<String, Object>) growth.get("test-corpus");

        assertNotNull(corpusGrowth);
        assertEquals(3, corpusGrowth.get("newLast7d"));
        assertEquals(3, corpusGrowth.get("newLast30d"));

        @SuppressWarnings("unchecked")
        Map<String, Integer> daily = (Map<String, Integer>) corpusGrowth.get("daily");
        assertFalse(daily.isEmpty());
        int totalFromDaily = daily.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(3, totalFromDaily);
    }

    @Test
    void coverageReportsPerNamespaceScores() {
        metrics.recordMechanicalResolve("household");
        metrics.recordMechanicalResolve("household");
        metrics.recordLlmFallthrough("household");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> coverage = (Map<String, Object>) report.metadata().get("coverage");
        @SuppressWarnings("unchecked")
        Map<String, Object> household = (Map<String, Object>) coverage.get("household");

        assertEquals(2.0 / 3.0, (double) household.get("score"), 0.001);
        assertEquals(2L, household.get("mechanicalResolves"));
        assertEquals(1L, household.get("llmFallthroughs"));
    }

    @Test
    void gapsListsUnderCoveredCanonicals() {
        corpus.register("well-covered", Set.of("a", "b", "c"), VariationSource.MANUAL, "test");
        corpus.register("under-covered", Set.of("x"), VariationSource.MANUAL, "test");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> gaps = (Map<String, Object>) report.metadata().get("gaps");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> corpusGaps = (List<Map<String, Object>>) gaps.get("test-corpus");

        assertEquals(1, corpusGaps.size());
        assertEquals("under-covered", corpusGaps.get(0).get("canonical"));
        assertEquals(1, corpusGaps.get(0).get("variationCount"));
    }

    @Test
    void freshVariationsAreNotReportedAsStale() {
        corpus.register("active-intent", Set.of("go", "run", "move"), VariationSource.MANUAL, "test");
        corpus.lookup("go");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> staleness = (Map<String, Object>) report.metadata().get("staleness");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> staleList = (List<Map<String, Object>>) staleness.get("test-corpus");

        assertTrue(staleList.isEmpty());
    }

    @Test
    void promotionVelocityReportsCounters() {
        metrics.recordPromotion("household");
        metrics.recordPromotion("household");
        metrics.recordRejection("household");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> velocity = (Map<String, Object>) report.metadata().get("promotionVelocity");
        @SuppressWarnings("unchecked")
        Map<String, Object> household = (Map<String, Object>) velocity.get("household");

        assertEquals(2L, household.get("promotions"));
        assertEquals(1L, household.get("rejections"));
    }

    @Test
    void qualityDistributionBreaksDownBySource() {
        corpus.register("intent-a", Set.of("manual-var"), VariationSource.MANUAL, "test");
        corpus.register("intent-b", Set.of("confirmed-var"), VariationSource.CONFIRMED, "test");
        corpus.register("intent-b", Set.of("generated-var"), VariationSource.GENERATED, "test");

        DomainReport report = provider.report("corpus-health");

        @SuppressWarnings("unchecked")
        Map<String, Object> dist = (Map<String, Object>) report.metadata().get("qualityDistribution");
        @SuppressWarnings("unchecked")
        Map<String, Object> corpusDist = (Map<String, Object>) dist.get("test-corpus");

        assertEquals(1, corpusDist.get("MANUAL"));
        assertEquals(1, corpusDist.get("CONFIRMED"));
        assertEquals(1, corpusDist.get("GENERATED"));
        assertEquals(0, corpusDist.get("TRANSFERRED"));
        assertEquals(0, corpusDist.get("IMPORTED"));
        assertEquals(3, corpusDist.get("total"));
    }

    @Test
    void reportIncludesProviderPerCorpus() {
        corpus.register("intent-a", Set.of("hello"), VariationSource.MANUAL, "test");

        DomainReport report = provider.report("corpus-health");

        assertTrue(report.providers().containsKey("test-corpus"));
        assertEquals(ComponentStatus.AVAILABLE, report.providers().get("test-corpus").status());
    }

    @Test
    void reportWithEmptyRegistry() {
        var registry = new DefaultVariationCorpusRegistry();
        var emptyProvider = new CorpusHealthReportProvider(registry, metrics);
        DomainReport report = emptyProvider.report("corpus-health");

        assertEquals(ComponentStatus.AVAILABLE, report.status());
        assertTrue(report.providers().isEmpty());
    }
}
