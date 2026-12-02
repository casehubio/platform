package io.casehub.rule.language.tutorial;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.RuleParseResult;
import io.casehub.rule.language.RuleParser;
import io.casehub.rule.language.api.ActionId;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.tree.Action;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.drl.DrlCompiler;
import io.casehub.rule.language.drl.DroolsTarget;
import io.casehub.rule.language.tutorial.model.Policyholder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Insurance Claims Tutorial
 *
 * This test class demonstrates end-to-end NLP rule authoring for an
 * insurance domain. Each test method is a chapter — read them in order.
 *
 * The pipeline: define a domain model in Java → write rules in structured
 * English → the checker verifies each condition against the model → the
 * compiler generates Drools DRL → Drools executes the rules against real
 * data and produces business outcomes.
 *
 * The insurance domain has four entity types:
 *   Policyholder — the person insured (root entity)
 *   Policy       — an insurance policy with premium and expiry
 *   Claim        — a filed insurance claim with amount and status
 *   Coverage     — a coverage line with type, limit, and deductible
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InsuranceRulesTutorialTest {

    static ModelDescriptor descriptor;
    static ClauseChecker checker;
    static RuleParser parser;
    static DroolsTarget target;

    @BeforeAll
    static void setup() {
        // Build the model descriptor from Java classes.
        // ReflectionModelProvider discovers types, properties, relations,
        // and enum values from the class structure.
        descriptor = new ReflectionModelProvider().build("insurance", Policyholder.class);

        // Build the clause checker — creates the lexicon and shape patterns.
        checker = ClauseChecker.forModel(descriptor);

        // Build the rule parser for full structured rule texts.
        parser = new RuleParser(descriptor);

        // DRL compilation target — ephemeral package for test rules.
        target = DroolsTarget.ephemeral("io.casehub.tutorial.rules");
    }

    // ── Chapter 1: The model is understood ─────────────────────

    @Test
    @Order(1)
    void buildModelAndChecker() {
        // The descriptor discovers all entity types reachable from
        // the root class (Policyholder) via List<T> getter methods.
        assertNotNull(descriptor.type("Policyholder"));
        assertNotNull(descriptor.type("Policy"));
        assertNotNull(descriptor.type("Claim"));
        assertNotNull(descriptor.type("Coverage"));
        assertNotNull(checker);
    }

    // ── Chapter 2: Natural language conditions are accepted ────

    @Test
    @Order(2)
    void checkClausesAreAccepted() {
        var root = descriptor.type("Policyholder");

        // COUNT aggregate — "how many denied claims does this person have?"
        var count = checker.check(
                "the number of denied claims of the policyholder is over 3", root);
        assertInstanceOf(ClauseResult.Accepted.class, count,
                "COUNT aggregate should be accepted: " + count);

        // HIGHEST aggregate — "what's the largest single claim?"
        var highest = checker.check(
                "the highest claim amount of the policyholder is over $50,000", root);
        assertInstanceOf(ClauseResult.Accepted.class, highest,
                "HIGHEST aggregate should be accepted: " + highest);

        // Possession + enum — "does this person have an expired policy?"
        var expired = checker.check(
                "the policyholder has an expired policy", root);
        assertInstanceOf(ClauseResult.Accepted.class, expired,
                "Possession with enum filter should be accepted: " + expired);

        // SUM aggregate — "what's the total coverage?"
        var sum = checker.check(
                "the sum of the coverage limit of the policyholder is under $100,000", root);
        assertInstanceOf(ClauseResult.Accepted.class, sum,
                "SUM aggregate should be accepted: " + sum);

        // Simple comparison — "is the risk score above a threshold?"
        var risk = checker.check(
                "the risk score is over 800", root);
        assertInstanceOf(ClauseResult.Accepted.class, risk,
                "Simple comparison should be accepted: " + risk);
    }
// ── Chapter 3: Rules compile to DRL ───────────────────────

    @Test
    @Order(3)
    void compileRulesToDrl() {
        // Each rule is written in structured English. The parser checks the
        // conditions against the model, the compiler translates to Drools
        // Rule Language. The generated DRL is what runs in production.

        String suspiciousDrl = compileRule(
                "Rule: flag suspicious claimant\n"
                + "When all of the following hold:\n"
                + "- the number of denied claims of the policyholder is over 3\n"
                + "then:\n"
                + "- flag-suspicious",
                "flag-suspicious");
        assertTrue(suspiciousDrl.contains("accumulate"),
                   "COUNT rule should produce an accumulate block:\n" + suspiciousDrl);

        String highValueDrl = compileRule(
                "Rule: high value claim review\n"
                + "When all of the following hold:\n"
                + "- the highest claim amount of the policyholder is over $50,000\n"
                + "then:\n"
                + "- require-manual-review",
                "require-manual-review");
        assertTrue(highValueDrl.contains("max"),
                   "HIGHEST rule should use max() accumulate function:\n" + highValueDrl);

        String underInsuredDrl = compileRule(
                "Rule: under insured warning\n"
                + "When all of the following hold:\n"
                + "- the sum of the coverage limit of the policyholder is under $100,000\n"
                + "then:\n"
                + "- coverage-gap-warning",
                "coverage-gap-warning");
        assertTrue(underInsuredDrl.contains("sum"),
                   "SUM rule should use sum() accumulate function:\n" + underInsuredDrl);
    }

    // Helper: parse a rule, add the action, compile to DRL.
    // The parser handles structural parsing and clause checking.
    // Actions are added manually — the parser doesn't handle them yet.
    private String compileRule(String ruleText, String actionId) {
        var result = parser.parseRule(ruleText);
        assertInstanceOf(RuleParseResult.Accepted.class, result,
                         "Rule should parse successfully: " + result);
        var parsed = ((RuleParseResult.Accepted) result).tree();
        var withAction = new RuleTree(parsed.name(), parsed.conditions(),
                                      List.of(new Action(new ActionId(actionId), Map.of())),
                                      parsed.sourceText());
        return DrlCompiler.compile(withAction, target, descriptor);
    }

}
