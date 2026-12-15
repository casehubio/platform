package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConjunctionVocabularyTest {

    @Test
    void conjunctionEntryRejectsNullPattern() {
        assertThrows(NullPointerException.class,
                () -> new ConjunctionVocabulary.ConjunctionEntry(null, CompositionMode.UNORDERED));
    }

    @Test
    void conjunctionEntryRejectsNullMode() {
        assertThrows(NullPointerException.class,
                () -> new ConjunctionVocabulary.ConjunctionEntry("\\s+and\\s+", null));
    }

    @Test
    void conjunctionEntryStoresValues() {
        var entry = new ConjunctionVocabulary.ConjunctionEntry("\\s+and\\s+", CompositionMode.UNORDERED);
        assertEquals("\\s+and\\s+", entry.pattern());
        assertEquals(CompositionMode.UNORDERED, entry.mode());
    }
}
