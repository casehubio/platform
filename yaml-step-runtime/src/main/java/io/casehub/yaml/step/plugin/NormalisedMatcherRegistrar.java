package io.casehub.yaml.step.plugin;

import io.casehub.platform.api.nlp.TextNormaliser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

/**
 * Replaces the default {@code contains-normalised} matcher with one backed by the application's
 * {@link TextNormaliser} bean. Without such a bean, the case-folding default registered by
 * {@link MatcherRegistry} stays in place.
 */
@ApplicationScoped
public class NormalisedMatcherRegistrar {

    @Inject
    Instance<TextNormaliser> normaliser;

    void register(@Observes @Initialized(ApplicationScoped.class) Object event) {
        if (normaliser.isUnsatisfied()) {
            return;
        }
        MatcherRegistry.register("contains-normalised",
                MatcherRegistry.containsNormalisedMatcher(normaliser.get()));
    }
}
