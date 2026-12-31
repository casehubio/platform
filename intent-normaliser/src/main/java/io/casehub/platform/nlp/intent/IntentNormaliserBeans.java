package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CalibrationStore;
import io.casehub.platform.api.nlp.PolitenessTextNormaliser;
import io.casehub.platform.api.nlp.PolitenessPenaltyPolicy;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class IntentNormaliserBeans {

    @Produces
    @ApplicationScoped
    IntentMetrics intentMetrics() {
        return new IntentMetrics();
    }

    @Produces
    @ApplicationScoped
    TemplateBackedIntentNormaliser templateBackedIntentNormaliser(
            final UnifiedTemplateRegistry registry,
            final CalibrationStore calibrationStore,
            final VariationCorpusRegistry corpusRegistry,
            final IntentMetrics metrics,
            final Instance<PolitenessTextNormaliser> politeness) {
        return new TemplateBackedIntentNormaliser(
                registry,
                TemplateBackedIntentNormaliser.DEFAULT_AMBIGUITY_MARGIN,
                calibrationStore,
                politeness.isResolvable() ? politeness.get() : null,
                PolitenessPenaltyPolicy.defaults(),
                corpusRegistry,
                metrics);
    }
}
