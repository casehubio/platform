package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JaccardSimilarityFunctionTest {

    private final JaccardSimilarityFunction wordLevel = JaccardSimilarityFunction.wordLevel();
    private final JaccardSimilarityFunction charBigram = JaccardSimilarityFunction.charNgram(2);

    @Test
    void identicalStringsScoreOne() {
        assertEquals(1.0, wordLevel.score("hello world", "hello world"));
    }

    @Test
    void completelyDisjointScoreZero() {
        assertEquals(0.0, wordLevel.score("hello world", "foo bar"));
    }

    @Test
    void partialOverlap() {
        double score = wordLevel.score("the quick brown fox", "the lazy brown dog");
        assertTrue(score > 0.0 && score < 1.0,
                "Expected partial overlap, got " + score);
    }

    @Test
    void symmetricScores() {
        double ab = wordLevel.score("hello world", "world hello goodbye");
        double ba = wordLevel.score("world hello goodbye", "hello world");
        assertEquals(ab, ba);
    }

    @Test
    void emptyStringsScoreOne() {
        assertEquals(1.0, wordLevel.score("", ""));
    }

    @Test
    void oneEmptyOneNotScoresZero() {
        assertEquals(0.0, wordLevel.score("hello", ""));
        assertEquals(0.0, wordLevel.score("", "hello"));
    }

    @Test
    void charBigramIdentical() {
        assertEquals(1.0, charBigram.score("hello", "hello"));
    }

    @Test
    void charBigramPartialOverlap() {
        double score = charBigram.score("hello", "helly");
        assertTrue(score > 0.0 && score < 1.0,
                "Expected partial overlap for char bigrams, got " + score);
    }

    @Test
    void singleWordScoresCorrectly() {
        assertEquals(1.0, wordLevel.score("hello", "hello"));
        assertEquals(0.0, wordLevel.score("hello", "world"));
    }

    @Test
    void implementsSimilarityFunction() {
        assertInstanceOf(SimilarityFunction.class, wordLevel);
    }

    @Test
    void shingleSizeMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> JaccardSimilarityFunction.charNgram(0));
    }

    @Test
    void wordLevelOverlapScore() {
        // "a b c" vs "b c d" → intersection={b,c}, union={a,b,c,d} → 2/4 = 0.5
        assertEquals(0.5, wordLevel.score("a b c", "b c d"), 0.001);
    }
}
