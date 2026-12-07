package io.casehub.yaml.core.annotation;

import java.util.Map;

public sealed interface AnnotationArg {
    record Positional(String value) implements AnnotationArg {}
    record Named(String name, String value) implements AnnotationArg {}
    record NamedMap(String name, Map<String, String> values) implements AnnotationArg {}
}
