package io.casehub.rule.language.matching;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.Diagnostic;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.StatementKind;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.Clause;

import java.util.ArrayList;
import java.util.List;

public final class ItemChecker {

    private final ClauseChecker clauseChecker;

    public ItemChecker(ClauseChecker clauseChecker) {
        this.clauseChecker = clauseChecker;
    }

    public ItemResult check(List<String> lines, TypeId rootType,
                            Lexicon lexicon, ModelDescriptor model) {
        TypeDescriptor rootTypeDesc = model.type(rootType.name());
        if (rootTypeDesc == null) {
            return ItemResult.rejected(List.of(new Diagnostic(
                    Diagnostic.Reason.NO_SHAPE_MATCHED, "", null, null, null)));
        }

        List<Clause>        trees          = new ArrayList<>();
        List<String>        canonicalTexts = new ArrayList<>();
        List<StatementKind> kinds          = new ArrayList<>();
        List<Diagnostic>    diagnostics    = new ArrayList<>();

        for (String line : lines) {
            ClauseResult result = clauseChecker.check(line, rootTypeDesc, false);
            switch (result) {
                case ClauseResult.Accepted a -> {
                    trees.add(a.tree());
                    canonicalTexts.add(a.canonicalText());
                    kinds.add(a.kind());
                }
                case ClauseResult.Rejected r -> diagnostics.add(r.diagnostic());
                case ClauseResult.Ambiguous a -> diagnostics.add(new Diagnostic(
                        Diagnostic.Reason.NO_SHAPE_MATCHED, line, null, null,
                        "Ambiguous: " + a.readings().size() + " readings"));
            }
        }

        if (!diagnostics.isEmpty()) {
            return ItemResult.rejected(diagnostics);
        }
        return ItemResult.accepted(trees, canonicalTexts, kinds);
    }
}
