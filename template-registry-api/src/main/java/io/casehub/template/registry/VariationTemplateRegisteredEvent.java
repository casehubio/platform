package io.casehub.template.registry;

import java.util.Map;
import java.util.Objects;

public record VariationTemplateRegisteredEvent(
        String namespace,
        String intentName,
        String templatePattern,
        Map<String, String> fieldTypes
) {
    public VariationTemplateRegisteredEvent {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(intentName, "intentName");
        Objects.requireNonNull(templatePattern, "templatePattern");
        fieldTypes = fieldTypes != null ? Map.copyOf(fieldTypes) : Map.of();
    }
}
