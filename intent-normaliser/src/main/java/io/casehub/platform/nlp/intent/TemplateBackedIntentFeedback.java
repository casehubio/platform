package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.IntentFeedback;
import io.casehub.platform.api.nlp.IntentResolution;
import io.casehub.platform.api.nlp.IntentSessionReporter;
import io.casehub.platform.api.nlp.ResolvedStep;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.template.registry.CollisionDetector;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import io.casehub.template.registry.VariationConfirmedEvent;
import io.casehub.template.registry.VariationRejectedEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@ApplicationScoped
public class TemplateBackedIntentFeedback implements IntentFeedback {

    private static final Logger LOG = Logger.getLogger(TemplateBackedIntentFeedback.class.getName());

    private final VariationCorpusRegistry                                              corpusRegistry;
    private final UnifiedTemplateRegistry                                              templateRegistry;
    private final IntentMetrics                                                        metrics;
    private final Event<VariationConfirmedEvent>                                       confirmedEvent;
    private final Event<VariationRejectedEvent>                                        rejectedEvent;
    private final Event<io.casehub.template.registry.VariationTemplateRegisteredEvent> templateRegisteredEvent;
    private final IntentSessionReporter                                                sessionReporter;

    @Inject
    public TemplateBackedIntentFeedback(final VariationCorpusRegistry corpusRegistry,
                                        final UnifiedTemplateRegistry templateRegistry,
                                        final IntentMetrics metrics,
                                        final Event<VariationConfirmedEvent> confirmedEvent,
                                        final Event<VariationRejectedEvent> rejectedEvent,
                                        final Event<io.casehub.template.registry.VariationTemplateRegisteredEvent> templateRegisteredEvent,
                                        final IntentSessionReporter sessionReporter) {
        this.corpusRegistry          = Objects.requireNonNull(corpusRegistry, "corpusRegistry");
        this.templateRegistry        = Objects.requireNonNull(templateRegistry, "templateRegistry");
        this.metrics                 = Objects.requireNonNull(metrics, "metrics");
        this.confirmedEvent          = Objects.requireNonNull(confirmedEvent, "confirmedEvent");
        this.rejectedEvent           = Objects.requireNonNull(rejectedEvent, "rejectedEvent");
        this.templateRegisteredEvent = Objects.requireNonNull(templateRegisteredEvent, "templateRegisteredEvent");
        this.sessionReporter         = Objects.requireNonNull(sessionReporter, "sessionReporter");
    }

    @Override
    public void confirm(final IntentResolution.Resolved resolved, final String originalText) {
        Objects.requireNonNull(resolved, "resolved");
        Objects.requireNonNull(originalText, "originalText");

        String namespace  = resolved.intent().namespace();
        String intentName = resolved.intent().name();

        List<CollisionDetector.Collision> collisions = CollisionDetector.detect(
                List.of(originalText), Map.of(), namespace, intentName, templateRegistry);

        if (!collisions.isEmpty()) {
            CollisionDetector.Collision first = collisions.get(0);
            LOG.warning("Collision detected — variation '" + originalText
                        + "' for intent '" + intentName + "' matches '"
                        + first.collidingTemplate() + "' in namespace '"
                        + first.collidingNamespace() + "' — registration rejected");
            metrics.recordRejection(namespace);
            return;
        }

        corpusRegistry.resolve(namespace)
                      .ifPresentOrElse(
                              corpus -> {
                                  corpus.register(intentName, Set.of(originalText));
                                  metrics.recordPromotion(namespace);
                              },
                              () -> LOG.warning("No variation corpus for namespace '"
                                                + namespace + "' — skipping confirmation of '" + intentName + "'"));

        if (resolved.patternIndex() >= 0) {
            confirmedEvent.fireAsync(new VariationConfirmedEvent(
                    namespace, intentName, resolved.patternIndex(),
                    originalText, resolved.extractedFields()));

            corpusRegistry.resolve(namespace + ":transferred").ifPresent(transferred ->
                                                                                 templateRegistry.schema(namespace, intentName).ifPresent(schema -> {
                                                                                     if (resolved.patternIndex() < schema.patterns().size()) {
                                                                                         String pattern = schema.patterns().get(resolved.patternIndex());
                                                                                         transferred.remove(intentName, pattern);
                                                                                     }
                                                                                 }));
        }

        attemptTemplateRegistration(resolved, originalText, namespace, intentName);
    }

    private void attemptTemplateRegistration(IntentResolution.Resolved resolved, String originalText,
                                             String namespace, String intentName) {
        if (resolved.extractedFields().isEmpty()) {return;}

        String templatePattern = deriveTemplate(originalText, resolved.extractedFields());
        int    fixedWordCount  = countFixedWords(templatePattern, resolved.extractedFields().keySet());

        if (fixedWordCount < 2) {return;}

        Map<String, String> fieldTypes = resolveFieldTypes(namespace, intentName, resolved.extractedFields());

        corpusRegistry.resolve(namespace).ifPresent(corpus -> {
            corpus.registerTemplate(intentName, templatePattern, fieldTypes);
            metrics.recordTemplateRegistration(namespace);
        });
        templateRegisteredEvent.fireAsync(new io.casehub.template.registry.VariationTemplateRegisteredEvent(
                namespace, intentName, templatePattern, fieldTypes));
    }

    private String deriveTemplate(String originalText, Map<String, String> fields) {
        java.util.List<Map.Entry<String, String>> sorted = fields.entrySet().stream()
                                                                 .sorted((a, b) -> Integer.compare(b.getValue().length(), a.getValue().length()))
                                                                 .toList();
        String result = originalText;
        for (var entry : sorted) {
            result = result.replace(entry.getValue(), "{" + entry.getKey() + "}");
        }
        return result;
    }

    private Map<String, String> resolveFieldTypes(String namespace, String intentName,
                                                  Map<String, String> extractedFields) {
        java.util.LinkedHashMap<String, String> fieldTypes = new java.util.LinkedHashMap<>();
        templateRegistry.schema(namespace, intentName).ifPresent(schema -> {
            for (String fieldName : extractedFields.keySet()) {
                io.casehub.yaml.core.resolver.VariableConstraint constraint = schema.variables().get(fieldName);
                if (constraint != null) {
                    fieldTypes.put(fieldName, VariableConstraintMapper.toSlotTypeName(constraint));
                } else {
                    fieldTypes.put(fieldName, "ANY");
                }
            }
        });
        if (fieldTypes.isEmpty()) {
            extractedFields.keySet().forEach(k -> fieldTypes.put(k, "ANY"));
        }
        return fieldTypes;
    }

    private static int countFixedWords(String templatePattern, java.util.Set<String> fieldNames) {
        String stripped = templatePattern;
        for (String name : fieldNames) {
            stripped = stripped.replace("{" + name + "}", " ");
        }
        return (int) java.util.Arrays.stream(stripped.trim().split("\\s+"))
                                     .filter(w -> !w.isBlank())
                                     .count();
    }


    @Override
    public void confirmComposed(IntentResolution.Composed composed, String originalText) {
        IntentFeedback.super.confirmComposed(composed, originalText);

        List<ResolvedStep> steps = composed.clauses().stream()
                                           .filter(c -> c.resolution() instanceof IntentResolution.Resolved)
                                           .map(c -> {
                                               var resolved = (IntentResolution.Resolved) c.resolution();
                                               return new ResolvedStep(
                                                       resolved.intent(), c.clauseText(), resolved.extractedFields());
                                           })
                                           .toList();

        if (steps.size() >= 2) {
            String namespace = steps.get(0).intent().namespace();
            try {
                sessionReporter.reportSession(namespace, steps, composed.mode());
            } catch (Exception e) {
                LOG.log(Level.WARNING, "CompositionObserver reporting failed", e);
            }
        }
    }

    @Override
    public void reject(final IntentResolution.Resolved resolved, final String originalText) {
        Objects.requireNonNull(resolved, "resolved");
        Objects.requireNonNull(originalText, "originalText");

        if (resolved.patternIndex() >= 0) {
            rejectedEvent.fireAsync(new VariationRejectedEvent(
                    resolved.intent().namespace(),
                    resolved.intent().name(),
                    resolved.patternIndex(),
                    originalText));
        }
    }
}
