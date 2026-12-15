package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.*;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DecomposingIntentNormaliserTest {

    private static final ConfidenceScore HIGH = ConfidenceScore.of(0.95);

    private IntentNormaliser stubNormaliser(String... matchableTexts) {
        var matchable = Set.of(matchableTexts);
        return (text, namespace) -> {
            if (matchable.contains(text.toLowerCase())) {
                AtomicIntent intent = new AtomicIntent(
                        text.toLowerCase().replace(" ", "-"), namespace, Set.of());
                return new IntentResolution.Resolved(intent, HIGH, Map.of());
            }
            return new IntentResolution.Unresolved(text);
        };
    }

    @Test
    void singleIntentPassesThrough() {
        var normaliser = stubNormaliser("turn on lights");
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("turn on lights", "home");
        assertInstanceOf(IntentResolution.Resolved.class, result);
    }

    @Test
    void multiIntentDecomposesViaSyntacticSplit() {
        var normaliser = stubNormaliser("turn on lights", "lock the door");
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("turn on lights and lock the door", "home");
        assertInstanceOf(IntentResolution.Composed.class, result);
        var composed = (IntentResolution.Composed) result;
        assertEquals(2, composed.clauses().size());
        assertEquals(CompositionMode.UNORDERED, composed.mode());
        assertInstanceOf(IntentResolution.Resolved.class,
                composed.clauses().get(0).resolution());
        assertInstanceOf(IntentResolution.Resolved.class,
                composed.clauses().get(1).resolution());
    }

    @Test
    void syntacticSplitRejectedWhenClauseUnresolved() {
        var normaliser = stubNormaliser("turn on lights");
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("turn on lights and do the thing", "home");
        assertInstanceOf(IntentResolution.Unresolved.class, result);
    }

    @Test
    void sequentialModeDetected() {
        var normaliser = stubNormaliser("transfer funds", "pay bill");
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("transfer funds then pay bill", "home");
        assertInstanceOf(IntentResolution.Composed.class, result);
        assertEquals(CompositionMode.SEQUENTIAL,
                ((IntentResolution.Composed) result).mode());
    }

    @Test
    void noConjunctionReturnsDelegateResult() {
        var normaliser = stubNormaliser();
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("something unknown", "home");
        assertInstanceOf(IntentResolution.Unresolved.class, result);
    }

    @Test
    void ambiguousIntentPassesThroughWithoutDecomposition() {
        IntentNormaliser normaliser = (text, namespace) ->
                new IntentResolution.Ambiguous(java.util.List.of(
                        new IntentResolution.Resolved(
                                new AtomicIntent("a", namespace, Set.of()),
                                ConfidenceScore.of(0.8), Map.of()),
                        new IntentResolution.Resolved(
                                new AtomicIntent("b", namespace, Set.of()),
                                ConfidenceScore.of(0.75), Map.of())));
        var decomposer = new DecomposingIntentNormaliser(
                normaliser, new SyntacticClauseSplitter(java.util.List.of(new EnglishConjunctionVocabulary())), null);

        var result = decomposer.resolve("ambiguous text", "home");
        assertInstanceOf(IntentResolution.Ambiguous.class, result);
    }
}
