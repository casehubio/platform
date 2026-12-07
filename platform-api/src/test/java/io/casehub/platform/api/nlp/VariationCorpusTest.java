package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusTest {

    private final VariationCorpus corpus = new InlineCorpus();

    @Test
    void lookupUnknownReturnsEmpty() {
        assertEquals(Optional.empty(), corpus.lookup("unknown"));
    }

    @Test
    void registerAndLookupCanonical() {
        corpus.register("run", Set.of("running", "ran"));
        assertEquals(Optional.of("run"), corpus.lookup("running"));
        assertEquals(Optional.of("run"), corpus.lookup("ran"));
    }

    @Test
    void lookupCanonicalItself() {
        corpus.register("run", Set.of("running"));
        assertEquals(Optional.of("run"), corpus.lookup("run"));
    }

    @Test
    void variationsOfKnownCanonical() {
        corpus.register("run", Set.of("running", "ran"));
        assertEquals(Set.of("running", "ran"), corpus.variationsOf("run"));
    }

    @Test
    void variationsOfUnknownReturnsEmpty() {
        assertTrue(corpus.variationsOf("unknown").isEmpty());
    }

    @Test
    void sizeReflectsRegistrations() {
        assertEquals(0, corpus.size());
        corpus.register("run", Set.of("running"));
        assertEquals(1, corpus.size());
        corpus.register("walk", Set.of("walking"));
        assertEquals(2, corpus.size());
    }

    @Test
    void registerMergesVariations() {
        corpus.register("run", Set.of("running"));
        corpus.register("run", Set.of("ran"));
        assertTrue(corpus.variationsOf("run").containsAll(Set.of("running", "ran")));
        assertEquals(1, corpus.size());
    }

    /**
     * Minimal in-memory implementation for testing the SPI contract.
     */
    private static final class InlineCorpus implements VariationCorpus {
        private final java.util.Map<String, Set<String>> entries = new java.util.concurrent.ConcurrentHashMap<>();

        @Override
        public Optional<String> lookup(String surfaceForm) {
            for (var entry : entries.entrySet()) {
                if (entry.getKey().equals(surfaceForm) || entry.getValue().contains(surfaceForm)) {
                    return Optional.of(entry.getKey());
                }
            }
            return Optional.empty();
        }

        @Override
        public void register(String canonical, Set<String> variations) {
            entries.merge(canonical, new java.util.HashSet<>(variations),
                    (existing, incoming) -> { existing.addAll(incoming); return existing; });
        }

        @Override
        public Set<String> variationsOf(String canonical) {
            var v = entries.get(canonical);
            return v == null ? Set.of() : Set.copyOf(v);
        }

        @Override
        public int size() {
            return entries.size();
        }
    }
}
