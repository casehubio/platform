package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.tree.Action;
import io.casehub.rule.language.api.tree.RuleTree;

import java.util.List;

public final class RuleParser {

    private final ModelDescriptor descriptor;
    private final ClauseChecker checker;

    public RuleParser(ModelDescriptor descriptor) {
        this.descriptor = descriptor;
        this.checker = ClauseChecker.forModel(descriptor);
    }

    public RuleParseResult parseRule(String ruleText) {
        var structural = OutlineParser.parseStructure(ruleText);

        if (!structural.diagnostics().isEmpty()) {
            return new RuleParseResult.Rejected(structural.diagnostics());
        }

        if (!(structural.tree() instanceof StructuralTree.Rule rule)) {
            return new RuleParseResult.Rejected(List.of(
                    new RuleDiagnostic(RuleDiagnosticReason.UNKNOWN_KEYWORD, 0,
                            "Expected a Rule, got " + (structural.tree() == null ? "null" : structural.tree().getClass().getSimpleName()))));
        }

        if (rule.when() == null) {
            return new RuleParseResult.Rejected(List.of(
                    new RuleDiagnostic(RuleDiagnosticReason.MISSING_WHEN, 0, "No When clause")));
        }

        var walker = new ScopeWalker(checker, descriptor);
        var conditions = walker.walk(rule.when());

        var walkerDiags = walker.diagnostics();
        if (!walkerDiags.isEmpty()) {
            return new RuleParseResult.Rejected(walkerDiags);
        }

        List<Action> actions = List.of();

        var tree = new RuleTree(rule.name(), conditions, actions, ruleText);
        return new RuleParseResult.Accepted(tree);
    }
}
