package io.casehub.rule.language.boundary;

import io.casehub.rule.language.evaluation.EvalWorld;

public record ExpectedCase(EvalWorld world, boolean expectFires, String description) {}
