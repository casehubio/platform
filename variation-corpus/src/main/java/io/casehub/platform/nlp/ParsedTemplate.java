package io.casehub.platform.nlp;

import io.casehub.rule.language.api.variation.PatternElement;

import java.util.List;
import java.util.Objects;

public record ParsedTemplate(
        String canonical,
        String rawPattern,
        List<PatternElement> elements
) {
    public ParsedTemplate {
        Objects.requireNonNull(canonical, "canonical");
        Objects.requireNonNull(rawPattern, "rawPattern");
        elements = List.copyOf(elements);
    }
}
