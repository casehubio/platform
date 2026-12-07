package io.casehub.platform.api.nlp;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class NormalisationChain implements TextNormaliser {

    private final List<TextNormaliser> stages;

    public NormalisationChain(List<TextNormaliser> stages) {
        Objects.requireNonNull(stages);
        this.stages = List.copyOf(stages);
    }

    public NormalisationChain(TextNormaliser... stages) {
        this(List.of(stages));
    }

    @Override
    public NormalisedText normalise(String text) {
        if (stages.isEmpty()) {
            return new NormalisedText(text, Set.of());
        }

        String canonical = text;
        var allVariants = new LinkedHashSet<String>();

        for (TextNormaliser stage : stages) {
            NormalisedText result = stage.normalise(canonical);
            canonical = result.canonical();
            allVariants.addAll(result.variants());
        }

        return new NormalisedText(canonical, allVariants);
    }
}
