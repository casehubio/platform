package io.casehub.platform.api.nlp;

import java.util.Locale;
import java.util.Set;

/**
 * Unicode case-folding normaliser using {@link Locale#ROOT} for
 * consistent cross-locale behaviour. Produces no variants — case
 * folding is a one-to-one mapping.
 */
public final class CaseFoldingTextNormaliser implements TextNormaliser {

    @Override
    public NormalisedText normalise(String text) {
        return new NormalisedText(text.toLowerCase(Locale.ROOT), Set.of());
    }
}
