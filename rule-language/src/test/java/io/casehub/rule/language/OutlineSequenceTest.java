package io.casehub.rule.language;

import io.casehub.rule.language.StructuralTree.SequenceStep;
import io.casehub.rule.language.StructuralTree.StructuralItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OutlineSequenceTest {

    @Test
    void two_step_sequence_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: fraud pattern
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var items = result.whenItems();
        assertEquals(1, items.size());
        assertInstanceOf(StructuralItem.Sequence.class, items.get(0));
        var seq = (StructuralItem.Sequence) items.get(0);
        assertEquals(2, seq.steps().size());
        assertInstanceOf(SequenceStep.EventLine.class, seq.steps().get(0));
        assertInstanceOf(SequenceStep.EventLine.class, seq.steps().get(1));
    }

    @Test
    void sequence_with_within_modifier_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: timed pattern
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                  within 10 minutes
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var seq = (StructuralItem.Sequence) result.whenItems().get(0);
        assertEquals("10 minutes", seq.within());
        assertNull(seq.noEventBetween());
    }

    @Test
    void sequence_with_no_event_between_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: uninterrupted pattern
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                  with no reset in between
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var seq = (StructuralItem.Sequence) result.whenItems().get(0);
        assertEquals("reset", seq.noEventBetween());
    }

    @Test
    void sequence_with_for_the_same_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: correlation pattern
                When all of the following hold:
                - in order:
                  - a login fails
                  - a transfer occurs
                  for the same account
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var seq = (StructuralItem.Sequence) result.whenItems().get(0);
        assertEquals("account", seq.forTheSame());
    }

    @Test
    void repetition_step_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: repeated pattern
                When all of the following hold:
                - in order:
                  - 2 or more times: a login fails
                  - a transfer occurs
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var seq = (StructuralItem.Sequence) result.whenItems().get(0);
        assertInstanceOf(SequenceStep.Repetition.class, seq.steps().get(0));
        var rep = (SequenceStep.Repetition) seq.steps().get(0);
        assertEquals("2 or more", rep.repeatSpec());
        assertEquals("a login fails", rep.eventText());
    }

    @Test
    void absence_timeout_step_parses() {
        var result = OutlineParser.parseStructure("""
                Rule: absence pattern
                When all of the following hold:
                - in order:
                  - a login fails
                  - no transfer within 5 minutes
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        var seq = (StructuralItem.Sequence) result.whenItems().get(0);
        assertInstanceOf(SequenceStep.AbsenceTimeout.class, seq.steps().get(1));
        var abs = (SequenceStep.AbsenceTimeout) seq.steps().get(1);
        assertEquals("transfer", abs.eventName());
        assertEquals("5 minutes", abs.duration());
    }

    @Test
    void sequence_mixed_with_regular_items() {
        var result = OutlineParser.parseStructure("""
                Rule: mixed
                When all of the following hold:
                - the customer is active
                - in order:
                  - a login fails
                  - a transfer occurs
                then:
                - alert
                """);
        assertTrue(result.isOk(), "diagnostics: " + result.diagnostics());
        assertEquals(2, result.whenItems().size());
        assertInstanceOf(StructuralItem.Line.class, result.whenItems().get(0));
        assertInstanceOf(StructuralItem.Sequence.class, result.whenItems().get(1));
    }
}
