package io.casehub.rule.language.drl;

import io.casehub.rule.language.RuleDiagnostic;
import io.casehub.rule.language.RuleDiagnosticReason;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.EventSequence;
import io.casehub.rule.language.api.tree.EventSequenceStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Compiles an EventSequence to DRL LHS pattern lines using the temporal-operator approximation.
 *
 * <p>Supported step types: EventStep, Circuit (any-of). Unsupported: Repetition, AbsenceTimeout,
 * Nested (emits SEQUENCE_STEP_NOT_COMPILED diagnostic and skips the step).
 *
 * <p>Window (within): anchored to the first event, constrained on the last EventStep.
 * Absence (noEventBetween): emits a 'not' pattern between each pair of consecutive EventSteps.
 * Correlation (forTheSame): adds an equality guard on each step after the first.
 */
public final class SequenceCompiler {

    private SequenceCompiler() {}

    public static List<String> compile(EventSequence seq, Map<TypeId, String> javaTypes) {
        return compile(seq, javaTypes, new ArrayList<>());
    }

    public static List<String> compile(EventSequence seq, Map<TypeId, String> javaTypes,
                                       List<RuleDiagnostic> diagnostics) {
        var patterns  = new ArrayList<String>();
        int stepIndex = 0;

        for (var step : seq.steps()) {
            switch (step) {
                case EventSequenceStep.EventStep ev -> {
                    String javaType    = javaTypes.getOrDefault(ev.eventType(), ev.eventType().name());
                    String bindVar     = "$seq" + stepIndex;
                    var    constraints = new ArrayList<String>();

                    if (stepIndex > 0) {
                        String  prevVar = "$seq" + (stepIndex - 1);
                        boolean isLast  = isLastEventStep(seq.steps(), stepIndex);
                        if (isLast && seq.within() != null) {
                            constraints.add("this after[0ms, " + seq.within().toMillis() + "ms] $seq0");
                        } else {
                            constraints.add("this after " + prevVar);
                        }
                        if (seq.correlation() != null) {
                            String member = seq.correlation().name();
                            constraints.add(member + " == $seq0." + member);
                        }
                    }

                    String constraintPart = constraints.isEmpty() ? ""
                                                                  : " " + String.join(", ", constraints) + " ";
                    patterns.add("    " + bindVar + " : " + javaType + "(" + constraintPart + ")");

                    if (seq.noEventBetween() != null && stepIndex > 0) {
                        String noEventJava = javaTypes.getOrDefault(seq.noEventBetween(),
                                                                    seq.noEventBetween().name());
                        String prevVar = "$seq" + (stepIndex - 1);
                        patterns.add("    not " + noEventJava + "(this after " + prevVar
                                     + ", this before " + bindVar + ")");
                    }

                    stepIndex++;
                }
                case EventSequenceStep.Circuit circuit -> {
                    if (circuit.members().stream().allMatch(m -> m instanceof EventSequenceStep.EventStep)) {
                        var    orParts = new ArrayList<String>();
                        String prevVar = stepIndex > 0 ? "$seq" + (stepIndex - 1) : null;
                        for (var m : circuit.members()) {
                            var    ev         = (EventSequenceStep.EventStep) m;
                            String javaType   = javaTypes.getOrDefault(ev.eventType(), ev.eventType().name());
                            String constraint = prevVar != null ? "this after " + prevVar : "";
                            orParts.add(javaType + "(" + constraint + ")");
                        }
                        patterns.add("    $seq" + stepIndex + " : (" + String.join(" or ", orParts) + ")");
                        stepIndex++;
                    } else {
                        diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.SEQUENCE_STEP_NOT_COMPILED, 0,
                                                           "Circuit with non-EventStep members cannot be compiled with the temporal-operator approximation"));
                    }
                }
                case EventSequenceStep.Repetition ignored -> diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.SEQUENCE_STEP_NOT_COMPILED, 0,
                                                                                                "Repetition steps cannot be compiled with the temporal-operator approximation"));
                case EventSequenceStep.AbsenceTimeout ignored -> diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.SEQUENCE_STEP_NOT_COMPILED, 0,
                                                                                                    "AbsenceTimeout steps cannot be compiled with the temporal-operator approximation"));
                case EventSequenceStep.Nested ignored -> diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.SEQUENCE_STEP_NOT_COMPILED, 0,
                                                                                            "Nested in-order sequences cannot be compiled with the temporal-operator approximation"));
            }
        }

        return patterns;
    }

    private static boolean isLastEventStep(List<EventSequenceStep> steps, int currentIndex) {
        for (int i = currentIndex + 1; i < steps.size(); i++) {
            var step = steps.get(i);
            if (step instanceof EventSequenceStep.EventStep) {return false;}
            if (step instanceof EventSequenceStep.Circuit c
                && c.members().stream().allMatch(m -> m instanceof EventSequenceStep.EventStep)) {
                return false;
            }
        }
        return true;
    }
}
