package io.casehub.rule.language;

import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.Diagnostic;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticExamplesTest {

    static ModelDescriptor descriptor;
    static ClauseChecker checker;
    static Lexicon lexicon;
    static RuleParser ruleParser;

    @BeforeAll
    static void setup() {
        descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(descriptor);
        lexicon = LexiconBuilder.build(descriptor);
        ruleParser = new RuleParser(descriptor);
    }

    @Test
    void noShapeMatchedDiagnosticIncludesExampleLines() {
        var result = checker.check("the customer has over 3 overdue invoices",
                                   descriptor.type("Customer"));
        assertInstanceOf(ClauseResult.Rejected.class, result);
        var diag = ((ClauseResult.Rejected) result).diagnostic();
        assertEquals(Diagnostic.Reason.NO_SHAPE_MATCHED, diag.reason());
        assertFalse(diag.exampleLines().isEmpty(),
                    "NO_SHAPE_MATCHED diagnostic should include example lines but got: " + diag);
    }

    @Test
    void exampleLinesAreSelfTested() {
        var result = checker.check("the customer has over 3 overdue invoices",
                                   descriptor.type("Customer"));
        assertInstanceOf(ClauseResult.Rejected.class, result);
        var diag = ((ClauseResult.Rejected) result).diagnostic();
        assertFalse(diag.exampleLines().isEmpty(), "Need example lines to test self-validation");

        for (var example : diag.exampleLines()) {
            boolean accepted = false;
            for (var type : descriptor.allTypes()) {
                var check = checker.check(example, type);
                if (check instanceof ClauseResult.Accepted) {
                    accepted = true;
                    break;
                }
            }
            assertTrue(accepted, "Example line should be accepted by the checker: " + example);
        }
    }

    @Test
    void nearestShapeFinderGeneratesHasExamples() {
        var examples = NearestShapeFinder.examplesFor("HAS", descriptor, lexicon);
        assertFalse(examples.isEmpty(), "HAS shape should generate examples");
    }

    @Test
    void nearestShapeFinderGeneratesHasNoExamples() {
        var examples = NearestShapeFinder.examplesFor("HAS_NO", descriptor, lexicon);
        assertFalse(examples.isEmpty(), "HAS_NO shape should generate examples");
    }

    @Test
    void nearestShapeFinderGeneratesHasGeExamples() {
        var examples = NearestShapeFinder.examplesFor("HAS_GE", descriptor, lexicon);
        assertFalse(examples.isEmpty(), "HAS_GE shape should generate examples");
    }

    @Test
    void nearestShapeFinderGeneratesComparisonExamples() {
        for (var key : List.of("GT", "LT", "GE", "LE", "EQ", "NE")) {
            var examples = NearestShapeFinder.examplesFor(key, descriptor, lexicon);
            assertFalse(examples.isEmpty(), key + " shape should generate examples");
        }
    }

    @Test
    void generatedExamplesAreAcceptedByChecker() {
        for (var key : List.of("GT", "LT", "GE", "LE", "EQ", "NE", "HAS", "HAS_NO", "HAS_GE", "HAS_LE")) {
            var typedExamples = NearestShapeFinder.examplesWithTypes(key, descriptor, lexicon);
            for (var typed : typedExamples) {
                var result = checker.check(typed.line(), typed.rootType());
                assertInstanceOf(ClauseResult.Accepted.class, result,
                        "Example for " + key + " should be accepted: " + typed.line());
            }
        }
    }

    @Test
    void ruleDiagnosticIncludesExamplesInMessage() {
        String ruleText    = "Rule: test\nWhen all of the following hold:\n- the customer has over 3 overdue invoices\nthen:\n- escalate";
        var    parseResult = ruleParser.parseRule(ruleText);
        assertInstanceOf(RuleParseResult.Rejected.class, parseResult);
        var rejected = (RuleParseResult.Rejected) parseResult;
        var clauseDiag = rejected.diagnostics().stream()
                                 .filter(d -> d.reason() == RuleDiagnosticReason.CLAUSE_REJECTED)
                                 .findFirst();
        assertTrue(clauseDiag.isPresent());
        assertTrue(clauseDiag.get().message().contains("Try instead:"),
                   "RuleDiagnostic message should include example suggestions but got: " + clauseDiag.get().message());
    }

    @Test
    void unknownWordDiagnosticHasNoExamples() {
        var result = checker.check("the customer frobnicates",
                                   descriptor.type("Customer"));
        assertInstanceOf(ClauseResult.Rejected.class, result);
        var diag = ((ClauseResult.Rejected) result).diagnostic();
        assertEquals(Diagnostic.Reason.UNKNOWN_WORD, diag.reason());
        // UNKNOWN_WORD with no shape patterns in the text has no examples
        assertTrue(diag.exampleLines().isEmpty(),
                   "UNKNOWN_WORD with no shape pattern should not include example lines");
    }

    @Test
    void unknownWordWithShapePatternIncludesExamples() {
        var result = checker.check("the customer has at least 3 invoices where the invoice status is overdue",
                                   descriptor.type("Customer"));
        assertInstanceOf(ClauseResult.Rejected.class, result);
        var diag = ((ClauseResult.Rejected) result).diagnostic();
        assertEquals(Diagnostic.Reason.UNKNOWN_WORD, diag.reason());
        assertFalse(diag.exampleLines().isEmpty(),
                    "UNKNOWN_WORD with shape pattern should include example lines");
    }


    @Test
    void diagnosticBackwardCompatibleConstructor() {
        var d = new Diagnostic(Diagnostic.Reason.NO_SHAPE_MATCHED, "test", null, null, null);
        assertTrue(d.exampleLines().isEmpty());
    }
}
