package io.casehub.platform.api.nlp;

import java.util.Objects;
import java.util.Set;

/**
 * The result of normalising a text string: a primary canonical form
 * and a set of alternative forms that should also match.
 *
 * <p>The canonical form is the preferred normalised representation.
 * Variants capture alternative readings that a consumer should treat
 * as equivalent — for example, lemma variations, spelling alternatives,
 * or morphological forms that the normaliser considers interchangeable.
 *
 * <p>The variants set is defensively copied on construction and is
 * unmodifiable.
 *
 * @param canonical the primary normalised form, never {@code null}
 * @param variants  alternative forms that should also match, never {@code null}
 */
public record NormalisedText(String canonical, Set<String> variants) {

    public NormalisedText {
        Objects.requireNonNull(canonical);
        variants = Set.copyOf(variants);
    }
}
