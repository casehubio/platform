package io.casehub.rule.language.boundary;

import java.util.List;

public record BoundaryExampleSet(String ruleName,
                                  BoundaryCase typicalCase,
                                  List<BoundaryCase> otherCases,
                                  List<BoundaryRow> rows,
                                  List<LintWarning> lints) {
    public BoundaryExampleSet {
        otherCases = List.copyOf(otherCases);
        rows = List.copyOf(rows);
        lints = List.copyOf(lints);
    }
}
