package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.PendingVariation;
import io.casehub.platform.api.nlp.PendingVariationHandler;
import io.casehub.platform.api.nlp.VariationCorpusRegistry;

import java.util.Set;

public class NoOpPendingVariationHandler implements PendingVariationHandler {

    private final VariationCorpusRegistry registry;

    public NoOpPendingVariationHandler(VariationCorpusRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void submit(PendingVariation v) {
        registry.resolve(v.corpus()).ifPresent(corpus ->
            corpus.register(v.canonical(), Set.of(v.surfaceForm()),
                v.source(), v.origin()));
    }
}
