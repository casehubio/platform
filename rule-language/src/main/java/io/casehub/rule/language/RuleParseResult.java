package io.casehub.rule.language;

import io.casehub.rule.language.api.tree.RuleTree;

import java.util.List;

public sealed interface RuleParseResult {
    record Accepted(RuleTree tree) implements RuleParseResult {}
    record Rejected(List<RuleDiagnostic> diagnostics) implements RuleParseResult {
        public Rejected { diagnostics = List.copyOf(diagnostics); }
    }
}
