package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VariationLookupResultTest {

    @Test
    void literalMatchCarriesCanonical() {
        VariationLookupResult result = new VariationLookupResult.LiteralMatch("transfer-funds");
        assertInstanceOf(VariationLookupResult.LiteralMatch.class, result);
        assertEquals("transfer-funds", ((VariationLookupResult.LiteralMatch) result).canonical());
    }

    @Test
    void templateMatchCarriesCanonicalAndFields() {
        var fields = Map.of("amount", "£100", "source", "A");
        VariationLookupResult result = new VariationLookupResult.TemplateMatch("transfer-funds", fields);
        assertInstanceOf(VariationLookupResult.TemplateMatch.class, result);
        assertEquals("transfer-funds", ((VariationLookupResult.TemplateMatch) result).canonical());
        assertEquals(fields, ((VariationLookupResult.TemplateMatch) result).extractedFields());
    }

    @Test
    void exhaustiveSwitchCompiles() {
        VariationLookupResult result = new VariationLookupResult.LiteralMatch("x");
        String canonical = switch (result) {
            case VariationLookupResult.LiteralMatch l -> l.canonical();
            case VariationLookupResult.TemplateMatch t -> t.canonical();
        };
        assertEquals("x", canonical);
    }

    @Test
    void literalMatchRejectsNull() {
        assertThrows(NullPointerException.class, () -> new VariationLookupResult.LiteralMatch(null));
    }

    @Test
    void templateMatchRejectsNullCanonical() {
        assertThrows(NullPointerException.class,
                () -> new VariationLookupResult.TemplateMatch(null, Map.of()));
    }

    @Test
    void templateMatchNullFieldsBecomesEmptyMap() {
        var result = new VariationLookupResult.TemplateMatch("x", null);
        assertEquals(Map.of(), result.extractedFields());
    }

    @Test
    void templateMatchFieldsAreImmutable() {
        var fields = new java.util.HashMap<String, String>();
        fields.put("a", "1");
        var result = new VariationLookupResult.TemplateMatch("x", fields);
        assertThrows(UnsupportedOperationException.class,
                () -> result.extractedFields().put("b", "2"));
    }
}
