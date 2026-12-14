package io.casehub.platform.api.nlp;

import java.util.Map;
import java.util.Objects;

public record TemplateDetail(
    String canonical,
    String pattern,
    Map<String, String> fieldTypes
) {
    public TemplateDetail {
        Objects.requireNonNull(canonical);
        Objects.requireNonNull(pattern);
        fieldTypes = Map.copyOf(fieldTypes);
    }
}
