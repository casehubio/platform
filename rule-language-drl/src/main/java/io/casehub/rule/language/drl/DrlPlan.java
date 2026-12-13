package io.casehub.rule.language.drl;

import java.util.List;

public record DrlPlan(String ruleName, String packageName, List<DrlPattern> patterns,
                      List<DrlAccumulate> accumulates, List<String> consequences,
                      List<String> sequencePatterns) {
    public DrlPlan {
        patterns         = List.copyOf(patterns);
        accumulates      = List.copyOf(accumulates);
        consequences     = List.copyOf(consequences);
        sequencePatterns = List.copyOf(sequencePatterns);
    }

    public DrlPlan(String ruleName, String packageName, List<DrlPattern> patterns, List<String> consequences) {
        this(ruleName, packageName, patterns, List.of(), consequences, List.of());
    }
}
