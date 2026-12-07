package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CaseFoldingTextNormaliserTest {

    private final CaseFoldingTextNormaliser normaliser = new CaseFoldingTextNormaliser();

    @Test
    void asciiUpperCase() {
        var result = normaliser.normalise("Hello World");
        assertEquals("hello world", result.canonical());
    }

    @Test
    void alreadyLowerCase() {
        var result = normaliser.normalise("hello");
        assertEquals("hello", result.canonical());
    }

    @Test
    void unicodeUmlauts() {
        var result = normaliser.normalise("Ä Ö Ü");
        assertEquals("ä ö ü", result.canonical());
    }

    @Test
    void accentedCharacters() {
        var result = normaliser.normalise("Café Résumé");
        assertEquals("café résumé", result.canonical());
    }

    @Test
    void emptyString() {
        var result = normaliser.normalise("");
        assertEquals("", result.canonical());
    }

    @Test
    void variantsAlwaysEmpty() {
        var result = normaliser.normalise("ANYTHING");
        assertTrue(result.variants().isEmpty());
    }

    @Test
    void implementsTextNormaliser() {
        assertInstanceOf(TextNormaliser.class, normaliser);
    }
}
