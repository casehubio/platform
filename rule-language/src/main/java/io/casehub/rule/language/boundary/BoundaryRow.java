package io.casehub.rule.language.boundary;

import io.casehub.rule.language.evaluation.EvalWorld;

public record BoundaryRow(String conditionLabel,
                           EvalWorld nonFiringWorld, String nonFiringText,
                           EvalWorld firingWorld,    String firingText) {}
