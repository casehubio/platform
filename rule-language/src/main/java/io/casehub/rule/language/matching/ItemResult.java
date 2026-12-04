package io.casehub.rule.language.matching;

import io.casehub.rule.language.api.Diagnostic;
import io.casehub.rule.language.api.StatementKind;
import io.casehub.rule.language.api.tree.Clause;

import java.util.List;

public record ItemResult(
        boolean accepted,
        List<Clause> trees,
        List<String> canonicalTexts,
        List<StatementKind> kinds,
        List<Diagnostic> diagnostics
) {
    public ItemResult {
        trees          = trees == null ? List.of() : List.copyOf(trees);
        canonicalTexts = canonicalTexts == null ? List.of() : List.copyOf(canonicalTexts);
        kinds          = kinds == null ? List.of() : List.copyOf(kinds);
        diagnostics    = diagnostics == null ? List.of() : List.copyOf(diagnostics);
    }

    public static ItemResult accepted(List<Clause> trees, List<String> canonicalTexts,
                                      List<StatementKind> kinds) {
        return new ItemResult(true, trees, canonicalTexts, kinds, List.of());
    }

    public static ItemResult rejected(List<Diagnostic> diagnostics) {
        return new ItemResult(false, List.of(), List.of(), List.of(), diagnostics);
    }
}
