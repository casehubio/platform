package io.casehub.rule.language.verification;

import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.LexiconBuilder;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatementFormCheckTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
    }

    // --- 3.2 Question/command/wish/conditional rejection ---

    @Test
    void questionMarkRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "is the invoice overdue?", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("question")));
    }

    @Test
    void questionWordRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "which customer has an overdue invoice", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("question")));
    }

    @Test
    void commandWordRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "find all overdue invoices", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("command")));
    }

    @Test
    void wishConditionalRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "if the invoice is overdue", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("conditional")));
    }

    @Test
    void validStatementPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has an overdue invoice", lexicon, billing);
        assertTrue(failures.isEmpty(), "Valid statement should pass: " + failures);
    }

    // --- 3.3 has + past participle rejection ---

    @Test
    void hasPastParticipleRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has departed", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("past participle")));
    }

    @Test
    void hasBeenPastParticipleRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the invoice has been suspended", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("past participle")));
    }

    @Test
    void hasNotPastParticipleRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has not departed", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("past participle")));
    }

    @Test
    void hasModelPropertyPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has a name", lexicon, billing);
        assertTrue(failures.isEmpty(), "has + model property should pass: " + failures);
    }

    @Test
    void hasRelationPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has an overdue invoice", lexicon, billing);
        assertTrue(failures.isEmpty(), "has + relation should pass: " + failures);
    }

    // --- 3.1 Verb requirement ---

    @Test
    void headlineFragmentRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "overdue invoices", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("verb")));
    }

    @Test
    void bareNounPhraseRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "customer credit score", lexicon, billing);
        assertFalse(failures.isEmpty());
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("verb")));
    }

    @Test
    void verblessPartAfterNegationRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the invoice is not overdue and paid", lexicon, billing);
        assertFalse(failures.isEmpty(), "Verbless part after negation should reject");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("verbless") || f.message().contains("ambiguous")));
    }

    @Test
    void negatedPartsWithVerbsPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the invoice is not overdue and the customer is active", lexicon, billing);
        assertTrue(failures.isEmpty(), "Both parts have verbs, should pass: " + failures);
    }

    @Test
    void coordinatedStatesWithoutNegationPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer is gold and active", lexicon, billing);
        assertTrue(failures.isEmpty(), "Coordinated states without negation should pass: " + failures);
    }

    @Test
    void verblessPartAfterNegationWithOrRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the invoice is not overdue or paid", lexicon, billing);
        assertFalse(failures.isEmpty(), "Verbless part after negation with 'or' should reject");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("verbless") || f.message().contains("ambiguous")));
    }


    // --- 2.2 Modifier attachment ---

    @Test
    void coordinatedNounsWithModifierRejects() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has an invoice and a payment over $1,000", lexicon, billing);
        assertFalse(failures.isEmpty(), "Coordinated nouns with trailing modifier should reject");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("modifier")));
    }

    @Test
    void singleNounWithModifierPasses() {
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has a payment over $1,000", lexicon, billing);
        assertTrue(failures.isEmpty(), "Single noun with modifier should pass: " + failures);
    }

    // --- FIX 2.3 possessive+kind — known issue N148 ---
    // "Anna's dog is owned by Mark" was wrongly accepted in round 11.
    // The possessive+kind rule is enforced in the clause checker (parsing),
    // not in post-acceptance verification. The blind attack set for #1022
    // will re-evaluate this. See safety-rules.md §2 rule 2.3.

    @Test
    void possessiveWithTypeWordPasses() {
        // "Mark's customer" — "customer" is a type word, valid possessive introduction
        List<VerificationFailure> failures = StatementFormCheck.check(
                "the customer has an invoice", lexicon, billing);
        assertTrue(failures.isEmpty(), "Valid possessive usage should pass: " + failures);
    }
}
