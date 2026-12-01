package io.casehub.rule.language.drl;

import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;

import java.util.List;

public record DrlPattern(BindingId bindingId, TypeId typeId, String javaType,
                          String bindingVar, boolean existential,
                          List<String> constraints) {
    public DrlPattern { constraints = List.copyOf(constraints); }
}
