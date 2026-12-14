package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.VariationCorpus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.logging.Level;
import java.util.logging.Logger;

@ApplicationScoped
public class VariationSeedingObserver {

    private static final Logger LOG = Logger.getLogger(VariationSeedingObserver.class.getName());

    private final java.util.function.Supplier<java.util.Optional<VariationCorpus>>       corpusSupplier;
    private final java.util.function.Supplier<java.util.Optional<IntentVariationSeeder>> seederSupplier;

    /**
     * Both the corpus and the seeder are optional: applications that include
     * intent-normaliser without the variation-corpus module have no
     * {@link VariationCorpus} bean, and seeding is then skipped.
     */
    @Inject
    public VariationSeedingObserver(Instance<VariationCorpus> corpusInstance,
                                    Instance<IntentVariationSeeder> seederInstance) {
        this(() -> corpusInstance.isResolvable()
                   ? java.util.Optional.of(corpusInstance.get())
                   : java.util.Optional.empty(),
             () -> seederInstance.isResolvable()
                   ? java.util.Optional.of(seederInstance.get())
                   : java.util.Optional.empty());
    }

    /**
     * For tests — supply a seeder directly (or empty for no-op).
     */
    VariationSeedingObserver(VariationCorpus corpus,
                             java.util.function.Supplier<java.util.Optional<IntentVariationSeeder>> seederSupplier) {
        this(() -> java.util.Optional.of(corpus), seederSupplier);
    }

    /**
     * For tests — supply the corpus and seeder lookups directly.
     */
    VariationSeedingObserver(java.util.function.Supplier<java.util.Optional<VariationCorpus>> corpusSupplier,
                             java.util.function.Supplier<java.util.Optional<IntentVariationSeeder>> seederSupplier) {
        this.corpusSupplier = corpusSupplier;
        this.seederSupplier = seederSupplier;
    }

    public void onIntentRegistered(@Observes IntentRegisteredEvent event) {
        var intent = event.intent();
        var maybeCorpus = corpusSupplier.get();
        if (maybeCorpus.isEmpty()) {return;}
        var corpus = maybeCorpus.get();
        seederSupplier.get().ifPresent(seeder -> {
            if (!corpus.variationsOf(intent.name()).isEmpty()) {return;}
            try {
                var variations = seeder.seed(intent);
                if (!variations.isEmpty()) {
                    corpus.register(intent.name(), variations);
                    LOG.fine(() -> "Seeded " + variations.size() + " variations for intent '"
                                   + intent.name() + "' in namespace '" + intent.namespace() + "'");
                }
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Variation seeding failed for intent '" + intent.name() + "'", e);
            }
        });
    }
}
