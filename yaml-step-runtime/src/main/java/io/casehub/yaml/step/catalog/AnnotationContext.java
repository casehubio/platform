package io.casehub.yaml.step.catalog;

import java.util.Map;

public record AnnotationContext(String documentType, Map<String, Object> metadata) {
    public static final AnnotationContext UNKNOWN = new AnnotationContext("unknown", Map.of());

    public AnnotationContext {
        if (documentType == null) throw new IllegalArgumentException("documentType must not be null");
        metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }
}
