package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.ClauseResolution;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentResolution;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DecomposingIntentNormaliserGuardTest {

    @Test
    void stripsGuardPrefixBeforeResolvingClause() {
        IntentNormaliser delegate = (text, ns) -> {
            if (text.equals("transfer $500")) {
                return new IntentResolution.Resolved(
                        new AtomicIntent("transfer", ns, Set.of("amount")),
                        ConfidenceScore.of(0.95), Map.of("amount", "500"));
            }
            if (text.equals("check balance")) {
                return new IntentResolution.Resolved(
                        new AtomicIntent("check-balance", ns, Set.of()),
                        ConfidenceScore.of(0.98), Map.of());
            }
            return new IntentResolution.Unresolved(text);
        };

        var splitter = new SyntacticClauseSplitter(List.of(new EnglishConjunctionVocabulary()));
        var guardDetector = new ClauseGuardDetector(List.of(new EnglishGuardVocabulary()));
        var decomposer = new DecomposingIntentNormaliser(delegate, splitter, null, guardDetector);

        IntentResolution result = decomposer.resolve(
                "check balance and then transfer $500 if balance >= 500", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Composed.class);
        var composed = (IntentResolution.Composed) result;
        assertThat(composed.mode()).isEqualTo(CompositionMode.SEQUENTIAL);
        assertThat(composed.clauses()).hasSize(2);

        assertThat(composed.clauses().get(0).resolution())
                .isInstanceOf(IntentResolution.Resolved.class);

        ClauseResolution guardedClause = composed.clauses().get(1);
        assertThat(guardedClause.clauseText())
                .isEqualTo("transfer $500 if balance >= 500");
        var resolved = (IntentResolution.Resolved) guardedClause.resolution();
        assertThat(resolved.intent().name()).isEqualTo("transfer");
    }

    @Test
    void rejectsWhenStrippedClauseDoesNotResolve() {
        IntentNormaliser delegate = (text, ns) -> {
            if (text.equals("check balance")) {
                return new IntentResolution.Resolved(
                        new AtomicIntent("check-balance", ns, Set.of()),
                        ConfidenceScore.of(0.98), Map.of());
            }
            return new IntentResolution.Unresolved(text);
        };

        var splitter = new SyntacticClauseSplitter(List.of(new EnglishConjunctionVocabulary()));
        var guardDetector = new ClauseGuardDetector(List.of(new EnglishGuardVocabulary()));
        var decomposer = new DecomposingIntentNormaliser(delegate, splitter, null, guardDetector);

        IntentResolution result = decomposer.resolve(
                "check balance and then unknown-action if balance >= 500", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Unresolved.class);
    }
}
