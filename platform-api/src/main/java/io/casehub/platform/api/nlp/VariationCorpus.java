package io.casehub.platform.api.nlp;

import java.util.Optional;
import java.util.Set;

/**
 * A corpus mapping surface forms to canonical intents.
 *
 * <p>Variations are populated from two sources:
 * <ul>
 *   <li><b>Design time</b> — an LLM generates candidate variations for each
 *       canonical intent; a reviewer admits them into the corpus.
 *   <li><b>Runtime learning</b> — when a surface form is successfully matched
 *       to a canonical intent (by normalisation, similarity scoring, or LLM
 *       confirmation), it is registered as a new variation.
 * </ul>
 *
 * <p>Implementations must be thread-safe. Lookup must be fast — it sits
 * on the matching hot path.
 */
public interface VariationCorpus {

    /**
     * Returns the canonical form for a known surface form, or empty
     * if the surface form is not in this corpus. A canonical form
     * maps to itself.
     */
    Optional<String> lookup(String surfaceForm);

    /**
     * Registers a canonical form with its variation set. If the canonical
     * already exists, the new variations are merged with the existing set.
     */
    void register(String canonical, Set<String> variations);

    /**
     * Returns all known surface-form variations for a canonical form,
     * excluding the canonical itself. Empty if the canonical is unknown.
     */
    Set<String> variationsOf(String canonical);

    /**
     * Returns the number of distinct canonical entries in this corpus.
     */
    int size();

    default Optional<VariationLookupResult> lookupWithTemplates(String input) {
        return lookup(input).map(VariationLookupResult.LiteralMatch::new);
    }

    default void registerTemplate(String canonical, String templatePattern,
                                  java.util.Map<String, String> fieldTypes) {}

}
