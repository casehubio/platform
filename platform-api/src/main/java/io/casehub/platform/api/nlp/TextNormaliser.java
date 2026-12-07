package io.casehub.platform.api.nlp;

/**
 * Transforms raw text into a normalised form suitable for matching.
 *
 * <p>Implementations define what "normalisation" means for their domain:
 * tokenisation, lemmatisation, case folding, morphological reduction, or
 * any combination. The contract is that two strings which should match
 * produce {@link NormalisedText} values whose {@linkplain NormalisedText#canonical()
 * canonical} forms are equal, or whose {@linkplain NormalisedText#variants()
 * variants} overlap.
 *
 * <p>Implementations must be stateless and thread-safe.
 */
@FunctionalInterface
public interface TextNormaliser {

    NormalisedText normalise(String text);
}
