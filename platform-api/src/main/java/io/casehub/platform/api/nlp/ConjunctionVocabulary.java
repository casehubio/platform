package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Objects;

/**
 * Provides language-specific conjunction patterns for syntactic clause splitting.
 *
 * &lt;p&gt;Implementations declare a single BCP-47 language tag and return an ordered
 * list of conjunction entries. Each entry's {@code pattern} is compiled as a
 * case-insensitive regex by the splitter at startup. Longer patterns must appear
 * before shorter ones (e.g. "and then" before "and") so the splitter's
 * longest-match-first tie-breaking works correctly.
 *
 * &lt;p&gt;Implementations should be stateless and thread-safe.
 */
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
