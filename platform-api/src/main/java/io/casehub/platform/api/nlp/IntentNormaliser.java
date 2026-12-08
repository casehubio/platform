package io.casehub.platform.api.nlp;

/**
 * Resolves raw text into an intent within a namespace.
 *
 * <p>Implementations decide which resolution tiers to try and in what order
 * (e.g. regex → structural NLP → LLM fallback). The result is one of four
 * states in {@link IntentResolution}.
 */
@FunctionalInterface
public interface IntentNormaliser {

    IntentResolution resolve(String text, String namespace);
}
