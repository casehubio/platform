package io.casehub.rule.language.boundary;

import io.casehub.rule.language.evaluation.EvalOutcome;

public record ExpectedCaseFailure(ExpectedCase expected, EvalOutcome actual) {}
