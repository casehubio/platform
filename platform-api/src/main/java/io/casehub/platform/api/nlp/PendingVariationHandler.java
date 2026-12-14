package io.casehub.platform.api.nlp;

import java.util.List;

public interface PendingVariationHandler {
    void submit(PendingVariation variation);

    default void submitBatch(List<PendingVariation> variations) {
        variations.forEach(this::submit);
    }
}
