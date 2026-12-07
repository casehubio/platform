package io.casehub.rule.language.verification;

import io.casehub.rule.language.api.ValueKind;

public sealed interface PropertyConstraint {
    record Range(IntervalSet intervals, ValueKind kind) implements PropertyConstraint {}
    record Enum(Discrete values, ValueKind kind) implements PropertyConstraint {}
}
