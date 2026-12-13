package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;

import java.util.Set;

/**
 * SPI for seeding initial variations when an intent is registered.
 *
 * <p>Implemented by agency (LLM-backed). When no implementation is available,
 * {@link VariationSeedingObserver} is a no-op.
 */
public interface IntentVariationSeeder {

    /**
     * Generates candidate surface-form phrasings for the given intent.
     * Returns an empty set when generation is not possible.
     */
    Set<String> seed(AtomicIntent intent);
}
