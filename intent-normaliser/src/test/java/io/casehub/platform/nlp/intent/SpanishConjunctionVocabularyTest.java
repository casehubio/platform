package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpanishConjunctionVocabularyTest {

    private final SpanishConjunctionVocabulary vocab = new SpanishConjunctionVocabulary();

    @Test
    void languageIsEs() {
        assertEquals("es", vocab.language());
    }

    @Test
    void hasFiveConjunctions() {
        assertEquals(5, vocab.conjunctions().size());
    }

    @Test
    void yLuegoIsSequentialAndListedBeforeY() {
        var conjunctions = vocab.conjunctions();
        var yLuego = conjunctions.stream()
                .filter(e -> e.pattern().contains("y") && e.pattern().contains("luego"))
                .findFirst().orElseThrow();
        assertEquals(CompositionMode.SEQUENTIAL, yLuego.mode());

        int yLuegoIdx = conjunctions.indexOf(yLuego);
        int yIdx = -1;
        for (int i = 0; i < conjunctions.size(); i++) {
            if (conjunctions.get(i).pattern().contains("y")
                    && !conjunctions.get(i).pattern().contains("luego")
                    && !conjunctions.get(i).pattern().contains(",")) {
                yIdx = i;
            }
        }
        assertTrue(yLuegoIdx < yIdx,
                "\"y luego\" must appear before \"y\" for longest-match-first ordering");
    }
}
