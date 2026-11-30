package io.casehub.rule.language;

import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression guard for the clause checker, drawn from the experiment rounds.
 * <p>
 * Each row in {@code regression/clauses.tsv} is a clause that the checker
 * must accept or reject. The expected outcome was established during the
 * experiments and must not change as the implementation evolves.
 * <p>
 * <b>What this corpus covers</b> (examples from the billing model):
 * <ul>
 *   <li><b>Comparison</b> — {@code the invoice total is over $10,000},
 *       with all operators (over, under, at least, at most, between, is, is not)</li>
 *   <li><b>Word-class equivalences</b> — {@code more than}, {@code exceeds},
 *       {@code greater than} all producing the same tree as {@code over}</li>
 *   <li><b>State</b> — {@code the invoice is overdue}, {@code is not paid}</li>
 *   <li><b>Possession and counts</b> — {@code has an overdue invoice},
 *       {@code has at least 3 overdue invoices}</li>
 *   <li><b>Windowed possession</b> — {@code has had no payment in 90 days}</li>
 *   <li><b>Date comparisons</b> — {@code the due date is more than 30 days ago}</li>
 *   <li><b>Change clauses</b> — {@code the invoice becomes paid} (tree only)</li>
 *   <li><b>Rejections</b> — unknown words, misspelt values, empty input, tense</li>
 * </ul>
 * <p>
 * To add a new regression case: append a line to {@code regression/clauses.tsv}.
 * Lines starting with {@code #} are comments.
 */
class RegressionCorpusTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;

    @BeforeAll
    static void buildBillingChecker() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
    }

    /**
     * A single row from the regression corpus.
     */
    record CorpusRow(String id, String model, String rootType, String text, String expected) {
        @Override
        public String toString() {
            return id + ": \"" + text + "\" → " + expected;
        }
    }

    /**
     * Load the regression corpus from the TSV resource.
     */
    static Stream<Named<CorpusRow>> loadCorpus() {
        var rows = new ArrayList<Named<CorpusRow>>();
        try (var reader = new BufferedReader(new InputStreamReader(
                RegressionCorpusTest.class.getResourceAsStream("/regression/clauses.tsv"),
                StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (header) { header = false; continue; } // skip header
                String[] parts = line.split("\t", -1);
                if (parts.length < 5) continue;
                var row = new CorpusRow(parts[0], parts[1], parts[2], parts[3], parts[4]);
                rows.add(Named.of(row.toString(), row));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load regression corpus", e);
        }
        return rows.stream();
    }

    // ── The parameterised regression test ───────────────────────
    // Each row is checked against the billing model.

    @ParameterizedTest(name = "{0}")
    @MethodSource("loadCorpus")
    void clauseMatchesExpectedOutcome(CorpusRow row) {
        var rootType = billing.type(row.rootType());
        assertNotNull(rootType, "Unknown root type: " + row.rootType());

        var result = checker.check(row.text(), rootType);

        switch (row.expected()) {
            case "ACCEPT" -> assertInstanceOf(ClauseResult.Accepted.class, result,
                    row.id() + " expected ACCEPT but got " + describeResult(result));
            case "REJECT" -> assertInstanceOf(ClauseResult.Rejected.class, result,
                    row.id() + " expected REJECT but got " + describeResult(result));
            case "AMBIGUOUS" -> assertInstanceOf(ClauseResult.Ambiguous.class, result,
                    row.id() + " expected AMBIGUOUS but got " + describeResult(result));
            default -> fail("Unknown expected outcome: " + row.expected());
        }
    }

    private static String describeResult(ClauseResult result) {
        return switch (result) {
            case ClauseResult.Accepted a -> "ACCEPT: " + a.canonicalText();
            case ClauseResult.Rejected r -> "REJECT: " + r.diagnostic().reason()
                    + " (" + r.diagnostic().token() + ")";
            case ClauseResult.Ambiguous m -> "AMBIGUOUS: " + m.readings().size() + " readings";
        };
    }

    // ── Inline examples showing what the fixtures exercise ──────
    // These duplicate a few corpus rows as explicit tests for readability.

    @Nested
    class InlineExamples {

        @Test
        void comparisonWithMoney_invoiceTotalOverTenThousand() {
            // CMP-01 from the corpus: the simplest comparison clause
            var result = checker.check("the invoice total is over $10,000", billing.type("Invoice"));
            assertInstanceOf(ClauseResult.Accepted.class, result);
        }

        @Test
        void stateCheck_invoiceIsOverdue() {
            // ST-01: checking an enum value
            var result = checker.check("the invoice is overdue", billing.type("Invoice"));
            assertInstanceOf(ClauseResult.Accepted.class, result);
        }

        @Test
        void possessionCount_customerHasAtLeastThreeOverdueInvoices() {
            // POS-03: a count with a state filter
            var result = checker.check("the customer has at least 3 overdue invoices",
                    billing.type("Customer"));
            assertInstanceOf(ClauseResult.Accepted.class, result);
        }

        @Test
        void windowedPossession_noPaymentInNinetyDays() {
            // WIN-01: a time-windowed absence check
            var result = checker.check("the customer has had no payment in 90 days",
                    billing.type("Customer"));
            assertInstanceOf(ClauseResult.Accepted.class, result);
        }

        @Test
        void unknownWordIsRejected() {
            // REJ-01: an unknown word gives a rejection with a diagnostic
            var result = checker.check("the invoice frobnicates", billing.type("Invoice"));
            assertInstanceOf(ClauseResult.Rejected.class, result);
        }
    }
}
