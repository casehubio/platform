package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.PendingVariation;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class NoOpPendingVariationHandlerTest {

    @Test
    void submitRegistersDirectly() {
        var corpus = new StubCorpus();
        var registry = new StubRegistry();
        registry.register("test-corpus", corpus);

        var handler = new NoOpPendingVariationHandler(registry);
        handler.submit(new PendingVariation("test-corpus", "greet", "hello",
                VariationSource.CONFIRMED, "user-1", Instant.now()));

        assertEquals(Set.of("hello"), corpus.variationsOf("greet"));
    }

    @Test
    void submitUnknownCorpusIsNoOp() {
        var registry = new StubRegistry();
        var handler = new NoOpPendingVariationHandler(registry);
        handler.submit(new PendingVariation("missing", "greet", "hello",
                VariationSource.MANUAL, null, Instant.now()));
    }

    private static class StubRegistry implements VariationCorpusRegistry {
        private final ConcurrentHashMap<String, ManagedVariationCorpus> map = new ConcurrentHashMap<>();
        @Override public void register(String name, ManagedVariationCorpus corpus) { map.put(name, corpus); }
        @Override public Optional<ManagedVariationCorpus> resolve(String name) { return Optional.ofNullable(map.get(name)); }
        @Override public Map<String, ManagedVariationCorpus> discover() { return Map.copyOf(map); }
        @Override public boolean deregister(String name) { return map.remove(name) != null; }
    }

    private static class StubCorpus implements ManagedVariationCorpus {
        private final ConcurrentHashMap<String, Set<String>> data = new ConcurrentHashMap<>();
        @Override public Optional<String> lookup(String sf) { return Optional.empty(); }
        @Override public void register(String c, Set<String> v) { data.merge(c, new java.util.HashSet<>(v), (a, b) -> { a.addAll(b); return a; }); }
        @Override public Set<String> variationsOf(String c) { return data.getOrDefault(c, Set.of()); }
        @Override public int size() { return data.size(); }
        @Override public boolean remove(String c, String sf) { return false; }
        @Override public boolean removeCanonical(String c) { return false; }
        @Override public Set<String> allCanonicals() { return data.keySet(); }
        @Override public Set<String> search(String q) { return Set.of(); }
        @Override public Instant lastUpdated() { return null; }
    }
}
