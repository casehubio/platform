package io.casehub.template.registry.nlp.svo;

import io.casehub.platform.api.nlp.NormalisedText;
import io.casehub.platform.api.nlp.TextNormaliser;
import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.NlpTokenizer;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lemmatisation-based normaliser backed by an {@link NlpTokenizer}.
 * Tokenizes the input, extracts lemmas, and joins them as the canonical form.
 * When lemmatisation changes the text, the lowercased original is included
 * as a variant.
 */
public final class LemmaTextNormaliser implements TextNormaliser {

    private final NlpTokenizer tokenizer;

    public LemmaTextNormaliser(NlpTokenizer tokenizer) {
        this.tokenizer = Objects.requireNonNull(tokenizer);
    }

    @Override
    public NormalisedText normalise(String text) {
        if (text.isEmpty()) {
            return new NormalisedText("", Set.of());
        }

        List<AnnotatedToken> tokens = tokenizer.tokenize(text);
        if (tokens.isEmpty()) {
            return new NormalisedText("", Set.of());
        }

        String canonical = tokens.stream()
                .map(AnnotatedToken::lemma)
                .collect(Collectors.joining(" "));

        String lowered = text.toLowerCase(Locale.ROOT);
        Set<String> variants = canonical.equals(lowered)
                ? Set.of()
                : Set.of(lowered);

        return new NormalisedText(canonical, variants);
    }
}
