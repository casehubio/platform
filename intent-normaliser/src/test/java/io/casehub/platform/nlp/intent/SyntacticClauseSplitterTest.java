package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SyntacticClauseSplitterTest {

    private final SyntacticClauseSplitter splitter = new SyntacticClauseSplitter();

    @Test
    void splitsOnAnd() {
        var result = splitter.split("turn on lights and lock the door");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().clauses().size());
        assertEquals("turn on lights", result.get().clauses().get(0));
        assertEquals("lock the door", result.get().clauses().get(1));
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
    }

    @Test
    void splitsOnThen() {
        var result = splitter.split("transfer funds then pay bill");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
    }

    @Test
    void splitsOnAndThenAsSequential() {
        var result = splitter.split("turn on lights and then lock the door");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        assertEquals(2, result.get().clauses().size());
    }

    @Test
    void splitsOnAfterThat() {
        var result = splitter.split("check balance after that transfer funds");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
    }

    @Test
    void splitsOnCommaAnd() {
        var result = splitter.split("turn on lights, and lock the door");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
    }

    @Test
    void threeClauseSplit() {
        var result = splitter.split("turn on lights and lock the door and set thermostat");
        assertTrue(result.isPresent());
        assertEquals(3, result.get().clauses().size());
    }

    @Test
    void noConjunctionReturnsEmpty() {
        var result = splitter.split("turn on the lights");
        assertTrue(result.isEmpty());
    }

    @Test
    void shortClauseReturnsEmpty() {
        var result = splitter.split("go and");
        assertTrue(result.isEmpty());
    }

    @Test
    void mixedModeReturnsEmpty() {
        var result = splitter.split("transfer funds then pay bill and lock door");
        assertTrue(result.isEmpty());
    }

    @Test
    void longestMatchFirst() {
        var result = splitter.split("do A and then do B");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        assertEquals("do A", result.get().clauses().get(0));
        assertEquals("do B", result.get().clauses().get(1));
    }

    @Test
    void caseInsensitive() {
        var result = splitter.split("turn on lights AND lock the door");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().clauses().size());
    }
}
