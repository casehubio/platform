package io.casehub.platform.nlp;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TemplateCollisionDetectorTest {

    @Test
    void noCollisionWhenNoTemplatesExist() {
        var registry = new DefaultVariationCorpusRegistry();
        var candidate = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));
        var collisions = TemplateCollisionDetector.detect(
                "banking", "transfer-funds", candidate.elements(), registry);
        assertTrue(collisions.isEmpty());
    }

    @Test
    void detectsCollisionWithSameSkeleton() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("banking", corpus);
        corpus.registerTemplate("send-money",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));

        var candidate = TemplatePatternParser.parse("wire-funds",
                "Transfer {sum} to {recipient}",
                Map.of("sum", "MONEY", "recipient", "TEXT"));

        var collisions = TemplateCollisionDetector.detect(
                "banking", "wire-funds", candidate.elements(), registry);
        assertEquals(1, collisions.size());
        assertEquals("send-money", collisions.get(0).collidingIntent());
    }

    @Test
    void noCollisionForSameIntent() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("banking", corpus);
        corpus.registerTemplate("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));

        var candidate = TemplatePatternParser.parse("transfer-funds",
                "Transfer {sum} to {recipient}",
                Map.of("sum", "MONEY", "recipient", "TEXT"));

        var collisions = TemplateCollisionDetector.detect(
                "banking", "transfer-funds", candidate.elements(), registry);
        assertTrue(collisions.isEmpty());
    }

    @Test
    void noCollisionWithDifferentSkeleton() {
        var registry = new DefaultVariationCorpusRegistry();
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("banking", corpus);
        corpus.registerTemplate("send-money",
                "Send {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));

        var candidate = TemplatePatternParser.parse("transfer-funds",
                "Transfer {amount} to {target}",
                Map.of("amount", "MONEY", "target", "TEXT"));

        var collisions = TemplateCollisionDetector.detect(
                "banking", "transfer-funds", candidate.elements(), registry);
        assertTrue(collisions.isEmpty());
    }
}
