package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LlmClauseDecomposerTest {

    @Test
    void parsesValidDecomposition() {
        String json = """
                {"clauses": [
                    {"original": "Set the living room to 22", "reconstructed": "Set the living room to 22"},
                    {"original": "the bedroom to 18", "reconstructed": "Set the bedroom to 18"}
                ], "mode": "UNORDERED"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("Set the living room to 22 and the bedroom to 18");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().clauses().size());
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
        assertEquals("Set the bedroom to 18",
                result.get().clauses().get(1).reconstructedText());
    }

    @Test
    void returnsEmptyOnLlmFailure() {
        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> null, 30);

        var result = decomposer.decompose("some text");
        assertTrue(result.isEmpty());
    }

    @Test
    void returnsEmptyOnMalformedJson() {
        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> "not json", 30);

        var result = decomposer.decompose("some text");
        assertTrue(result.isEmpty());
    }

    @Test
    void returnsEmptyOnFewerThanTwoClauses() {
        String json = """
                {"clauses": [
                    {"original": "just one thing", "reconstructed": "just one thing"}
                ], "mode": "UNORDERED"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("just one thing");
        assertTrue(result.isEmpty());
    }

    @Test
    void returnsEmptyOnEmptyClauses() {
        String json = """
                {"clauses": [], "mode": "UNORDERED"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("something");
        assertTrue(result.isEmpty());
    }

    @Test
    void cachesResultPerText() {
        var callCount = new int[]{0};
        String json = """
                {"clauses": [
                    {"original": "a", "reconstructed": "do a"},
                    {"original": "b", "reconstructed": "do b"}
                ], "mode": "SEQUENTIAL"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> { callCount[0]++; return json; }, 30);

        decomposer.decompose("do a then do b");
        decomposer.decompose("do a then do b");
        assertEquals(1, callCount[0]);
    }

    @Test
    void stripsMarkdownCodeFences() {
        String json = """
                ```json
                {"clauses": [
                    {"original": "a", "reconstructed": "do a"},
                    {"original": "b", "reconstructed": "do b"}
                ], "mode": "UNORDERED"}
                ```""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("do a and do b");
        assertTrue(result.isPresent());
    }

    @Test
    void sequentialMode() {
        String json = """
                {"clauses": [
                    {"original": "transfer funds", "reconstructed": "transfer funds"},
                    {"original": "pay bill", "reconstructed": "pay bill"}
                ], "mode": "SEQUENTIAL"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("transfer funds then pay bill");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
    }

    @Test
    void unknownModeDefaultsToUnordered() {
        String json = """
                {"clauses": [
                    {"original": "a", "reconstructed": "do a"},
                    {"original": "b", "reconstructed": "do b"}
                ], "mode": "PARALLEL"}""";

        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> json, 30);

        var result = decomposer.decompose("do a and do b");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
    }

    @Test
    void returnsEmptyOnException() {
        var decomposer = new LlmClauseDecomposer(
                (sys, user, timeout) -> { throw new RuntimeException("boom"); }, 30);

        var result = decomposer.decompose("some text");
        assertTrue(result.isEmpty());
    }
}
