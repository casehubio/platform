package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PendingVariationHandlerTest {

    @Test
    void submitBatchDelegatesToSubmit() {
        List<PendingVariation> received = new ArrayList<>();
        PendingVariationHandler handler = received::add;

        var v1 = new PendingVariation("c", "greet", "hi", VariationSource.MANUAL, null, Instant.now());
        var v2 = new PendingVariation("c", "greet", "hello", VariationSource.GENERATED, null, Instant.now());
        handler.submitBatch(List.of(v1, v2));

        assertEquals(2, received.size());
        assertEquals("hi", received.get(0).surfaceForm());
        assertEquals("hello", received.get(1).surfaceForm());
    }
}
