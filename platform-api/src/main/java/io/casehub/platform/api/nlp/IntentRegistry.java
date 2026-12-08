package io.casehub.platform.api.nlp;

import java.util.Optional;
import java.util.Set;

/**
 * Registry of known intents by namespace. Separate from what phrasings match them
 * ({@link VariationCorpus}) and which phrasing matches a given text
 * ({@link IntentNormaliser}).
 */
public interface IntentRegistry {

    void register(AtomicIntent intent);

    Optional<AtomicIntent> resolve(String name, String namespace);

    Set<AtomicIntent> allIntents(String namespace);
}
