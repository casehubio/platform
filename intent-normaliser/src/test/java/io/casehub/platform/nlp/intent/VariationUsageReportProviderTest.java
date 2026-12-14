package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.nlp.DefaultVariationCorpusRegistry;
import io.casehub.platform.nlp.InMemoryManagedVariationCorpus;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationUsageReportProviderTest {

    @Test
    void reportAggregatesStats() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"));
        corpus.lookup("hello");
        registry.register("banking", corpus);

        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("banking");

        var provider = new VariationUsageReportProvider(registry, metrics);
        var report = provider.report("variation-corpus");

        assertEquals("variation-corpus", report.domain());
        assertEquals(ComponentStatus.AVAILABLE, report.status());
        assertTrue(report.providers().containsKey("banking"));
        assertEquals(1, report.metadata().get("totalVariations"));
        assertEquals(1L, report.metadata().get("totalHits"));
    }

    @Test
    void reportWithEmptyRegistry() {
        var registry = new DefaultVariationCorpusRegistry();
        var metrics = new IntentMetrics();
        var provider = new VariationUsageReportProvider(registry, metrics);
        var report = provider.report("variation-corpus");

        assertEquals(ComponentStatus.AVAILABLE, report.status());
        assertTrue(report.providers().isEmpty());
        assertEquals(0, report.metadata().get("totalVariations"));
    }
}
