package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ManagementRecordsTest {

    @Test
    void managedVariationEntryDefensiveCopy() {
        var details = new java.util.ArrayList<>(List.of(
            new VariationDetail("hi", VariationSource.MANUAL, Instant.now(), null)));
        var entry = new ManagedVariationEntry("greet", details);
        details.add(new VariationDetail("hello", VariationSource.GENERATED, Instant.now(), null));
        assertEquals(1, entry.variations().size());
    }

    @Test
    void templateDetailDefensiveCopy() {
        var types = new java.util.HashMap<>(Map.of("amount", "MONEY"));
        var td = new TemplateDetail("transfer", "Transfer {amount}", types);
        types.put("extra", "TEXT");
        assertFalse(td.fieldTypes().containsKey("extra"));
    }

    @Test
    void bulkImportResultDefensiveCopy() {
        var errors = new java.util.ArrayList<>(List.of("line 3: bad format"));
        var result = new BulkImportResult(10, 7, 1, 1, 1, errors);
        errors.add("extra");
        assertEquals(1, result.errorDetails().size());
    }

    @Test
    void pendingVariationNullChecks() {
        assertThrows(NullPointerException.class, () ->
            new PendingVariation(null, "greet", "hi", VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", null, "hi", VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", null, VariationSource.MANUAL, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", "hi", null, null, Instant.now()));
        assertThrows(NullPointerException.class, () ->
            new PendingVariation("corpus", "greet", "hi", VariationSource.MANUAL, null, null));
    }
}
