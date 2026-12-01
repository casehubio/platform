package io.casehub.rule.language;

import io.casehub.rule.language.api.tree.DefinitionTree;

import java.util.List;

public sealed interface DefinitionParseResult {
    record Accepted(DefinitionTree tree) implements DefinitionParseResult {}
    record Rejected(List<RuleDiagnostic> diagnostics) implements DefinitionParseResult {
        public Rejected { diagnostics = List.copyOf(diagnostics); }
    }
}
