package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntacticClauseSplitterTest {

    private final SyntacticClauseSplitter splitter =
            new SyntacticClauseSplitter(List.of(new EnglishConjunctionVocabulary()));

    @Test
    void splitsOnAnd() {
        var result = splitter.split("turn on lights and lock the door", "en");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().clauses().size());
        assertEquals("turn on lights", result.get().clauses().get(0));
        assertEquals("lock the door", result.get().clauses().get(1));
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
    }

    @Test
    void splitsOnThen() {
        var result = splitter.split("transfer funds then pay bill", "en");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
    }

    @Test
    void splitsOnAndThenAsSequential() {
        var result = splitter.split("turn on lights and then lock the door", "en");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        assertEquals(2, result.get().clauses().size());
    }

    @Test
    void splitsOnAfterThat() {
        var result = splitter.split("check balance after that transfer funds", "en");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
    }

    @Test
    void splitsOnCommaAnd() {
        var result = splitter.split("turn on lights, and lock the door", "en");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.UNORDERED, result.get().mode());
    }

    @Test
    void threeClauseSplit() {
        var result = splitter.split("turn on lights and lock the door and set thermostat", "en");
        assertTrue(result.isPresent());
        assertEquals(3, result.get().clauses().size());
    }

    @Test
    void noConjunctionReturnsEmpty() {
        var result = splitter.split("turn on the lights", "en");
        assertTrue(result.isEmpty());
    }

    @Test
    void shortClauseReturnsEmpty() {
        var result = splitter.split("go and", "en");
        assertTrue(result.isEmpty());
    }

    @Test
    void mixedModeReturnsEmpty() {
        var result = splitter.split("transfer funds then pay bill and lock door", "en");
        assertTrue(result.isEmpty());
    }

    @Test
    void longestMatchFirst() {
        var result = splitter.split("do A and then do B", "en");
        assertTrue(result.isPresent());
        assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        assertEquals("do A", result.get().clauses().get(0));
        assertEquals("do B", result.get().clauses().get(1));
    }

    @Test
    void caseInsensitive() {
        var result = splitter.split("turn on lights AND lock the door", "en");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().clauses().size());
    }

    @Test
    void unknownLanguageReturnsEmpty() {
        var result = splitter.split("turn on lights and lock the door", "zz");
        assertTrue(result.isEmpty());
    }

    @Test
    void nullLanguageReturnsEmpty() {
        var result = splitter.split("turn on lights and lock the door", null);
        assertTrue(result.isEmpty());
    }


    @Nested
    class SpanishSplitting {

        private final SyntacticClauseSplitter splitter =
                new SyntacticClauseSplitter(List.of(
                        new EnglishConjunctionVocabulary(),
                        new SpanishConjunctionVocabulary()));

        @Test
        void splitsOnY() {
            var result = splitter.split("enciende las luces y cierra la puerta", "es");
            assertTrue(result.isPresent());
            assertEquals(2, result.get().clauses().size());
            assertEquals("enciende las luces", result.get().clauses().get(0));
            assertEquals("cierra la puerta", result.get().clauses().get(1));
            assertEquals(CompositionMode.UNORDERED, result.get().mode());
        }

        @Test
        void splitsOnEntonces() {
            var result = splitter.split("transfiere fondos entonces paga factura", "es");
            assertTrue(result.isPresent());
            assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        }

        @Test
        void splitsOnYLuego() {
            var result = splitter.split("enciende las luces y luego cierra la puerta", "es");
            assertTrue(result.isPresent());
            assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
            assertEquals(2, result.get().clauses().size());
        }

        @Test
        void splitsOnDespuesDeEso() {
            var result = splitter.split("revisa saldo después de eso transfiere fondos", "es");
            assertTrue(result.isPresent());
            assertEquals(CompositionMode.SEQUENTIAL, result.get().mode());
        }

        @Test
        void splitsOnCommaY() {
            var result = splitter.split("enciende las luces, y cierra la puerta", "es");
            assertTrue(result.isPresent());
            assertEquals(CompositionMode.UNORDERED, result.get().mode());
        }

        @Test
        void threeClauseSplit() {
            var result = splitter.split(
                    "enciende las luces y cierra la puerta y ajusta termostato", "es");
            assertTrue(result.isPresent());
            assertEquals(3, result.get().clauses().size());
        }

        @Test
        void mixedModeReturnsEmpty() {
            var result = splitter.split(
                    "transfiere fondos entonces paga factura y cierra puerta", "es");
            assertTrue(result.isEmpty());
        }

        @Test
        void englishConjunctionsDoNotMatchSpanish() {
            var result = splitter.split("enciende las luces and cierra la puerta", "es");
            assertTrue(result.isEmpty());
        }
    }
}
