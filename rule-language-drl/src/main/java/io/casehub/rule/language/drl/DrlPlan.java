package io.casehub.rule.language.drl;

import java.util.List;

public record DrlPlan(String ruleName, String packageName, List<DrlPattern> patterns,
                       List<String> consequences) {
    public DrlPlan { patterns = List.copyOf(patterns); consequences = List.copyOf(consequences); }
}
