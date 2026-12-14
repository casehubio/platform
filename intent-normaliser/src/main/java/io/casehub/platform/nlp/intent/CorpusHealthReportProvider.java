package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.mcp.ComponentStatus;
import io.casehub.platform.api.mcp.DomainReport;
import io.casehub.platform.api.mcp.DomainReportProvider;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.ProviderReport;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@McpDomain("corpus-health")
@ApplicationScoped
public class CorpusHealthReportProvider implements DomainReportProvider {

    static final int GAP_THRESHOLD = 3;
    static final int STALENESS_DAYS = 30;

    private final VariationCorpusRegistry registry;
    private final IntentMetrics metrics;

    @Inject
    public CorpusHealthReportProvider(VariationCorpusRegistry registry,
                                      IntentMetrics metrics) {
        this.registry = registry;
        this.metrics = metrics;
    }

    @Override
    public DomainReport report(String domain) {
        Map<String, ProviderReport> providers = new LinkedHashMap<>();
        Map<String, Object> growth = new LinkedHashMap<>();
        Map<String, Object> gaps = new LinkedHashMap<>();
        Map<String, Object> staleness = new LinkedHashMap<>();
        Map<String, Object> qualityDistribution = new LinkedHashMap<>();

        Instant now = Instant.now();
        Instant stalenessCutoff = now.minus(STALENESS_DAYS, ChronoUnit.DAYS);
        LocalDate sevenDaysAgo = LocalDate.now(ZoneOffset.UTC).minusDays(7);
        LocalDate thirtyDaysAgo = LocalDate.now(ZoneOffset.UTC).minusDays(30);

        for (var entry : registry.discover().entrySet()) {
            String name = entry.getKey();
            ManagedVariationCorpus corpus = entry.getValue();

            Map<LocalDate, Integer> dailyCounts = new TreeMap<>();
            List<Map<String, Object>> gapList = new ArrayList<>();
            List<Map<String, Object>> staleList = new ArrayList<>();
            Map<VariationSource, Integer> sourceCounts = new EnumMap<>(VariationSource.class);
            long totalHits = 0;
            int deadCount = 0;
            int newLast7d = 0;
            int newLast30d = 0;
            int totalVariations = 0;

            for (String canonical : corpus.allCanonicals()) {
                var details = corpus.variationDetailsOf(canonical);
                int variationCount = details.size();
                totalVariations += variationCount;

                if (variationCount < GAP_THRESHOLD) {
                    gapList.add(Map.of("canonical", canonical,
                                       "variationCount", variationCount));
                }

                Instant latestHit = null;
                for (var detail : details) {
                    totalHits += detail.hitCount();

                    if (detail.hitCount() == 0 && detail.createdAt().isBefore(stalenessCutoff)) {
                        deadCount++;
                    }

                    LocalDate createdDate = detail.createdAt()
                            .atZone(ZoneOffset.UTC).toLocalDate();
                    dailyCounts.merge(createdDate, 1, Integer::sum);

                    if (!createdDate.isBefore(sevenDaysAgo)) newLast7d++;
                    if (!createdDate.isBefore(thirtyDaysAgo)) newLast30d++;

                    sourceCounts.merge(detail.source(), 1, Integer::sum);

                    if (detail.lastHitAt() != null) {
                        if (latestHit == null || detail.lastHitAt().isAfter(latestHit)) {
                            latestHit = detail.lastHitAt();
                        }
                    }
                }

                boolean allStale = !details.isEmpty()
                        && (latestHit == null || latestHit.isBefore(stalenessCutoff));
                if (allStale && !details.isEmpty()) {
                    Map<String, Object> staleEntry = new LinkedHashMap<>();
                    staleEntry.put("canonical", canonical);
                    staleEntry.put("variationCount", variationCount);
                    staleEntry.put("lastHitAt", latestHit);
                    staleList.add(staleEntry);
                }
            }

            Map<String, Object> corpusGrowth = new LinkedHashMap<>();
            Map<String, Integer> dailyStrings = new LinkedHashMap<>();
            dailyCounts.forEach((date, count) -> dailyStrings.put(date.toString(), count));
            corpusGrowth.put("daily", dailyStrings);
            corpusGrowth.put("newLast7d", newLast7d);
            corpusGrowth.put("newLast30d", newLast30d);
            growth.put(name, corpusGrowth);

            gaps.put(name, gapList);
            staleness.put(name, staleList);

            Map<String, Object> sourceBreakdown = new LinkedHashMap<>();
            for (VariationSource src : VariationSource.values()) {
                sourceBreakdown.put(src.name(), sourceCounts.getOrDefault(src, 0));
            }
            sourceBreakdown.put("total", totalVariations);
            qualityDistribution.put(name, sourceBreakdown);

            providers.put(name, new ProviderReport(name, ComponentStatus.AVAILABLE,
                    List.of("health", "growth", "gaps", "staleness"),
                    Map.of("size", corpus.size(),
                           "totalHits", totalHits,
                           "deadVariations", deadCount)));
        }

        Map<String, Object> coverage = new LinkedHashMap<>();
        for (String namespace : metrics.namespaces()) {
            Map<String, Object> nsCoverage = new LinkedHashMap<>();
            nsCoverage.put("score", metrics.coverageScore(namespace));
            Map<String, Object> snap = metrics.snapshot(namespace);
            nsCoverage.put("mechanicalResolves", snap.getOrDefault("mechanicalResolves", 0L));
            nsCoverage.put("llmFallthroughs", snap.getOrDefault("llmFallthroughs", 0L));
            nsCoverage.put("misses", snap.getOrDefault("misses", 0L));
            coverage.put(namespace, nsCoverage);
        }

        Map<String, Object> promotionVelocity = new LinkedHashMap<>();
        for (String namespace : metrics.namespaces()) {
            Map<String, Object> snap = metrics.snapshot(namespace);
            promotionVelocity.put(namespace, Map.of(
                    "promotions", snap.getOrDefault("promotions", 0L),
                    "rejections", snap.getOrDefault("rejections", 0L)));
        }

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("growth", growth);
        metadata.put("coverage", coverage);
        metadata.put("gaps", gaps);
        metadata.put("staleness", staleness);
        metadata.put("promotionVelocity", promotionVelocity);
        metadata.put("qualityDistribution", qualityDistribution);

        return new DomainReport(domain, ComponentStatus.AVAILABLE, providers, metadata);
    }
}
