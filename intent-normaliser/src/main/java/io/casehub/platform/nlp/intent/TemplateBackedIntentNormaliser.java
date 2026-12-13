package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.CalibrationState;
import io.casehub.platform.api.nlp.CalibrationStore;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentResolution;
import io.casehub.template.registry.CandidateOutcome;
import io.casehub.template.registry.CandidateTrace;
import io.casehub.template.registry.MatchTrace;
import io.casehub.template.registry.MatchTraceResult;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Map;
import java.util.Set;

@ApplicationScoped
public class TemplateBackedIntentNormaliser implements IntentNormaliser {

    private static final double DEFAULT_AMBIGUITY_MARGIN = 0.1;
    private static final Set<CandidateOutcome> SUCCESSFUL_OUTCOMES = Set.of(
            CandidateOutcome.MATCHED,
            CandidateOutcome.ADAPTIVE_MATCHED,
            CandidateOutcome.EMBEDDING_RESCUED);

    private final UnifiedTemplateRegistry registry;
    private final double ambiguityMargin;
    private final CalibrationStore calibrationStore;
    /**
     * Null when no politeness adjustment is configured.
     */
    private final io.casehub.platform.api.nlp.PolitenessTextNormaliser politenessNormaliser;
    private final io.casehub.platform.api.nlp.PolitenessPenaltyPolicy penaltyPolicy;


    @Inject
    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final CalibrationStore calibrationStore,
                                          final jakarta.enterprise.inject.Instance<io.casehub.platform.api.nlp.PolitenessTextNormaliser> politeness) {
        this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore,
             politeness.isResolvable() ? politeness.get() : null,
             io.casehub.platform.api.nlp.PolitenessPenaltyPolicy.defaults());
    }

    /**
     * For tests and non-CDI construction without politeness adjustment.
     */
    TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                   final CalibrationStore calibrationStore) {
        this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore, null,
             io.casehub.platform.api.nlp.PolitenessPenaltyPolicy.defaults());
    }


    TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                   final double ambiguityMargin,
                                   final CalibrationStore calibrationStore) {
        this(registry, ambiguityMargin, calibrationStore, null,
             io.casehub.platform.api.nlp.PolitenessPenaltyPolicy.defaults());
    }

    TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                   final double ambiguityMargin,
                                   final CalibrationStore calibrationStore,
                                   final io.casehub.platform.api.nlp.PolitenessTextNormaliser politenessNormaliser,
                                   final io.casehub.platform.api.nlp.PolitenessPenaltyPolicy penaltyPolicy) {
        this.registry             = java.util.Objects.requireNonNull(registry, "registry");
        this.ambiguityMargin      = ambiguityMargin;
        this.calibrationStore     = java.util.Objects.requireNonNull(calibrationStore, "calibrationStore");
        this.politenessNormaliser = politenessNormaliser;
        this.penaltyPolicy        = java.util.Objects.requireNonNull(penaltyPolicy, "penaltyPolicy");
    }


    @Override
    public IntentResolution resolve(final String text, final String namespace) {
        MatchTraceResult traceResult = registry.matchWithTrace(namespace, text);
        TemplateMatch    result      = traceResult.result();
        CalibrationState state       = calibrationStore.current(namespace);

        return switch (result) {
            case TemplateMatch.Matched m -> resolveMatched(m, traceResult.trace(), text, namespace, state);
            case TemplateMatch.NearMiss n -> new IntentResolution.Unresolved(text);
            case TemplateMatch.Unmatched u -> new IntentResolution.OutOfScope(text,
                                                                              "no matching intent in namespace '" + namespace + "'");
        };
    }

    private IntentResolution resolveMatched(final TemplateMatch.Matched best,
                                            final MatchTrace trace,
                                            final String text,
                                            final String namespace,
                                            final CalibrationState state) {
        List<CandidateTrace> competing = trace.candidates().stream()
                                              .filter(c -> SUCCESSFUL_OUTCOMES.contains(c.outcome()))
                                              .filter(c -> c.score() > 0)
                                              .filter(c -> c.score() >= best.score() - ambiguityMargin)
                                              .toList();

        if (competing.size() <= 1) {
            return new IntentResolution.Resolved(
                    toIntent(best.templateName(), namespace, best.fields().keySet()),
                    ConfidenceScore.of(adjustedScore(text, best.score()),
                                       state.autoThreshold(), state.confirmThreshold()),
                    best.fields());
        }

        List<IntentResolution.Resolved> candidates = competing.stream()
                                                              .map(c -> new IntentResolution.Resolved(
                                                                      toIntent(c.templateName(), namespace, Set.of()),
                                                                      ConfidenceScore.of(adjustedScore(text, c.score()),
                                                                                         state.autoThreshold(), state.confirmThreshold()),
                                                                      Map.of()))
                                                              .toList();

        return new IntentResolution.Ambiguous(candidates);
    }

    private static AtomicIntent toIntent(final String templateName,
                                          final String namespace,
                                          final Set<String> parameters) {
        return new AtomicIntent(templateName, namespace, parameters);
    }

    private double adjustedScore(final String originalText, final double rawScore) {
        if (politenessNormaliser == null) {return rawScore;}
        io.casehub.platform.api.nlp.PolitenesDegree degree =
                politenessNormaliser.analyse(originalText).degree();
        return rawScore * penaltyPolicy.multiplierFor(degree);
    }
}
