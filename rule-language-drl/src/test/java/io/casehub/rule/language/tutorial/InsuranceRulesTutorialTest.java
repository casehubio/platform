package io.casehub.rule.language.tutorial;

import io.casehub.rule.language.*;
import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.ActionId;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.tree.Action;
import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.drl.*;
import io.casehub.rule.language.tutorial.model.*;
import org.junit.jupiter.api.*;
import org.kie.api.KieServices;
import org.kie.api.builder.Message;
import org.kie.api.runtime.Channel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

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
}
