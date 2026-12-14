package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusServiceDeadVariationsTest {

    @Test
    void deadVariationsReturnsZeroHitsPastThreshold() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"));
        corpus.lookup("hello");
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        List<VariationDetail> dead = service.deadVariations("test", Optional.of(0));
        assertEquals(1, dead.size());
        assertEquals("hi", dead.get(0).surfaceForm());
        assertEquals(0, dead.get(0).hitCount());
    }

    @Test
    void deadVariationsExcludesRecentlyCreated() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        List<VariationDetail> dead = service.deadVariations("test", Optional.empty());
        assertTrue(dead.isEmpty());
    }

    @Test
    void deadVariationsExcludesHitVariations() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        corpus.lookup("hello");
        registry.register("test", corpus);

        var service = new VariationCorpusService(registry, List.of(), v -> {});
        List<VariationDetail> dead = service.deadVariations("test", Optional.of(0));
        assertTrue(dead.isEmpty());
    }
}
