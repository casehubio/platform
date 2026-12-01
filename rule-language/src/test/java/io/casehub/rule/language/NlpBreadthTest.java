package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.*;

class NlpBreadthTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            // ── Comparison: variations on the same structure ──
            "the invoice total is over $10,000                      | Invoice",
            "the invoice total is at least $5,000                   | Invoice",
            "the invoice total is under $1,000                     | Invoice",
            "the invoice total is at most $500                     | Invoice",
            "the customer credit score is over 700                 | Customer",
            "the customer credit score is under 500                | Customer",
            "the customer credit score is at least 600             | Customer",

            // ── Comparison: between ──
            "the invoice total is between $1,000 and $5,000        | Invoice",

            // ── State: enum value checks ──
            "the invoice is overdue                                | Invoice",
            "the invoice is paid                                   | Invoice",
            "the invoice is pending                                | Invoice",
            "the invoice is not overdue                            | Invoice",
            "the invoice is not paid                               | Invoice",
            "the customer is active                                | Customer",
            "the customer is suspended                             | Customer",
            "the customer is not active                            | Customer",

            // ── Possession: existential ──
            "the customer has an overdue invoice                   | Customer",
            "the customer has a pending invoice                    | Customer",
            "the customer has an invoice                           | Customer",

            // ── Possession: negation ──
            "the customer has no overdue invoices                  | Customer",
            "the customer has no pending invoices                  | Customer",
            "the customer has no invoices                          | Customer",

            // ── Possession: counted ──
            "the customer has at least 3 overdue invoices          | Customer",
            "the customer has at most 5 invoices                   | Customer",
            "the customer has exactly 1 payment                   | Customer",

            // ── Windowed possession ──
            "the customer has had no payment in 90 days            | Customer",
            "the customer has had a payment in 30 days             | Customer",

            // ── Date: against now ──
            "the invoice due date is more than 30 days ago         | Invoice",
            "the invoice due date is within the last 7 days        | Invoice",
            "the invoice due date is within the next 14 days       | Invoice",

            // ── Date: relative ──
            "the invoice due date is before the payment date       | Customer",
            "the invoice due date is after the payment date        | Customer",

            // ── Date: distance ──
            "the invoice due date is within 7 days of the payment date | Customer",

            // ── Change: threshold crossing ──
            "the customer credit score drops below 500             | Customer",
            "the customer credit score rises above 700             | Customer",
    })
    void clause_accepted(String clause, String rootType) {
        var result = checker.check(clause.trim(), billing.type(rootType.trim()));
        assertInstanceOf(ClauseResult.Accepted.class, result,
                "Should accept: '" + clause.trim() + "' → " + result);
    }

    @Test
    void breadth_summary() {
        var categories = new LinkedHashMap<String, java.util.List<String>>();
        categories.put("Comparison (>, <, >=, <=, =, !=)", java.util.List.of(
                "the invoice total is over $10,000",
                "the invoice total is under $1,000",
                "the invoice total is at least $5,000",
                "the invoice total is at most $500",
                "the customer credit score is over 700"));
        categories.put("Range", java.util.List.of(
                "the invoice total is between $1,000 and $5,000"));
        categories.put("State (enum value)", java.util.List.of(
                "the invoice is overdue",
                "the invoice is paid",
                "the invoice is not overdue",
                "the customer is active",
                "the customer is suspended"));
        categories.put("Possession (has/has no)", java.util.List.of(
                "the customer has an overdue invoice",
                "the customer has no pending invoices",
                "the customer has at least 3 overdue invoices"));
        categories.put("Windowed possession", java.util.List.of(
                "the customer has had no payment in 90 days",
                "the customer has had a payment in 30 days"));
        categories.put("Date (against now)", java.util.List.of(
                "the invoice due date is more than 30 days ago",
                "the invoice due date is within the last 7 days",
                "the invoice due date is within the next 14 days"));
        categories.put("Date (relative)", java.util.List.of(
                "the invoice due date is before the payment date",
                "the invoice due date is after the payment date"));
        categories.put("Date distance", java.util.List.of(
                "the invoice due date is within 7 days of the payment date"));
        categories.put("Change detection", java.util.List.of(
                "the customer credit score drops below 500",
                "the customer credit score rises above 700"));

        int total = 0, accepted = 0;
        var results = new StringBuilder();
        results.append("\n=== NLP BREADTH COVERAGE ===\n\n");

        for (var entry : categories.entrySet()) {
            results.append(entry.getKey()).append(":\n");
            for (var clause : entry.getValue()) {
                total++;
                String rootType = clause.contains("customer") || clause.contains("payment")
                        ? "Customer" : "Invoice";
                if (clause.contains("payment amount")) rootType = "Payment";
                var r = checker.check(clause, billing.type(rootType));
                boolean ok = r instanceof ClauseResult.Accepted;
                if (ok) accepted++;
                results.append("  ").append(ok ? "✓" : "✗").append(" ").append(clause).append("\n");
            }
            results.append("\n");
        }

        results.append("Total: ").append(accepted).append("/").append(total).append(" accepted\n");
        System.out.println(results);

        assertTrue(accepted > total * 0.8, "Should accept at least 80% of breadth examples");
    }
}
