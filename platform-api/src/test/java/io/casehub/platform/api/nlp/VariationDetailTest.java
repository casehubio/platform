package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VariationDetailTest {

    @Test
    void recordFields() {
        var detail = new VariationDetail("hello world", VariationSource.MANUAL,
                Instant.parse("2026-01-01T00:00:00Z"), null);
        assertEquals("hello world", detail.surfaceForm());
        assertEquals(VariationSource.MANUAL, detail.source());
        assertNull(detail.origin());
    }

    @Test
    void nullSurfaceFormThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail(null, VariationSource.MANUAL, Instant.now(), null));
    }

    @Test
    void nullSourceThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail("hello", null, Instant.now(), null));
    }

    @Test
    void nullCreatedAtThrows() {
        assertThrows(NullPointerException.class, () ->
            new VariationDetail("hello", VariationSource.MANUAL, null, null));
    }

    @Test
    void allSourceValues() {
        assertEquals(5, VariationSource.values().length);
        assertNotNull(VariationSource.valueOf("CONFIRMED"));
        assertNotNull(VariationSource.valueOf("GENERATED"));
        assertNotNull(VariationSource.valueOf("TRANSFERRED"));
        assertNotNull(VariationSource.valueOf("IMPORTED"));
    }

    @Test
    void usageFields() {
        var detail = new VariationDetail("hello", VariationSource.MANUAL,
                                         Instant.parse("2026-01-01T00:00:00Z"), null, 42,
                                         Instant.parse("2026-06-15T10:00:00Z"));
        assertEquals(42, detail.hitCount());
        assertEquals(Instant.parse("2026-06-15T10:00:00Z"), detail.lastHitAt());
    }

    @Test
    void lastHitAtNullable() {
        var detail = new VariationDetail("hello", VariationSource.MANUAL,
                                         Instant.now(), null, 0, null);
        assertNull(detail.lastHitAt());
        assertEquals(0, detail.hitCount());
    }

}
