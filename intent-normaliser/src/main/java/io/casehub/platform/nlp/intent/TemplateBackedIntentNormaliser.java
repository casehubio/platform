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
import java.util.Objects;
import java.util.Set;

@ApplicationScoped
public class TemplateBackedIntentNormaliser implements IntentNormaliser {

    private static final double                DEFAULT_AMBIGUITY_MARGIN = 0.1;
    private static final double                TEMPLATE_VARIATION_SCORE = 0.85;
    private static final Set<CandidateOutcome> SUCCESSFUL_OUTCOMES      = Set.of(
            CandidateOutcome.MATCHED,
            CandidateOutcome.ADAPTIVE_MATCHED,
            CandidateOutcome.EMBEDDING_RESCUED);

    private final UnifiedTemplateRegistry                             registry;
    private final double                                              ambiguityMargin;
    private final CalibrationStore                                    calibrationStore;
    private final io.casehub.platform.api.nlp.VariationCorpusRegistry corpusRegistry;
    private final IntentMetrics                                       metrics;

    @Inject
    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final CalibrationStore calibrationStore,
                                          final io.casehub.platform.api.nlp.VariationCorpusRegistry corpusRegistry,
                                          final IntentMetrics metrics) {
        this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore, corpusRegistry, metrics);
    }

    TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                   final double ambiguityMargin,
                                   final CalibrationStore calibrationStore,
                                   final io.casehub.platform.api.nlp.VariationCorpusRegistry corpusRegistry,
                                   final IntentMetrics metrics) {
        this.registry         = Objects.requireNonNull(registry, "registry");
        this.ambiguityMargin  = ambiguityMargin;
        this.calibrationStore = Objects.requireNonNull(calibrationStore, "calibrationStore");
        this.corpusRegistry   = Objects.requireNonNull(corpusRegistry, "corpusRegistry");
        this.metrics          = Objects.requireNonNull(metrics, "metrics");
    }

    @Override
    public IntentResolution resolve(final String text, final String namespace) {
        MatchTraceResult traceResult = registry.matchWithTrace(namespace, text);
        TemplateMatch    result      = traceResult.result();
        CalibrationState state       = calibrationStore.current(namespace);

        return switch (result) {
            case TemplateMatch.Matched m -> resolveMatched(m, traceResult.trace(), namespace, state);
            case TemplateMatch.NearMiss n -> {
                var templateResult = attemptTemplateLookup(text, namespace, state);
                if (templateResult != null) {yield templateResult;}
                metrics.recordMiss(namespace);
                yield new IntentResolution.Unresolved(text);
            }
            case TemplateMatch.Unmatched u -> {
                var templateResult = attemptTemplateLookup(text, namespace, state);
                if (templateResult != null) {yield templateResult;}
                metrics.recordMiss(namespace);
                yield new IntentResolution.OutOfScope(text,
                                                      "no matching intent in namespace '" + namespace + "'");
            }
        };
    }

    private IntentResolution attemptTemplateLookup(String text, String namespace,
                                                   CalibrationState state) {
        return corpusRegistry.resolve(namespace)
                             .flatMap(corpus -> corpus.lookupWithTemplates(text))
                             .filter(r -> r instanceof io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch)
                             .map(r -> {
                                 var tmatch = (io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch) r;
                                 metrics.recordTemplateMatch(namespace);
                                 return (IntentResolution) new IntentResolution.Resolved(
                                         toIntent(tmatch.canonical(), namespace, tmatch.extractedFields().keySet()),
                                         ConfidenceScore.of(TEMPLATE_VARIATION_SCORE, state.autoThreshold(), state.confirmThreshold()),
                                         tmatch.extractedFields());
                             })
                             .orElse(null);
    }

    private IntentResolution resolveMatched(final TemplateMatch.Matched best,
                                            final MatchTrace trace,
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
                    ConfidenceScore.of(best.score(), state.autoThreshold(), state.confirmThreshold()),
                    best.fields(),
                    best.patternIndex());
        }

        List<IntentResolution.Resolved> candidates = competing.stream()
                                                              .map(c -> new IntentResolution.Resolved(
                                                                      toIntent(c.templateName(), namespace, Set.of()),
                                                                      ConfidenceScore.of(c.score(), state.autoThreshold(), state.confirmThreshold()),
                                                                      Map.of()))
                                                              .toList();

        return new IntentResolution.Ambiguous(candidates);
    }

    private static AtomicIntent toIntent(final String templateName,
                                         final String namespace,
                                         final Set<String> parameters) {
        return new AtomicIntent(templateName, namespace, parameters);
    }
}
