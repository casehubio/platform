package io.casehub.rule.language.evaluation;

import io.casehub.rule.language.api.tree.BindingId;

import java.util.Map;

public record EvalWorld(Map<BindingId, FactObject> bindings) {

    public EvalWorld { bindings = Map.copyOf(bindings); }

    public FactObject resolve(BindingId id) {
        var fact = bindings.get(id);
        if (fact == null) throw new IllegalArgumentException("No binding for " + id);
        return fact;
    }
}
