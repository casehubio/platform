package io.casehub.platform.api.nlp;

import java.util.Map;
import java.util.Objects;

public sealed interface VariationLookupResult {

    record LiteralMatch(String canonical) implements VariationLookupResult {
        public LiteralMatch { Objects.requireNonNull(canonical, "canonical"); }
    }

    record TemplateMatch(String canonical,
                         Map<String, String> extractedFields) implements VariationLookupResult {
        public TemplateMatch {
            Objects.requireNonNull(canonical, "canonical");
            extractedFields = extractedFields != null ? Map.copyOf(extractedFields) : Map.of();
        }
    }
}
