package io.casehub.platform.nlp.intent;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class IntentMetrics {

    private final ConcurrentHashMap<String, NamespaceCounters> counters = new ConcurrentHashMap<>();

    public void recordPromotion(String namespace) {
        countersFor(namespace).promotions.incrementAndGet();
    }

    public void recordRejection(String namespace) {
        countersFor(namespace).rejections.incrementAndGet();
    }

    public void recordMechanicalResolve(String namespace) {
        countersFor(namespace).mechanicalResolves.incrementAndGet();
    }

    public void recordLlmFallthrough(String namespace) {
        countersFor(namespace).llmFallthroughs.incrementAndGet();
    }

    public void recordTemplateRegistration(String namespace) {
        countersFor(namespace).templateRegistrations.incrementAndGet();
    }

    public void recordTemplateMatch(String namespace) {
        countersFor(namespace).templateMatches.incrementAndGet();
    }

    private final ConcurrentHashMap<String, AtomicLong> missCounters = new ConcurrentHashMap<>();

    public void recordMiss(String namespace) {
        missCounters.computeIfAbsent(namespace, k -> new AtomicLong()).incrementAndGet();
    }

    public long missCount(String namespace) {
        AtomicLong counter = missCounters.get(namespace);
        return counter == null ? 0 : counter.get();
    }

    public double coverageScore(String namespace) {
        NamespaceCounters nc         = counters.get(namespace);
        long              mechanical = nc == null ? 0 : nc.mechanicalResolves.get() + nc.templateMatches.get();
        long              llm        = nc == null ? 0 : nc.llmFallthroughs.get();
        long              misses     = missCount(namespace);
        long              total      = mechanical + llm + misses;
        return total == 0 ? 1.0 : (double) mechanical / total;
    }


    public Map<String, Object> snapshot(String namespace) {
        NamespaceCounters nc     = counters.get(namespace);
        long              misses = missCount(namespace);
        if (nc == null && misses == 0) {return Map.of();}
        return java.util.Map.ofEntries(
                java.util.Map.entry("mechanicalResolves", nc == null ? 0L : nc.mechanicalResolves.get()),
                java.util.Map.entry("llmFallthroughs", nc == null ? 0L : nc.llmFallthroughs.get()),
                java.util.Map.entry("promotions", nc == null ? 0L : nc.promotions.get()),
                java.util.Map.entry("rejections", nc == null ? 0L : nc.rejections.get()),
                java.util.Map.entry("templateRegistrations", nc == null ? 0L : nc.templateRegistrations.get()),
                java.util.Map.entry("templateMatches", nc == null ? 0L : nc.templateMatches.get()),
                java.util.Map.entry("misses", misses));
    }

    public Set<String> namespaces() {
        var all = new java.util.HashSet<>(counters.keySet());
        all.addAll(missCounters.keySet());
        return Set.copyOf(all);
    }

    private NamespaceCounters countersFor(String namespace) {
        return counters.computeIfAbsent(namespace, k -> new NamespaceCounters());
    }

    private static class NamespaceCounters {
        final AtomicLong mechanicalResolves    = new AtomicLong();
        final AtomicLong llmFallthroughs       = new AtomicLong();
        final AtomicLong promotions            = new AtomicLong();
        final AtomicLong rejections            = new AtomicLong();
        final AtomicLong templateRegistrations = new AtomicLong();
        final AtomicLong templateMatches       = new AtomicLong();
    }
}
