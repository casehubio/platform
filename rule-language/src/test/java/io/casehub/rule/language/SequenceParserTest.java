package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.SimpleModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.EventSequenceStep;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceParserTest {

    private static ModelDescriptor buildEventModel() {
        var loginFails = new TypeDescriptor("LoginFails", "login-fails", "login-fails-events",
                                            true, List.of("a login fails"), null, null);
        var transfer = new TypeDescriptor("Transfer", "transfer", "transfers",
                                          true, List.of("a transfer occurs"), null, null);
        var customer = new TypeDescriptor("Customer", "customer", "customers",
                                          false, List.of(), null, null);
        return new SimpleModelDescriptor("test",
                                         java.util.Map.of("LoginFails", loginFails, "Transfer", transfer, "Customer", customer),
                                         java.util.Map.of(), java.util.Map.of());
    }

    @Test
    void two_step_sequence_resolves_to_typed_event_steps() {
        var structural = OutlineParser.parseStructure("""
                Rule: test
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                then:
                - alert
                """);
        assertTrue(structural.isOk(), "structural: " + structural.diagnostics());
        var diags = new ArrayList<RuleDiagnostic>();
        var seqItem = (StructuralTree.StructuralItem.Sequence) structural.whenItems().get(0);
        var result = SequenceParser.parse(seqItem, buildEventModel(), diags);

        assertTrue(diags.isEmpty(), "unexpected diagnostics: " + diags);
        assertNotNull(result);
        assertEquals(2, result.steps().size());
        assertInstanceOf(EventSequenceStep.EventStep.class, result.steps().get(0));
        var step0 = (EventSequenceStep.EventStep) result.steps().get(0);
        assertEquals(new TypeId("test", "LoginFails"), step0.eventType());
    }

    @Test
    void within_duration_parsed_to_duration() {
        var structural = OutlineParser.parseStructure("""
                Rule: timed
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                  within 10 minutes
                then:
                - alert
                """);
        var diags = new ArrayList<RuleDiagnostic>();
        var seqItem = (StructuralTree.StructuralItem.Sequence) structural.whenItems().get(0);
        var result = SequenceParser.parse(seqItem, buildEventModel(), diags);

        assertTrue(diags.isEmpty());
        assertEquals(Duration.ofMinutes(10), result.within());
    }

    @Test
    void unknown_event_clause_produces_diagnostic() {
        var structural = OutlineParser.parseStructure("""
                Rule: bad event
                When all of the following hold:
                - in order:
                  - a nonexistent event occurs
                  - a transfer occurs
                then:
                - alert
                """);
        var diags = new ArrayList<RuleDiagnostic>();
        var seqItem = (StructuralTree.StructuralItem.Sequence) structural.whenItems().get(0);
        SequenceParser.parse(seqItem, buildEventModel(), diags);

        assertFalse(diags.isEmpty());
        assertTrue(diags.stream().anyMatch(d -> d.reason() == RuleDiagnosticReason.CLAUSE_REJECTED));
    }
}
