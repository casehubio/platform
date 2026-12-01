package io.casehub.rule.language;

public record RuleDiagnostic(RuleDiagnosticReason reason, int line, String message) {}
