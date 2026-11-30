package io.casehub.rule.language;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates how the pre-tokeniser prepares a line of schema-like English
 * for clause matching.
 * <p>
 * The pre-tokeniser turns a raw input line like
 * {@code "The Invoice's Total is over $10,000."}
 * into normalised tokens: {@code ["the", "invoice", "'s", "total", "is", "over", "$10,000"]}
 * — lower-cased, trailing full stop removed, possessive split, money kept as one token.
 * <p>
 * This is the first step of the check procedure (spec §5 step 1).
 */
class PreTokeniserTest {

    // ── Literal protection ──────────────────────────────────────
    // Quoted text, money, numbers, percentages, durations and
    // ISO dates must survive as single tokens so the clause
    // shapes can match them in one slot.

    @Nested
    class LiteralProtection {

        @Test
        void moneyAmountIsOneToken() {
            var tokens = PreTokeniser.tokenise("the total is over $10,000");
            assertTrue(tokens.contains("$10,000"),
                    "Money should be kept as a single token: " + tokens);
        }

        @Test
        void quotedTextIsOneToken() {
            var tokens = PreTokeniser.tokenise("the name is \"Acme Corp\"");
            assertTrue(tokens.contains("\"Acme Corp\""),
                    "Quoted text should stay together: " + tokens);
        }

        @Test
        void isoDateIsOneToken() {
            var tokens = PreTokeniser.tokenise("the date is 2026-01-15");
            assertTrue(tokens.contains("2026-01-15"),
                    "ISO date should be one token: " + tokens);
        }

        @Test
        void percentageIsOneToken() {
            var tokens = PreTokeniser.tokenise("the rate is over 15%");
            assertTrue(tokens.contains("15%"),
                    "Percentage should be one token: " + tokens);
        }

        @Test
        void plainNumberIsOneToken() {
            var tokens = PreTokeniser.tokenise("the score is under 500");
            assertTrue(tokens.contains("500"),
                    "Plain number should be one token: " + tokens);
        }

        @Test
        void hyphenatedTermIsOneToken() {
            var tokens = PreTokeniser.tokenise("the drop-off branch");
            assertTrue(tokens.contains("drop-off"),
                    "Hyphenated term should be one token: " + tokens);
        }
    }

    // ── Normalisation ───────────────────────────────────────────
    // After literal protection, the remaining tokens are normalised:
    // lower-cased, punctuation stripped, possessives split.

    @Nested
    class Normalisation {

        @Test
        void inputIsLowerCased() {
            var tokens = PreTokeniser.tokenise("The Invoice Total");
            assertTrue(tokens.contains("the"));
            assertTrue(tokens.contains("invoice"));
            assertTrue(tokens.contains("total"));
        }

        @Test
        void trailingFullStopIsRemoved() {
            var tokens = PreTokeniser.tokenise("the invoice is overdue.");
            assertFalse(tokens.stream().anyMatch(t -> t.endsWith(".")),
                    "No token should end with a full stop: " + tokens);
            assertTrue(tokens.contains("overdue"));
        }

        @Test
        void repeatedSpacesAreCollapsed() {
            var a = PreTokeniser.tokenise("the  invoice   total");
            var b = PreTokeniser.tokenise("the invoice total");
            assertEquals(a, b);
        }

        @Test
        void possessiveIsSplitIntoTwoTokens() {
            // "invoice's total" → ["invoice", "'s", "total"]
            var tokens = PreTokeniser.tokenise("the invoice's total");
            int idx = tokens.indexOf("invoice");
            assertTrue(idx >= 0, "Should have 'invoice': " + tokens);
            assertEquals("'s", tokens.get(idx + 1),
                    "Possessive marker should follow the noun: " + tokens);
        }

        @Test
        void aAnArePreserved() {
            // Articles are meaningful (introduce vs. refer)
            var tokens = PreTokeniser.tokenise("a customer has an overdue invoice");
            assertTrue(tokens.contains("a"));
            assertTrue(tokens.contains("an"));
        }
    }

    // ── Durations ───────────────────────────────────────────────
    // "90 days" becomes a single duration token so clause shapes
    // can capture it in one slot.

    @Nested
    class Durations {

        @Test
        void numberAndUnitMergeIntoDurationToken() {
            var tokens = PreTokeniser.tokenise("has had no payment in 90 days");
            assertTrue(tokens.contains("90 days"),
                    "Duration should be merged: " + tokens);
        }

        @Test
        void variousDurationUnitsAreMerged() {
            for (var unit : List.of("seconds", "minutes", "hours", "days", "weeks", "months", "years")) {
                var tokens = PreTokeniser.tokenise("within 7 " + unit);
                assertTrue(tokens.contains("7 " + unit),
                        "Duration '7 " + unit + "' should be merged: " + tokens);
            }
        }
    }

    // ── Labels ───────────────────────────────────────────────────
    // A single capital letter after a noun is a label: "order A"
    // The label is kept as its own token.

    @Nested
    class Labels {

        @Test
        void singleCapitalLetterAfterNounIsLabelToken() {
            var tokens = PreTokeniser.tokenise("an order A");
            assertTrue(tokens.contains("A"),
                    "Label should be preserved as uppercase: " + tokens);
        }

        @Test
        void labelIsNotLowerCased() {
            var tokens = PreTokeniser.tokenise("order A and order B");
            assertTrue(tokens.contains("A"));
            assertTrue(tokens.contains("B"));
        }
    }

    // ── End-to-end ──────────────────────────────────────────────

    @Nested
    class EndToEnd {

        @Test
        void fullClauseTokenisesCorrectly() {
            var tokens = PreTokeniser.tokenise(
                    "the customer has at least 3 overdue invoices");
            assertEquals(List.of("the", "customer", "has", "at", "least",
                    "3", "overdue", "invoices"), tokens);
        }

        @Test
        void comparisonWithMoneyTokenisesCorrectly() {
            var tokens = PreTokeniser.tokenise(
                    "the invoice total is over $10,000");
            assertEquals(List.of("the", "invoice", "total", "is", "over",
                    "$10,000"), tokens);
        }

        @Test
        void windowedPossessionTokenisesCorrectly() {
            var tokens = PreTokeniser.tokenise(
                    "the customer has had no payment in 90 days");
            assertEquals(List.of("the", "customer", "has", "had", "no",
                    "payment", "in", "90 days"), tokens);
        }
    }
}
