package io.casehub.rule.language.drl;

import java.util.List;

public record DrlAccumulate(
        String sourceType,
        String sourceVar,
        List<String> sourceConstraints,
        String fromExpression,
        String propertyBinding,
        String resultVar,
        String function,
        String functionArg,
        String constraintOp,
        String constraintValue
) {
    public DrlAccumulate {
        sourceConstraints = List.copyOf(sourceConstraints);
    }
}
