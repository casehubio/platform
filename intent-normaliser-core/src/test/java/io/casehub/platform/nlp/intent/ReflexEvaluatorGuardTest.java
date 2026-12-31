package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.ClauseResolution;
import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentResolution;
import io.casehub.platform.api.nlp.BandAdjuster;
import io.casehub.platform.api.nlp.ParameterResolver;
import io.casehub.platform.api.nlp.ToolMapping;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ReflexEvaluatorGuardTest {

    private static final String NS = "test:ns";

    @Test
    void guardedClauseGetsGuardAnnotation() {
        var checkIntent = new AtomicIntent("check-balance", NS, Set.of());
        var transferIntent = new AtomicIntent("transfer", NS, Set.of("amount"));
        var registry = new ReflexEvaluatorTest.SimpleIntentRegistry();
        registry.register(checkIntent);
        registry.register(transferIntent);

        var toolMappings = new InMemoryToolMappingRegistry();
        toolMappings.register(new ToolMapping("check-balance", NS, "checkBalance", Map.of()));
        toolMappings.register(new ToolMapping("transfer", NS, "doTransfer", Map.of()));

        var checkResolved = new IntentResolution.Resolved(checkIntent, ConfidenceScore.of(0.98), Map.of());
        var transferResolved = new IntentResolution.Resolved(transferIntent, ConfidenceScore.of(0.95),
                Map.of("amount", "500"));

        var composed = new IntentResolution.Composed(
                List.of(new ClauseResolution("check balance", checkResolved),
                        new ClauseResolution("transfer $500 if balance >= 500", transferResolved)),
                CompositionMode.SEQUENTIAL);

        IntentNormaliser normaliser = (text, ns) -> composed;
        GuardAnnotator annotator = (clauseText, clauseIndex) -> {
            if (clauseText.contains(" if ") && clauseIndex > 0) {
                return new Guard(clauseIndex - 1, "{balance} >= 500");
            }
            return null;
        };
        var evaluator = new ReflexEvaluator(normaliser, toolMappings, registry, (ParameterResolver) (fields, context) -> fields, BandAdjuster.identity(), null, annotator);

        ReflexDecision decision = evaluator.evaluate("check balance and then transfer $500 if balance >= 500",
                List.of(NS));

        assertInstanceOf(ReflexDecision.ComposedExecute.class, decision);
        var ce = (ReflexDecision.ComposedExecute) decision;
        assertThat(ce.clauses()).hasSize(2);
        assertThat(ce.clauses().get(0).guard()).isNull();
        assertThat(ce.clauses().get(1).guard()).isNotNull();
        assertThat(ce.clauses().get(1).guard().dependsOnClause()).isEqualTo(0);
        assertThat(ce.clauses().get(1).guard().guardText()).isEqualTo("{balance} >= 500");
    }

    @Test
    void guardDependencyEscalateAborts() {
        var checkIntent = new AtomicIntent("check-balance", NS, Set.of());
        var transferIntent = new AtomicIntent("transfer", NS, Set.of("amount"));
        var registry = new ReflexEvaluatorTest.SimpleIntentRegistry();
        registry.register(checkIntent);
        registry.register(transferIntent);

        var toolMappings = new InMemoryToolMappingRegistry();
        toolMappings.register(new ToolMapping("transfer", NS, "doTransfer", Map.of()));

        var checkResolved = new IntentResolution.Resolved(checkIntent, ConfidenceScore.of(0.5), Map.of());
        var transferResolved = new IntentResolution.Resolved(transferIntent, ConfidenceScore.of(0.95),
                Map.of("amount", "500"));

        var composed = new IntentResolution.Composed(
                List.of(new ClauseResolution("check balance", checkResolved),
                        new ClauseResolution("transfer $500 if balance >= 500", transferResolved)),
                CompositionMode.SEQUENTIAL);

        IntentNormaliser normaliser = (text, ns) -> composed;
        GuardAnnotator annotator = (clauseText, clauseIndex) -> {
            if (clauseText.contains(" if ") && clauseIndex > 0) {
                return new Guard(clauseIndex - 1, "{balance} >= 500");
            }
            return null;
        };
        var evaluator = new ReflexEvaluator(normaliser, toolMappings, registry, (ParameterResolver) (fields, context) -> fields, BandAdjuster.identity(), null, annotator);

        ReflexDecision decision = evaluator.evaluate("check balance and then transfer $500 if balance >= 500",
                List.of(NS));

        assertInstanceOf(ReflexDecision.Fallthrough.class, decision);
    }

    @Test
    void noGuardsPreservesExistingBehavior() {
        var intent1 = new AtomicIntent("lights-on", NS, Set.of());
        var intent2 = new AtomicIntent("lock-door", NS, Set.of());
        var registry = new ReflexEvaluatorTest.SimpleIntentRegistry();
        registry.register(intent1);
        registry.register(intent2);

        var toolMappings = new InMemoryToolMappingRegistry();
        toolMappings.register(new ToolMapping("lights-on", NS, "lightsOn", Map.of()));
        toolMappings.register(new ToolMapping("lock-door", NS, "lockDoor", Map.of()));

        var r1 = new IntentResolution.Resolved(intent1, ConfidenceScore.of(0.99), Map.of());
        var r2 = new IntentResolution.Resolved(intent2, ConfidenceScore.of(0.98), Map.of());

        var composed = new IntentResolution.Composed(
                List.of(new ClauseResolution("turn on lights", r1),
                        new ClauseResolution("lock the door", r2)),
                CompositionMode.UNORDERED);

        IntentNormaliser normaliser = (text, ns) -> composed;
        var evaluator = new ReflexEvaluator(normaliser, toolMappings, registry);

        ReflexDecision decision = evaluator.evaluate("turn on lights and lock the door", List.of(NS));

        assertInstanceOf(ReflexDecision.ComposedExecute.class, decision);
        var ce = (ReflexDecision.ComposedExecute) decision;
        assertThat(ce.clauses().get(0).guard()).isNull();
        assertThat(ce.clauses().get(1).guard()).isNull();
    }

    @Test
    void guardOnUnorderedCompositionIgnored() {
        var intent1 = new AtomicIntent("a", NS, Set.of());
        var intent2 = new AtomicIntent("b", NS, Set.of());
        var registry = new ReflexEvaluatorTest.SimpleIntentRegistry();
        registry.register(intent1);
        registry.register(intent2);

        var toolMappings = new InMemoryToolMappingRegistry();
        toolMappings.register(new ToolMapping("a", NS, "doA", Map.of()));
        toolMappings.register(new ToolMapping("b", NS, "doB", Map.of()));

        var r1 = new IntentResolution.Resolved(intent1, ConfidenceScore.of(0.99), Map.of());
        var r2 = new IntentResolution.Resolved(intent2, ConfidenceScore.of(0.98), Map.of());

        var composed = new IntentResolution.Composed(
                List.of(new ClauseResolution("do a", r1),
                        new ClauseResolution("do b if count > 0", r2)),
                CompositionMode.UNORDERED);

        IntentNormaliser normaliser = (text, ns) -> composed;
        GuardAnnotator annotator = (clauseText, clauseIndex) -> {
            if (clauseText.contains(" if ") && clauseIndex > 0) {
                return new Guard(clauseIndex - 1, "{count} > 0");
            }
            return null;
        };
        var evaluator = new ReflexEvaluator(normaliser, toolMappings, registry, (ParameterResolver) (fields, context) -> fields, BandAdjuster.identity(), null, annotator);

        ReflexDecision decision = evaluator.evaluate("do a and do b if count > 0", List.of(NS));

        assertInstanceOf(ReflexDecision.ComposedExecute.class, decision);
        var ce = (ReflexDecision.ComposedExecute) decision;
        assertThat(ce.clauses().get(1).guard()).isNull();
    }
}
