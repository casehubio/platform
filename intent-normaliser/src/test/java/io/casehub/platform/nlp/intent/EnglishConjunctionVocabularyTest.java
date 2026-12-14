package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnglishConjunctionVocabularyTest {

    private final EnglishConjunctionVocabulary vocab = new EnglishConjunctionVocabulary();

    @Test
    void languageIsEn() {
        assertEquals("en", vocab.language());
    }

    @Test
    void hasFiveConjunctions() {
        assertEquals(5, vocab.conjunctions().size());
    }

    @Test
    void andThenIsSequentialAndListedBeforeAnd() {
        var conjunctions = vocab.conjunctions();
        var andThen = conjunctions.stream()
                .filter(e -> e.pattern().contains("and") && e.pattern().contains("then"))
                .findFirst().orElseThrow();
        assertEquals(CompositionMode.SEQUENTIAL, andThen.mode());

        int andThenIdx = conjunctions.indexOf(andThen);
        int andIdx = -1;
        for (int i = 0; i < conjunctions.size(); i++) {
            if (conjunctions.get(i).pattern().contains("and")
                    && !conjunctions.get(i).pattern().contains("then")
                    && !conjunctions.get(i).pattern().contains(",")) {
                andIdx = i;
            }
        }
        assertTrue(andThenIdx < andIdx,
                "\"and then\" must appear before \"and\" for longest-match-first ordering");
    }
}
