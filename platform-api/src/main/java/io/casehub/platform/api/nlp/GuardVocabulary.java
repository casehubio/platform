package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Objects;

public interface GuardVocabulary {

    String language();

    List<GuardPattern> guardPatterns();

    record GuardPattern(String pattern) {
        public GuardPattern {
            Objects.requireNonNull(pattern, "pattern");
        }
    }
}
