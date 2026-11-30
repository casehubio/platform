package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates how the lexicon is built from a model descriptor and how
 * it recognises type words, property phrases and enum values in rule text.
 * <p>
 * The lexicon is what lets the clause checker know that "invoice" is a type,
 * "credit score" is a property of Customer, and "overdue" is a value of
 * Invoice.status — all derived mechanically from the Java classes.
 */
class LexiconBuilderTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;

    @BeforeAll
    static void buildLexiconFromBillingModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
    }

    // ── Identifier splitting ─────────────────────────────────────
    // These are tested here because the splitter is what turns Java
    // identifiers into the words the lexicon stores.

    @Nested
    class IdentifierSplitting {

        @Test
        void camelCaseSplitsAtUpperCase() {
            assertEquals(List.of("credit", "score"),
                    IdentifierSplitter.split("creditScore"));
        }

        @Test
        void consecutiveUpperCaseIsAnAcronym() {
            // "HTML" stays together, "Parser" is a separate word
            assertEquals(List.of("html", "parser"),
                    IdentifierSplitter.split("HTMLParser"));
        }

        @Test
        void acronymInTheMiddle() {
            assertEquals(List.of("get", "html", "content"),
                    IdentifierSplitter.split("getHTMLContent"));
        }

        @Test
        void singleWordStaysAsIs() {
            assertEquals(List.of("name"), IdentifierSplitter.split("name"));
        }

        @Test
        void threeWordIdentifier() {
            assertEquals(List.of("last", "payment", "date"),
                    IdentifierSplitter.split("lastPaymentDate"));
        }
    }

    // ── Plurals ──────────────────────────────────────────────────
    // The lexicon needs both singular and plural forms of type words.

    @Nested
    class PluralForms {

        @Test
        void regularNounAddsS() {
            assertEquals("invoices", Plurals.plural("invoice"));
            assertEquals("customers", Plurals.plural("customer"));
            assertEquals("payments", Plurals.plural("payment"));
        }

        @Test
        void nounEndingInConsonantPlusYChangesToIes() {
            assertEquals("companies", Plurals.plural("company"));
            assertEquals("company", Plurals.singular("companies"));
        }

        @Test
        void nounEndingInSAddsEs() {
            assertEquals("statuses", Plurals.plural("status"));
        }

        @Test
        void irregularPluralsFromTheBuiltInTable() {
            assertEquals("people", Plurals.plural("person"));
            assertEquals("children", Plurals.plural("child"));
            assertEquals("men", Plurals.plural("man"));
        }

        @Test
        void sameFormPluralsSheepFishDeer() {
            assertEquals("fish", Plurals.plural("fish"));
            assertEquals("sheep", Plurals.plural("sheep"));
            assertEquals("deer", Plurals.plural("deer"));
        }

        @Test
        void singularFromRegularPlural() {
            assertEquals("invoice", Plurals.singular("invoices"));
            assertEquals("customer", Plurals.singular("customers"));
        }

        @Test
        void singularFromIrregularPlural() {
            assertEquals("person", Plurals.singular("people"));
            assertEquals("child", Plurals.singular("children"));
        }
    }

    // ── Lexicon lookups ──────────────────────────────────────────
    // After building, the lexicon answers "is this word a type / property /
    // value?" for the clause checker.

    @Nested
    class LexiconLookups {

        @Test
        void recognisesTypeWords() {
            assertTrue(lexicon.isTypeWord("customer"));
            assertTrue(lexicon.isTypeWord("invoice"));
            assertTrue(lexicon.isTypeWord("payment"));
        }

        @Test
        void rejectsUnknownTypeWord() {
            assertFalse(lexicon.isTypeWord("foobar"));
        }

        @Test
        void recognisesPropertyPhrases() {
            // Single-word property
            assertTrue(lexicon.isPropertyPhrase("total"));
            // Multi-word property (from "creditScore" → "credit score")
            assertTrue(lexicon.isPropertyPhrase("credit score"));
            assertTrue(lexicon.isPropertyPhrase("due date"));
            assertTrue(lexicon.isPropertyPhrase("last payment date"));
        }

        @Test
        void recognisesEnumValues() {
            // These come from InvoiceStatus.OVERDUE etc.
            assertTrue(lexicon.isEnumValue("overdue"));
            assertTrue(lexicon.isEnumValue("pending"));
            assertTrue(lexicon.isEnumValue("paid"));
            // And from CustomerStatus
            assertTrue(lexicon.isEnumValue("active"));
            assertTrue(lexicon.isEnumValue("suspended"));
        }

        @Test
        void enumValuesCanBeLookedUpByPropertyAndType() {
            var values = lexicon.enumValuesOf("status", "Invoice");
            assertNotNull(values);
            assertTrue(values.contains("overdue"));
            assertTrue(values.contains("pending"));
            assertTrue(values.contains("paid"));
        }
    }

    // ── Closest-word lookup ──────────────────────────────────────
    // When a word is not found, the diagnostic names the closest match.

    @Nested
    class ClosestWordLookup {

        @Test
        void misspeltValueFindsClosestByLevenshtein() {
            var candidates = List.of("overdue", "pending", "paid");
            var result = Lexicon.closest("overdew", candidates, 1);
            assertEquals(1, result.size());
            assertEquals("overdue", result.get(0));
        }

        @Test
        void closestReturnsMultipleOrderedByDistance() {
            // "paed" is distance 1 from "paid" and distance 2 from "paod"
            var candidates = List.of("overdue", "pending", "paid", "paod");
            var result = Lexicon.closest("paed", candidates, 2);
            assertEquals(2, result.size());
            assertEquals("paid", result.get(0));
        }

        @Test
        void exactMatchIsDistanceZero() {
            var result = Lexicon.closest("paid", List.of("paid", "pending"), 1);
            assertEquals("paid", result.get(0));
        }
    }
}
