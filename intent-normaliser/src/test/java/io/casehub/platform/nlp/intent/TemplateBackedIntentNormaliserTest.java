package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CalibrationState;
import io.casehub.platform.api.nlp.CalibrationStore;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentResolution;
import io.casehub.template.registry.CandidateOutcome;
import io.casehub.template.registry.CandidateTrace;
import io.casehub.template.registry.MatchTrace;
import io.casehub.template.registry.TemplateMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateBackedIntentNormaliserTest {

    private StubTemplateRegistry registry;
    private IntentMetrics metrics;
    private TemplateBackedIntentNormaliser normaliser;

    @BeforeEach
    void setUp() {
        registry = new StubTemplateRegistry();
        metrics = new IntentMetrics();
        normaliser = new TemplateBackedIntentNormaliser(registry, new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()), metrics);
    }

    @Test
    void matchedWithSingleCandidateResolvesToResolved() {
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0,
                Map.of("accountId", "12345"), 0.95, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.95, CandidateOutcome.MATCHED);
        var trace = new MatchTrace(List.of(candidate), "check-balance", 0.95);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("check my balance for 12345", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.intent().name()).isEqualTo("check-balance");
        assertThat(resolved.intent().namespace()).isEqualTo("banking");
        assertThat(resolved.confidence().score()).isEqualTo(0.95);
        assertThat(resolved.confidence().band()).isEqualTo(ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);
        assertThat(resolved.extractedFields()).containsEntry("accountId", "12345");
    }

    @Test
    void matchedWithFilteredCandidatesStillResolvesToResolved() {
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0,
                Map.of("accountId", "12345"), 0.92, 1L);
        var winner = candidateTrace("banking", "check-balance", 0.92, CandidateOutcome.MATCHED);
        var filtered = candidateTrace("banking", "transfer-funds", 0.0, CandidateOutcome.KEYWORD_FILTERED);
        var trace = new MatchTrace(List.of(winner, filtered), "check-balance", 0.92);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("check balance 12345", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
    }

    @Test
    void resolvedExtractsParametersFromFieldKeys() {
        var matched = new TemplateMatch.Matched(
                "banking", "transfer", 0,
                Map.of("amount", "500", "toAccount", "67890"), 0.97, 1L);
        var candidate = candidateTrace("banking", "transfer", 0.97, CandidateOutcome.MATCHED);
        var trace = new MatchTrace(List.of(candidate), "transfer", 0.97);
        registry.willReturn(matched, trace);

        var resolved = (IntentResolution.Resolved) normaliser.resolve("transfer 500 to 67890", "banking");

        assertThat(resolved.intent().parameters()).containsExactlyInAnyOrder("amount", "toAccount");
    }

    @Test
    void competingCandidatesResolveToAmbiguous() {
        var matched = new TemplateMatch.Matched(
                "banking", "transfer-funds", 0,
                Map.of("amount", "500"), 0.85, 1L);
        var c1 = candidateTrace("banking", "transfer-funds", 0.85, CandidateOutcome.MATCHED);
        var c2 = candidateTrace("banking", "pay-bill", 0.82, CandidateOutcome.MATCHED);
        var trace = new MatchTrace(List.of(c1, c2), "transfer-funds", 0.85);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("transfer 500", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Ambiguous.class);
        var ambiguous = (IntentResolution.Ambiguous) result;
        assertThat(ambiguous.candidates()).hasSize(2);
        assertThat(ambiguous.candidates().get(0).intent().name()).isEqualTo("transfer-funds");
        assertThat(ambiguous.candidates().get(1).intent().name()).isEqualTo("pay-bill");
    }

    @Test
    void candidatesOutsideMarginDoNotCauseAmbiguity() {
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0,
                Map.of(), 0.95, 1L);
        var c1 = candidateTrace("banking", "check-balance", 0.95, CandidateOutcome.MATCHED);
        var c2 = candidateTrace("banking", "transfer-funds", 0.70, CandidateOutcome.MATCHED);
        var trace = new MatchTrace(List.of(c1, c2), "check-balance", 0.95);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("check my balance", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
    }

    @Test
    void nearMissResolvesToUnresolved() {
        var nearMiss = new TemplateMatch.NearMiss(
                "banking", "chek balanse", "check-balance",
                "check balance for ${accountId}");
        var trace = new MatchTrace(List.of(), null, 0.0);
        registry.willReturn(nearMiss, trace);

        IntentResolution result = normaliser.resolve("chek balanse", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Unresolved.class);
        assertThat(((IntentResolution.Unresolved) result).originalText()).isEqualTo("chek balanse");
    }

    @Test
    void unmatchedResolvesToOutOfScope() {
        var unmatched = new TemplateMatch.Unmatched("tell me a joke");
        var trace = new MatchTrace(List.of(), null, 0.0);
        registry.willReturn(unmatched, trace);

        IntentResolution result = normaliser.resolve("tell me a joke", "banking");

        assertThat(result).isInstanceOf(IntentResolution.OutOfScope.class);
        var outOfScope = (IntentResolution.OutOfScope) result;
        assertThat(outOfScope.originalText()).isEqualTo("tell me a joke");
        assertThat(outOfScope.reason()).isNotBlank();
    }

    @Test
    void customAmbiguityMarginControlsCompetingThreshold() {
        var tightNormaliser = new TemplateBackedIntentNormaliser(registry, 0.02, new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()));

        var matched = new TemplateMatch.Matched(
                "banking", "transfer-funds", 0,
                Map.of("amount", "500"), 0.85, 1L);
        var c1 = candidateTrace("banking", "transfer-funds", 0.85, CandidateOutcome.MATCHED);
        var c2 = candidateTrace("banking", "pay-bill", 0.82, CandidateOutcome.MATCHED);
        var trace = new MatchTrace(List.of(c1, c2), "transfer-funds", 0.85);
        registry.willReturn(matched, trace);

        IntentResolution result = tightNormaliser.resolve("transfer 500", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
    }

    @Test
    void usesCalibrationStoreThresholds() {
        CalibrationStore store = new CalibrationStore() {
            @Override
            public void recordOutcome(String ns, ConfidenceScore.ConfidenceBand band, boolean correct) {}

            @Override
            public CalibrationState current(String namespace) {
                return new CalibrationState(0.99, 0.90);
            }
        };
        var calibratedNormaliser = new TemplateBackedIntentNormaliser(registry, store, metrics);

        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0,
                Map.of("accountId", "12345"), 0.96, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.96, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "check-balance", 0.96);
        registry.willReturn(matched, trace);

        IntentResolution result = calibratedNormaliser.resolve("check my balance for 12345", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.confidence().band()).isEqualTo(ConfidenceScore.ConfidenceBand.CONFIRM);
    }


    private static CandidateTrace candidateTrace(final String namespace,
                                                  final String templateName,
                                                  final double score,
                                                  final CandidateOutcome outcome) {
        return new CandidateTrace(namespace, templateName, 0, 0.0, 0.0, outcome, List.of(), score);
    }

    @Test
    void polite_input_reduces_score_by_polite_multiplier() {
        // score 0.97 * 0.97 = 0.9409 — below 0.95 AUTO threshold → CONFIRM
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0, Map.of(), 0.97, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.97, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "check-balance", 0.97);
        registry.willReturn(matched, trace);

        var adjusting = new TemplateBackedIntentNormaliser(
                registry, 0.1,
                new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()),
                io.casehub.platform.api.nlp.PolitenessTextNormaliser.withDefaultPatterns(),
                io.casehub.platform.api.nlp.PolitenessPenaltyPolicy.defaults());

        IntentResolution result = adjusting.resolve("could you check my balance", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.confidence().score()).isCloseTo(0.97 * 0.97, org.assertj.core.data.Offset.offset(0.0001));
        assertThat(resolved.confidence().band()).isEqualTo(ConfidenceScore.ConfidenceBand.CONFIRM);
    }

    @Test
    void direct_input_leaves_score_unchanged() {
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0, Map.of(), 0.97, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.97, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "check-balance", 0.97);
        registry.willReturn(matched, trace);

        var adjusting = new TemplateBackedIntentNormaliser(
                registry, 0.1,
                new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()),
                io.casehub.platform.api.nlp.PolitenessTextNormaliser.withDefaultPatterns(),
                io.casehub.platform.api.nlp.PolitenessPenaltyPolicy.defaults());

        IntentResolution result = adjusting.resolve("check my balance", "banking");

        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.confidence().score()).isEqualTo(0.97);
    }

    @Test
    void without_normaliser_polite_phrasing_leaves_score_unchanged() {
        // The default setUp normaliser has no PolitenessTextNormaliser — verify no regression
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0, Map.of(), 0.95, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.95, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "check-balance", 0.95);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("could you check my balance", "banking");

        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.confidence().score()).isEqualTo(0.95);
    }

    @Test
    void corpusHitResolvesWithoutStructuralMatching() {
        var corpusRegistry = new StubVariationCorpusRegistry();
        var corpus         = new io.casehub.platform.nlp.InMemoryManagedVariationCorpus();
        corpus.register("check-balance", java.util.Set.of("check my balance"));
        corpusRegistry.register("banking", corpus);

        var normaliserWithCorpus = new TemplateBackedIntentNormaliser(registry,
                                                                      new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()),
                                                                      corpusRegistry, metrics);

        IntentResolution result = normaliserWithCorpus.resolve("check my balance", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.intent().name()).isEqualTo("check-balance");
        assertThat(resolved.intent().namespace()).isEqualTo("banking");
        assertThat(resolved.confidence().score()).isEqualTo(1.0);
        assertThat(resolved.confidence().band()).isEqualTo(ConfidenceScore.ConfidenceBand.AUTO_EXECUTE);
        assertThat(resolved.extractedFields()).isEmpty();
    }

    @Test
    void corpusMissFallsThroughToStructuralMatching() {
        var corpusRegistry = new StubVariationCorpusRegistry();
        var corpus         = new io.casehub.platform.nlp.InMemoryManagedVariationCorpus();
        corpus.register("check-balance", java.util.Set.of("check my balance"));
        corpusRegistry.register("banking", corpus);

        var matched = new TemplateMatch.Matched(
                "banking", "transfer", 0, Map.of(), 0.95, 1L);
        var candidate = candidateTrace("banking", "transfer", 0.95, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "transfer", 0.95);
        registry.willReturn(matched, trace);

        var normaliserWithCorpus = new TemplateBackedIntentNormaliser(registry,
                                                                      new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()),
                                                                      corpusRegistry, metrics);

        IntentResolution result = normaliserWithCorpus.resolve("transfer 500", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
        var resolved = (IntentResolution.Resolved) result;
        assertThat(resolved.intent().name()).isEqualTo("transfer");
    }

    @Test
    void noCorpusForNamespaceFallsThroughToStructural() {
        var matched = new TemplateMatch.Matched(
                "banking", "check-balance", 0, Map.of(), 0.95, 1L);
        var candidate = candidateTrace("banking", "check-balance", 0.95, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "check-balance", 0.95);
        registry.willReturn(matched, trace);

        IntentResolution result = normaliser.resolve("check my balance", "banking");

        assertThat(result).isInstanceOf(IntentResolution.Resolved.class);
    }

    @Test
    void resolutionOutcomesRecordedInMetrics() {
        var corpusRegistry = new StubVariationCorpusRegistry();
        var corpus         = new io.casehub.platform.nlp.InMemoryManagedVariationCorpus();
        corpus.register("check-balance", java.util.Set.of("check my balance"));
        corpusRegistry.register("banking", corpus);

        var normaliserWithCorpus = new TemplateBackedIntentNormaliser(registry,
                                                                      new AdaptiveCalibrationStore(new io.casehub.platform.nlp.InMemoryCalibrationCounterStore()),
                                                                      corpusRegistry, metrics);

        // Corpus hit
        normaliserWithCorpus.resolve("check my balance", "banking");

        // Structural hit (corpus miss, structural match)
        var matched = new TemplateMatch.Matched(
                "banking", "transfer", 0, Map.of(), 0.95, 1L);
        var candidate = candidateTrace("banking", "transfer", 0.95, CandidateOutcome.MATCHED);
        var trace     = new MatchTrace(List.of(candidate), "transfer", 0.95);
        registry.willReturn(matched, trace);
        normaliserWithCorpus.resolve("transfer 500", "banking");

        // Unresolved
        var unmatched  = new TemplateMatch.Unmatched("gibberish");
        var emptyTrace = new MatchTrace(List.of(), null, 0.0);
        registry.willReturn(unmatched, emptyTrace);
        normaliserWithCorpus.resolve("gibberish", "banking");

        Map<String, Object> snapshot = metrics.snapshot("banking");
        assertThat(snapshot).containsEntry("corpusHits", 1L);
        assertThat(snapshot).containsEntry("structuralHits", 1L);
        assertThat(snapshot).containsEntry("unresolved", 1L);
    }
}
