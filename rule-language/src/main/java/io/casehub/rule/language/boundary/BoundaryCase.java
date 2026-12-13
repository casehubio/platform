package io.casehub.rule.language.boundary;

import io.casehub.rule.language.evaluation.EvalWorld;

public record BoundaryCase(EvalWorld world, String description) {}
