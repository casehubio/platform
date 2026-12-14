package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.api.mcp.DomainReportProvider;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationHitStats;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@McpDomain("corpus-health")
@ApplicationScoped
public class CorpusHealthReportProvider implements DomainReportProvider {

    private static final int GAP_THRESHOLD        = 3;
    private static final int MAX_GAPS             = 20;
    private static final int STALE_THRESHOLD_DAYS = 30;

    private final VariationCorpusRegistry corpusRegistry;
    private final IntentMetrics           metrics;
    private final CorpusHealthSnapshotter snapshotter;
    private final java.time.Clock         clock;

    @Inject
    public CorpusHealthReportProvider(VariationCorpusRegistry corpusRegistry,
                                      IntentMetrics metrics,
                                      CorpusHealthSnapshotter snapshotter) {
        this(corpusRegistry, metrics, snapshotter, java.time.Clock.systemUTC());
    }

    CorpusHealthReportProvider(VariationCorpusRegistry corpusRegistry,
                               IntentMetrics metrics,
                               CorpusHealthSnapshotter snapshotter,
                               java.time.Clock clock) {
        this.corpusRegistry = corpusRegistry;
        this.metrics        = metrics;
        this.snapshotter    = snapshotter;
        this.clock          = clock;
    }

    @Override
    public DomainReport report(String domain) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("corpora", buildCorporaSection());
        metadata.put("resolution", buildResolutionSection());
        metadata.put("snapshots", snapshotter.snapshots());
        return new DomainReport(domain, ComponentStatus.AVAILABLE, Map.of(), metadata);
    }

    private Map<String, Object> buildCorporaSection() {
        Map<String, Object> corpora = new LinkedHashMap<>();
        for (var entry : corpusRegistry.discover().entrySet()) {
            corpora.put(entry.getKey(), buildCorpusHealth(entry.getValue()));
        }
        return corpora;
    }

    private Map<String, Object> buildCorpusHealth(ManagedVariationCorpus corpus) {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("size", corpus.size());
        health.put("canonicalCount", corpus.allCanonicals().size());

        int totalVarCount = corpus.allCanonicals().stream()
                                  .mapToInt(can -> corpus.variationsOf(can).size()).sum();
        health.put("totalVariationCount", totalVarCount);

        health.put("totalHits", corpus.totalHits());

        List<VariationHitStats> allStats = corpus.allCanonicals().stream()
                                                 .flatMap(can -> corpus.hitStats(can).stream())
                                                 .toList();

        health.put("sourceDistribution", allStats.stream()
                                                 .collect(Collectors.groupingBy(
                                                         s -> s.source() == null ? "UNKNOWN" : s.source(),
                                                         Collectors.counting())));

        List<Map<String, Object>> gaps = new ArrayList<>();
        for (String canonical : corpus.allCanonicals()) {
            int varCount = corpus.variationsOf(canonical).size();
            if (varCount < GAP_THRESHOLD) {
                gaps.add(Map.of("canonical", canonical, "variationCount", varCount));
            }
        }
        gaps.sort(Comparator.comparingInt(g -> (int) g.get("variationCount")));
        if (gaps.size() > MAX_GAPS) {gaps = gaps.subList(0, MAX_GAPS);}
        health.put("gaps", gaps);

        Instant staleThreshold = clock.instant().minus(Duration.ofDays(STALE_THRESHOLD_DAYS));
        health.put("staleCount", allStats.stream()
                                         .filter(s -> s.isStaleBefore(staleThreshold))
                                         .count());

        return health;
    }

    private Map<String, Object> buildResolutionSection() {
        Map<String, Object> resolution = new LinkedHashMap<>();
        for (String namespace : metrics.namespaces()) {
            Map<String, Object> snap = new LinkedHashMap<>(metrics.snapshot(namespace));
            snap.put("promotionVelocity", snapshotter.promotionVelocity(namespace));
            resolution.put(namespace, snap);
        }
        return resolution;
    }
}
