package io.casehub.platform.nlp.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntentMetricsMissTest {

    @Test
    void recordMissIncrements() {
        var metrics = new IntentMetrics();
        metrics.recordMiss("banking");
        metrics.recordMiss("banking");
        assertEquals(2, metrics.missCount("banking"));
    }

    @Test
    void missCountZeroForUnknownNamespace() {
        var metrics = new IntentMetrics();
        assertEquals(0, metrics.missCount("unknown"));
    }

    @Test
    void coverageScoreAllMechanical() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMechanicalResolve("banking");
        assertEquals(1.0, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreWithMisses() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("banking");
        assertEquals(0.5, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreWithLlmFallthrough() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordLlmFallthrough("banking");
        metrics.recordMiss("banking");
        assertEquals(0.333, metrics.coverageScore("banking"), 0.01);
    }

    @Test
    void coverageScoreIncludesTemplateMatches() {
        var metrics = new IntentMetrics();
        metrics.recordTemplateMatch("banking");
        metrics.recordMiss("banking");
        assertEquals(0.5, metrics.coverageScore("banking"), 0.001);
    }

    @Test
    void coverageScoreNoQueriesReturnsOne() {
        var metrics = new IntentMetrics();
        assertEquals(1.0, metrics.coverageScore("empty"), 0.001);
    }

    @Test
    void snapshotIncludesMisses() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("banking");
        var snap = metrics.snapshot("banking");
        assertEquals(1L, snap.get("misses"));
    }

    @Test
    void namespacesIncludesMissOnlyNamespaces() {
        var metrics = new IntentMetrics();
        metrics.recordMechanicalResolve("banking");
        metrics.recordMiss("retail");

        var namespaces = metrics.namespaces();
        assertTrue(namespaces.contains("banking"));
        assertTrue(namespaces.contains("retail"),
                   "miss-only namespace should be included");
    }

    @Test
    void snapshotReturnsMissCountForMissOnlyNamespace() {
        var metrics = new IntentMetrics();
        metrics.recordMiss("retail");
        metrics.recordMiss("retail");

        var snap = metrics.snapshot("retail");
        assertFalse(snap.isEmpty(), "snapshot should not be empty for miss-only namespace");
        assertEquals(2L, snap.get("misses"));
        assertEquals(0L, snap.get("mechanicalResolves"));
    }
}
