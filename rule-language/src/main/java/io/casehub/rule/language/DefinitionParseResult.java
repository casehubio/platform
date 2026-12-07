package io.casehub.rule.language;

import io.casehub.rule.language.api.MatchResult.VerificationResult;
import io.casehub.rule.language.api.tree.DefinitionTree;

import java.util.List;

public sealed interface DefinitionParseResult {
    record Accepted(DefinitionTree tree, VerificationResult validations) implements DefinitionParseResult {
        public Accepted(DefinitionTree tree) { this(tree, VerificationResult.allPassed()); }
    }
    record Rejected(List<RuleDiagnostic> diagnostics) implements DefinitionParseResult {
        public Rejected { diagnostics = List.copyOf(diagnostics); }
    }
}
