package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.DefinitionId;
import io.casehub.rule.language.api.TypeId;

public record DefinitionTree(DefinitionId id, String adjective, TypeId subjectType,
                              ConditionGroup conditions, String sourceText) {}
