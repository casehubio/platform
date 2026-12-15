package io.casehub.rule.language.boundary;

import io.casehub.rule.language.api.tree.RuleTree;
import io.casehub.rule.language.evaluation.RuleEvaluator;

import java.util.ArrayList;
import java.util.List;

public final class ExpectedCaseRunner {

    private final RuleEvaluator evaluator;

    public ExpectedCaseRunner(RuleEvaluator evaluator) { this.evaluator = evaluator; }

    public List<ExpectedCaseFailure> run(RuleTree rule, List<ExpectedCase> cases) {
        var failures = new ArrayList<ExpectedCaseFailure>();
        for (var c : cases) {
            var outcome = evaluator.evaluate(rule, c.world());
            if (outcome.fires() != c.expectFires()) {
                failures.add(new ExpectedCaseFailure(c, outcome));
            }
        }
        return failures;
    }
}
