package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.CalibrationState;
import io.casehub.platform.api.nlp.CalibrationStore;
import io.casehub.platform.api.nlp.ConfidenceScore;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentResolution;
import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import io.casehub.platform.api.nlp.PolitenesDegree;
import io.casehub.platform.api.nlp.PolitenessTextNormaliser;
import io.casehub.platform.api.nlp.PolitenessPenaltyPolicy;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.template.registry.CandidateOutcome;
import io.casehub.template.registry.CandidateTrace;
import io.casehub.template.registry.MatchTrace;
import io.casehub.template.registry.MatchTraceResult;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.UnifiedTemplateRegistry;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class TemplateBackedIntentNormaliser implements IntentNormaliser {

    public static final double DEFAULT_AMBIGUITY_MARGIN = 0.1;

    private static final Set<CandidateOutcome> SUCCESSFUL_OUTCOMES = Set.of(
            CandidateOutcome.MATCHED,
            CandidateOutcome.ADAPTIVE_MATCHED,
            CandidateOutcome.EMBEDDING_RESCUED);

    private final UnifiedTemplateRegistry  registry;
    private final double                   ambiguityMargin;
    private final CalibrationStore         calibrationStore;
    private final PolitenessTextNormaliser politenessNormaliser;
    private final PolitenessPenaltyPolicy  penaltyPolicy;
    private final VariationCorpusRegistry  corpusRegistry;
    private final IntentMetrics            metrics;

    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final CalibrationStore calibrationStore,
                                          final IntentMetrics metrics) {
        this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore, null,
             PolitenessPenaltyPolicy.defaults(),
             noOpCorpusRegistry(), metrics);
    }

    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final CalibrationStore calibrationStore,
                                          final VariationCorpusRegistry corpusRegistry,
                                          final IntentMetrics metrics) {
        this(registry, DEFAULT_AMBIGUITY_MARGIN, calibrationStore, null,
             PolitenessPenaltyPolicy.defaults(),
             corpusRegistry, metrics);
    }

    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final double ambiguityMargin,
                                          final CalibrationStore calibrationStore) {
        this(registry, ambiguityMargin, calibrationStore, null,
             PolitenessPenaltyPolicy.defaults(),
             noOpCorpusRegistry(), new IntentMetrics());
    }

    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final double ambiguityMargin,
                                          final CalibrationStore calibrationStore,
                                          final PolitenessTextNormaliser politenessNormaliser,
                                          final PolitenessPenaltyPolicy penaltyPolicy) {
        this(registry, ambiguityMargin, calibrationStore, politenessNormaliser, penaltyPolicy,
             noOpCorpusRegistry(), new IntentMetrics());
    }

    public TemplateBackedIntentNormaliser(final UnifiedTemplateRegistry registry,
                                          final double ambiguityMargin,
                                          final CalibrationStore calibrationStore,
                                          final PolitenessTextNormaliser politenessNormaliser,
                                          final PolitenessPenaltyPolicy penaltyPolicy,
                                          final VariationCorpusRegistry corpusRegistry,
                                          final IntentMetrics metrics) {
        this.registry             = Objects.requireNonNull(registry, "registry");
        this.ambiguityMargin      = ambiguityMargin;
        this.calibrationStore     = Objects.requireNonNull(calibrationStore, "calibrationStore");
        this.politenessNormaliser = politenessNormaliser;
        this.penaltyPolicy        = Objects.requireNonNull(penaltyPolicy, "penaltyPolicy");
        this.corpusRegistry       = Objects.requireNonNull(corpusRegistry, "corpusRegistry");
        this.metrics              = Objects.requireNonNull(metrics, "metrics");
    }

    @Override
    public IntentResolution resolve(final String text, final String namespace) {
        Optional<String> corpusHit = corpusRegistry.resolve(namespace)
                                                   .flatMap(c -> c.lookup(text));
        if (corpusHit.isPresent()) {
            CalibrationState state = calibrationStore.current(namespace);
            metrics.recordCorpusHit(namespace);
            return new IntentResolution.Resolved(
                    new AtomicIntent(corpusHit.get(), namespace, Set.of()),
                    ConfidenceScore.of(1.0, state.autoThreshold(), state.confirmThreshold()),
                    Map.of());
        }

        MatchTraceResult traceResult = registry.matchWithTrace(namespace, text);
        TemplateMatch    result      = traceResult.result();
        CalibrationState state       = calibrationStore.current(namespace);

        return switch (result) {
            case TemplateMatch.Matched m -> {
                IntentResolution resolution = resolveMatched(m, traceResult.trace(), text, namespace, state);
                if (resolution instanceof IntentResolution.Ambiguous) {
                    metrics.recordAmbiguous(namespace);
                } else {
                    metrics.recordStructuralHit(namespace);
                }
                yield resolution;
            }
            case TemplateMatch.NearMiss n -> {
                metrics.recordUnresolved(namespace);
                yield new IntentResolution.Unresolved(text);
            }
            case TemplateMatch.Unmatched u -> {
                metrics.recordUnresolved(namespace);
                yield new IntentResolution.OutOfScope(text,
                                                      "no matching intent in namespace '" + namespace + "'");
            }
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
        PolitenesDegree degree = politenessNormaliser.analyse(originalText).degree();
        return rawScore * penaltyPolicy.multiplierFor(degree);
    }

    private static VariationCorpusRegistry noOpCorpusRegistry() {
        return new VariationCorpusRegistry() {
            @Override
            public void register(String n, ManagedVariationCorpus c)            {}

            @Override
            public Optional<ManagedVariationCorpus> resolve(String n) {return Optional.empty();}

            @Override
            public Map<String, ManagedVariationCorpus> discover()     {return Map.of();}

            @Override
            public boolean deregister(String n)                       {return false;}
        };
    }
}
