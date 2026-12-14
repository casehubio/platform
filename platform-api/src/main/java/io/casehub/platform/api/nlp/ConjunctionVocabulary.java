package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Objects;

public interface ConjunctionVocabulary {

    String language();

    List<ConjunctionEntry> conjunctions();

    record ConjunctionEntry(String pattern, CompositionMode mode) {
        public ConjunctionEntry {
            Objects.requireNonNull(pattern, "pattern");
            Objects.requireNonNull(mode, "mode");
        }
    }
}
