package io.casehub.rule.language;

import io.casehub.rule.language.api.MatchResult.VerificationResult;
import io.casehub.rule.language.api.tree.RuleTree;

import java.util.List;

public sealed interface RuleParseResult {
    record Accepted(RuleTree tree, VerificationResult validations) implements RuleParseResult {
        public Accepted(RuleTree tree) { this(tree, VerificationResult.allPassed()); }
    }
    record Rejected(List<RuleDiagnostic> diagnostics) implements RuleParseResult {
        public Rejected { diagnostics = List.copyOf(diagnostics); }
    }
}
