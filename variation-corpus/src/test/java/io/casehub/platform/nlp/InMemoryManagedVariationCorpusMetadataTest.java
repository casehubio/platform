package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.VariationDetail;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryManagedVariationCorpusMetadataTest {

    @Test
    void registerWithSourceTracksMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.GENERATED, null);

        List<VariationDetail> details = corpus.variationDetailsOf("greet");
        assertEquals(2, details.size());
        assertTrue(details.stream().allMatch(d -> d.source() == VariationSource.GENERATED));
        assertTrue(details.stream().allMatch(d -> d.createdAt() != null));
    }

    @Test
    void registerWithoutSourceDefaultsToManual() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));

        List<VariationDetail> details = corpus.variationDetailsOf("greet");
        assertEquals(1, details.size());
        assertEquals(VariationSource.MANUAL, details.get(0).source());
    }

    @Test
    void variationDetailsOfUnknownCanonicalReturnsEmpty() {
        var corpus = new InMemoryManagedVariationCorpus();
        assertTrue(corpus.variationDetailsOf("nonexistent").isEmpty());
    }

    @Test
    void removeVariationClearsMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"), VariationSource.CONFIRMED, "user-1");
        corpus.remove("greet", "hello");
        assertTrue(corpus.variationDetailsOf("greet").isEmpty());
    }

    @Test
    void removeCanonicalClearsAllMetadata() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.MANUAL, null);
        corpus.removeCanonical("greet");
        assertTrue(corpus.variationDetailsOf("greet").isEmpty());
    }

    @Test
    void metadataPreservesOrigin() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"), VariationSource.TRANSFERRED, "household");
        var detail = corpus.variationDetailsOf("greet").get(0);
        assertEquals("household", detail.origin());
    }

    @Test
    void detailsOrderedByCreatedAt() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"), VariationSource.MANUAL, null);
        corpus.register("greet", Set.of("hi"), VariationSource.CONFIRMED, "user-1");
        List<VariationDetail> details = corpus.variationDetailsOf("greet");
        assertEquals(2, details.size());
        assertTrue(details.get(0).createdAt().compareTo(details.get(1).createdAt()) <= 0);
    }
}
