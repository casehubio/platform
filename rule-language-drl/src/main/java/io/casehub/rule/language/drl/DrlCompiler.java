package io.casehub.rule.language.drl;

import io.casehub.rule.language.FiringAnalysis;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.tree.RuleTree;

public final class DrlCompiler {

    private DrlCompiler() {}

    public static String compile(RuleTree rule, DroolsTarget target, ModelDescriptor descriptor) {
        var firingResult = FiringAnalysis.of(rule);
        var plan = DrlPlanner.plan(rule, firingResult, target, descriptor);
        return DrlEmitter.emit(plan);
    }
}
