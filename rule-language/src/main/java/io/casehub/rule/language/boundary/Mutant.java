package io.casehub.rule.language.boundary;

import io.casehub.rule.language.api.tree.RuleTree;

public record Mutant(String label, RuleTree mutatedTree) {}
