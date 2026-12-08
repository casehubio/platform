package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryManagedVariationCorpus implements ManagedVariationCorpus {

    private final ConcurrentHashMap<String, Set<String>> canonicalToVariations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> surfaceToCanonical = new ConcurrentHashMap<>();
    private volatile Instant lastUpdated;

    @Override
    public Optional<String> lookup(String surfaceForm) {
        String canonical = surfaceToCanonical.get(surfaceForm);
        if (canonical != null) return Optional.of(canonical);
        if (canonicalToVariations.containsKey(surfaceForm)) return Optional.of(surfaceForm);
        return Optional.empty();
    }

    @Override
    public void register(String canonical, Set<String> variations) {
        canonicalToVariations.merge(canonical, new HashSet<>(variations), (existing, incoming) -> {
            synchronized (existing) {
                existing.addAll(incoming);
            }
            return existing;
        });
        surfaceToCanonical.put(canonical, canonical);
        for (String v : variations) {
            surfaceToCanonical.put(v, canonical);
        }
        lastUpdated = Instant.now();
    }

    @Override
    public Set<String> variationsOf(String canonical) {
        Set<String> vars = canonicalToVariations.get(canonical);
        if (vars == null) return Set.of();
        synchronized (vars) {
            return Set.copyOf(vars);
        }
    }

    @Override
    public int size() {
        return canonicalToVariations.size();
    }

    @Override
    public boolean remove(String canonical, String surfaceForm) {
        Set<String> vars = canonicalToVariations.get(canonical);
        if (vars == null) return false;
        boolean removed;
        synchronized (vars) {
            removed = vars.remove(surfaceForm);
        }
        if (removed) {
            surfaceToCanonical.remove(surfaceForm);
            lastUpdated = Instant.now();
        }
        return removed;
    }

    @Override
    public boolean removeCanonical(String canonical) {
        Set<String> vars = canonicalToVariations.remove(canonical);
        if (vars == null) return false;
        surfaceToCanonical.remove(canonical);
        synchronized (vars) {
            for (String v : vars) {
                surfaceToCanonical.remove(v);
            }
        }
        lastUpdated = Instant.now();
        return true;
    }

    @Override
    public Set<String> allCanonicals() {
        return Set.copyOf(canonicalToVariations.keySet());
    }

    @Override
    public Set<String> search(String query) {
        String lowerQuery = query.toLowerCase();
        Set<String> results = new HashSet<>();
        for (String canonical : canonicalToVariations.keySet()) {
            if (canonical.toLowerCase().contains(lowerQuery)) {
                results.add(canonical);
            }
        }
        for (var entry : surfaceToCanonical.entrySet()) {
            if (entry.getKey().toLowerCase().contains(lowerQuery)) {
                results.add(entry.getKey());
            }
        }
        return results;
    }

    @Override
    public Instant lastUpdated() {
        return lastUpdated;
    }
}
