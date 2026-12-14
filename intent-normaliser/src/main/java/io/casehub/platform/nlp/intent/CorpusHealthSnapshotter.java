package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class CorpusHealthSnapshotter {

    private static final int MAX_SNAPSHOTS = 168;

    private final VariationCorpusRegistry corpusRegistry;
    private final IntentMetrics metrics;
    private final Clock clock;
    private final List<HealthSnapshot> snapshots = new ArrayList<>();

    @Inject
    public CorpusHealthSnapshotter(VariationCorpusRegistry corpusRegistry,
                                    IntentMetrics metrics) {
        this(corpusRegistry, metrics, Clock.systemUTC());
    }

    CorpusHealthSnapshotter(VariationCorpusRegistry corpusRegistry,
                             IntentMetrics metrics,
                             Clock clock) {
        this.corpusRegistry = corpusRegistry;
        this.metrics = metrics;
        this.clock = clock;
    }

    @Scheduled(every = "1h")
    public void capture() {
        Map<String, ManagedVariationCorpus> corpora = corpusRegistry.discover();
        Instant now = clock.instant();

        int totalVariations = corpora.values().stream().mapToInt(ManagedVariationCorpus::size).sum();
        int canonicalCount = corpora.values().stream()
                .mapToInt(c -> c.allCanonicals().size()).sum();
        Instant staleThreshold = now.minus(Duration.ofDays(30));
        int staleCount = corpora.values().stream()
                .mapToInt(c -> (int) c.allCanonicals().stream()
                        .flatMap(can -> c.hitStats(can).stream())
                        .filter(s -> {
                            if (s.lastHitAt() == null) return s.registeredAt().isBefore(staleThreshold);
                            return s.lastHitAt().isBefore(staleThreshold);
                        })
                        .count())
                .sum();

        Map<String, NamespaceSnapshot> perNamespace = new LinkedHashMap<>();
        for (String ns : metrics.namespaces()) {
            Map<String, Object> snap = metrics.snapshot(ns);
            double coverage = snap.containsKey("corpusCoverage")
                    ? ((Number) snap.get("corpusCoverage")).doubleValue() : 0.0;
            long promotions = snap.containsKey("promotions")
                    ? ((Number) snap.get("promotions")).longValue() : 0L;
            perNamespace.put(ns, new NamespaceSnapshot(coverage, promotions));
        }

        HealthSnapshot snapshot = new HealthSnapshot(
                now, totalVariations, canonicalCount, staleCount, perNamespace);

        synchronized (snapshots) {
            snapshots.add(snapshot);
            while (snapshots.size() > MAX_SNAPSHOTS) {
                snapshots.remove(0);
            }
        }
    }

    public List<HealthSnapshot> snapshots() {
        synchronized (snapshots) {
            return List.copyOf(snapshots);
        }
    }

    public double promotionVelocity(String namespace) {
        synchronized (snapshots) {
            if (snapshots.size() < 2) return 0.0;
            HealthSnapshot oldest = snapshots.get(0);
            HealthSnapshot newest = snapshots.get(snapshots.size() - 1);

            long oldPromo = oldest.perNamespace().containsKey(namespace)
                    ? oldest.perNamespace().get(namespace).promotions() : 0L;
            long newPromo = newest.perNamespace().containsKey(namespace)
                    ? newest.perNamespace().get(namespace).promotions() : 0L;

            double hours = Duration.between(oldest.timestamp(), newest.timestamp()).toMinutes() / 60.0;
            if (hours <= 0) return 0.0;
            return (newPromo - oldPromo) / hours;
        }
    }
}
