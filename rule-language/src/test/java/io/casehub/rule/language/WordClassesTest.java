package io.casehub.rule.language;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates how word-class normalisation maps standard English
 * equivalences to canonical forms before clause matching.
 * <p>
 * Example: "the invoice total is greater than $10,000" and
 * "the invoice total is over $10,000" produce the same tokens after
 * normalisation, so they match the same clause shape.
 * <p>
 * This is step 2 of the check procedure (spec §5).
 * From experiments-round5.md §C: 20 equivalence pairs, contractions,
 * 4 ignorable words. No lemma matching.
 */
class WordClassesTest {

    // ── Comparison equivalences ─────────────────────────────────
    // All comparison wordings normalise to the schema's canonical forms:
    // "over", "under", "at least", "at most".

    @Nested
    class ComparisonEquivalences {

        @Test
        void moreThanBecomesOver() {
            var result = WordClasses.normalise(List.of(
                    "the", "total", "is", "more", "than", "$10,000"));
            assertTrue(result.contains("over"),
                    "'is more than' should become 'is over': " + result);
            assertFalse(result.contains("more"));
        }

        @Test
        void greaterThanBecomesOver() {
            var result = WordClasses.normalise(List.of(
                    "the", "total", "is", "greater", "than", "$10,000"));
            assertTrue(result.contains("over"),
                    "'is greater than' should become 'is over': " + result);
        }

        @Test
        void lessThanBecomesUnder() {
            var result = WordClasses.normalise(List.of(
                    "the", "score", "is", "less", "than", "500"));
            assertTrue(result.contains("under"),
                    "'is less than' should become 'is under': " + result);
        }

        @Test
        void exceedsBecomesIsOver() {
            var result = WordClasses.normalise(List.of(
                    "the", "total", "exceeds", "$10,000"));
            assertEquals(List.of("the", "total", "is", "over", "$10,000"), result);
        }

        @Test
        void equalsBecomesIs() {
            var result = WordClasses.normalise(List.of(
                    "the", "status", "equals", "overdue"));
            assertTrue(result.contains("is"),
                    "'equals' should become 'is': " + result);
            assertFalse(result.contains("equals"));
        }

        @Test
        void isEqualToBecomesIs() {
            var result = WordClasses.normalise(List.of(
                    "the", "total", "is", "equal", "to", "$5,000"));
            assertEquals(List.of("the", "total", "is", "$5,000"), result);
        }

        @Test
        void doesNotEqualBecomesIsNot() {
            var result = WordClasses.normalise(List.of(
                    "the", "status", "does", "not", "equal", "paid"));
            assertEquals(List.of("the", "status", "is", "not", "paid"), result);
        }
    }

    // ── Quantifier equivalences ─────────────────────────────────

    @Nested
    class QuantifierEquivalences {

        @Test
        void noFewerThanBecomesAtLeast() {
            var result = WordClasses.normalise(List.of(
                    "has", "no", "fewer", "than", "3", "invoices"));
            assertTrue(result.contains("at") && result.contains("least"),
                    "'no fewer than' should become 'at least': " + result);
        }

        @Test
        void notMoreThanBecomesAtMost() {
            var result = WordClasses.normalise(List.of(
                    "has", "not", "more", "than", "5", "orders"));
            assertTrue(result.contains("at") && result.contains("most"),
                    "'not more than' should become 'at most': " + result);
        }
    }

    // ── Contractions ────────────────────────────────────────────
    // Contractions expand to their full form so the clause shapes
    // only need to list the canonical words.

    @Nested
    class Contractions {

        @Test
        void isntExpandsToIsNot() {
            var result = WordClasses.normalise(List.of(
                    "the", "invoice", "isn't", "paid"));
            assertEquals(List.of("the", "invoice", "is", "not", "paid"), result);
        }

        @Test
        void doesntExpandsToDoesNot() {
            var result = WordClasses.normalise(List.of(
                    "the", "customer", "doesn't", "have", "invoices"));
            assertEquals(List.of("the", "customer", "does", "not", "have", "invoices"), result);
        }

        @Test
        void hasntExpandsToHasNot() {
            var result = WordClasses.normalise(List.of(
                    "the", "customer", "hasn't", "had", "a", "payment"));
            assertEquals(List.of("the", "customer", "has", "not", "had", "a", "payment"), result);
        }
    }

    // ── Ignorable words ─────────────────────────────────────────
    // These words carry no meaning in the context of a clause and
    // are silently removed.

    @Nested
    class IgnorableWords {

        @Test
        void pleaseIsRemoved() {
            var result = WordClasses.normalise(List.of(
                    "please", "suspend", "the", "customer"));
            assertFalse(result.contains("please"));
            assertEquals(List.of("suspend", "the", "customer"), result);
        }

        @Test
        void currentlyIsRemoved() {
            var result = WordClasses.normalise(List.of(
                    "the", "customer", "is", "currently", "suspended"));
            assertFalse(result.contains("currently"));
            assertEquals(List.of("the", "customer", "is", "suspended"), result);
        }
    }

    // ── Passthrough ──────────────────────────────────────────────
    // Words not in any equivalence set, contraction or ignorable
    // list pass through unchanged.

    @Nested
    class Passthrough {

        @Test
        void canonicalFormIsUnchanged() {
            var input = List.of("the", "invoice", "total", "is", "over", "$10,000");
            var result = WordClasses.normalise(input);
            assertEquals(input, result);
        }

        @Test
        void unknownWordPassesThrough() {
            var input = List.of("the", "foobar", "is", "overdue");
            var result = WordClasses.normalise(input);
            assertEquals(input, result);
        }

        @Test
        void tenseNotNormalised() {
            // Tense is NOT normalised by word classes — it stays as-is
            // and is rejected later by the checker (spec §8)
            var input = List.of("the", "invoice", "was", "overdue");
            var result = WordClasses.normalise(input);
            assertTrue(result.contains("was"),
                    "Tense words pass through (rejected later): " + result);
        }
    }
}
