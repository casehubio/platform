package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusApiTypesTest {

    @Test
    void managedVariationCorpusExtendsVariationCorpus() {
        assertTrue(VariationCorpus.class.isAssignableFrom(ManagedVariationCorpus.class));
    }

    @Test
    void corpusDescriptorRecordAccessors() {
        var d = new CorpusDescriptor("test", 10, 5, Instant.now());
        assertEquals("test", d.name());
        assertEquals(10, d.size());
        assertEquals(5, d.canonicalCount());
        assertNotNull(d.lastUpdated());
    }

    @Test
    void corpusStatsRecordAccessors() {
        var s = new CorpusStats("test", 10, 5, 25, Instant.now(), 0L);
        assertEquals("test", s.name());
        assertEquals(25, s.totalVariationCount());
    }

    @Test
    void variationEntryRecordAccessors() {
        var e = new VariationEntry("hello", Set.of("hi", "hey"));
        assertEquals("hello", e.canonical());
        assertEquals(2, e.variations().size());
    }

    @Test
    void variationEntryDefensivelyCopiesVariations() {
        var mutable = new java.util.HashSet<>(Set.of("hi"));
        var e = new VariationEntry("hello", mutable);
        mutable.add("hey");
        assertEquals(1, e.variations().size());
    }

    @Test
    void textNormaliserDescriptorRecordAccessors() {
        var d = new TextNormaliserDescriptor("case-folding", "CaseFoldingTextNormaliser");
        assertEquals("case-folding", d.name());
        assertEquals("CaseFoldingTextNormaliser", d.className());
    }
}
