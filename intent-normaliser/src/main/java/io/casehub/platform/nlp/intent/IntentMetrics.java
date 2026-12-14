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


    public Map<String, Object> snapshot(String namespace) {
        NamespaceCounters nc = counters.get(namespace);
        if (nc == null) {return Map.of();}
        return java.util.Map.ofEntries(
                java.util.Map.entry("mechanicalResolves", nc.mechanicalResolves.get()),
                java.util.Map.entry("llmFallthroughs", nc.llmFallthroughs.get()),
                java.util.Map.entry("promotions", nc.promotions.get()),
                java.util.Map.entry("rejections", nc.rejections.get()),
                java.util.Map.entry("templateRegistrations", nc.templateRegistrations.get()),
                java.util.Map.entry("templateMatches", nc.templateMatches.get()));
    }

    public Set<String> namespaces() {
        return Set.copyOf(counters.keySet());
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
