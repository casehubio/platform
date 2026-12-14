package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.api.mcp.DomainReportProvider;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.ProviderReport;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@McpDomain("variation-corpus")
@ApplicationScoped
public class VariationUsageReportProvider implements DomainReportProvider {

    private final VariationCorpusRegistry registry;
    private final IntentMetrics metrics;

    @Inject
    public VariationUsageReportProvider(VariationCorpusRegistry registry,
                                        IntentMetrics metrics) {
        this.registry = registry;
        this.metrics = metrics;
    }

    @Override
    public DomainReport report(String domain) {
        Map<String, ProviderReport> providers = new LinkedHashMap<>();
        Map<String, Object> metadata = new LinkedHashMap<>();

        int totalVariations = 0;
        long totalHits = 0;
        int deadCount = 0;
        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);

        for (var entry : registry.discover().entrySet()) {
            String name = entry.getKey();
            ManagedVariationCorpus corpus = entry.getValue();

            int corpusSize = corpus.size();
            totalVariations += corpusSize;

            long corpusHits = 0;
            int corpusDead = 0;
            for (String canonical : corpus.allCanonicals()) {
                for (var detail : corpus.variationDetailsOf(canonical)) {
                    corpusHits += detail.hitCount();
                    if (detail.hitCount() == 0 && detail.createdAt().isBefore(cutoff)) {
                        corpusDead++;
                    }
                }
            }
            totalHits += corpusHits;
            deadCount += corpusDead;

            double coverage = metrics.coverageScore(name);

            providers.put(name, new ProviderReport(name, ComponentStatus.AVAILABLE,
                    List.of("lookup", "register", "search"),
                    Map.of("variations", corpusSize,
                           "totalHits", corpusHits,
                           "deadVariations", corpusDead,
                           "coverageScore", coverage)));
        }

        metadata.put("totalVariations", totalVariations);
        metadata.put("totalHits", totalHits);
        metadata.put("deadVariations", deadCount);

        return new DomainReport(domain, ComponentStatus.AVAILABLE, providers, metadata);
    }
}
