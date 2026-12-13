package io.casehub.platform.api.nlp;

import java.util.Objects;

public record PolitenessResult(PolitenesDegree degree, String canonical) {

    public PolitenessResult {
        Objects.requireNonNull(degree, "degree");
        Objects.requireNonNull(canonical, "canonical");
    }
}
