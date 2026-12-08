package io.casehub.yaml.step.plugin;

import io.casehub.platform.api.nlp.TextNormaliser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class NormalisedMatcherRegistrar {

    @Inject
    TextNormaliser normaliser;

    void register(@Observes @Initialized(ApplicationScoped.class) Object event) {
        MatcherRegistry.register("contains-normalised",
                MatcherRegistry.containsNormalisedMatcher(normaliser));
    }
}
