package io.casehub.rule.language.drl;

import io.casehub.rule.language.RuleDiagnostic;
import io.casehub.rule.language.RuleDiagnosticReason;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.EventSequence;
import io.casehub.rule.language.api.tree.EventSequenceStep;
import io.casehub.rule.language.api.tree.RepeatSpec;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SequenceCompilerTest {

    private static final TypeId LOGIN_FAILS = new TypeId("test", "LoginFails");
    private static final TypeId TRANSFER    = new TypeId("test", "Transfer");
    private static final TypeId RESET       = new TypeId("test", "Reset");

    private static final Map<TypeId, String> JAVA_TYPES = Map.of(
            LOGIN_FAILS, "io.casehub.test.LoginFails",
            TRANSFER,    "io.casehub.test.Transfer",
            RESET,       "io.casehub.test.Reset"
    );

    @Test
    void two_step_sequence_emits_temporal_pattern() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(LOGIN_FAILS, null),
                new EventSequenceStep.EventStep(TRANSFER, null)
        ), null, null, null);

        var lines = SequenceCompiler.compile(seq, JAVA_TYPES);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("LoginFails"), "step 0: " + lines.get(0));
        assertTrue(lines.get(0).contains("$seq0"), "step 0 binding: " + lines.get(0));
        assertTrue(lines.get(1).contains("Transfer"), "step 1: " + lines.get(1));
        assertTrue(lines.get(1).contains("after"), "step 1 temporal: " + lines.get(1));
    }

    @Test
    void within_window_constrained_on_last_step() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(LOGIN_FAILS, null),
                new EventSequenceStep.EventStep(TRANSFER, null)
        ), Duration.ofMinutes(10), null, null);

        var lines = SequenceCompiler.compile(seq, JAVA_TYPES);
        long expectedMs = Duration.ofMinutes(10).toMillis();
        assertTrue(lines.get(1).contains("after[0ms, " + expectedMs + "ms]"),
                "window constraint: " + lines.get(1));
    }

    @Test
    void absence_between_emits_not_pattern() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(LOGIN_FAILS, null),
                new EventSequenceStep.EventStep(TRANSFER, null)
        ), null, RESET, null);

        var lines = SequenceCompiler.compile(seq, JAVA_TYPES);
        boolean hasNotPattern = lines.stream().anyMatch(l -> l.trim().startsWith("not ") && l.contains("Reset"));
        assertTrue(hasNotPattern, "absence pattern missing. lines: " + lines);
        boolean hasAfterBefore = lines.stream().anyMatch(l -> l.contains("after $seq0") && l.contains("before $seq1"));
        assertTrue(hasAfterBefore, "after/before constraints missing. lines: " + lines);
    }

    @Test
    void repetition_step_emits_diagnostic() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.Repetition(new RepeatSpec.AtLeast(2), LOGIN_FAILS)
        ), null, null, null);

        var diags = new ArrayList<RuleDiagnostic>();
        SequenceCompiler.compile(seq, JAVA_TYPES, diags);
        assertTrue(diags.stream().anyMatch(d ->
                d.reason() == RuleDiagnosticReason.SEQUENCE_STEP_NOT_COMPILED),
                "expected SEQUENCE_STEP_NOT_COMPILED diagnostic");
    }
}
