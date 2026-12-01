package io.casehub.rule.language;

import io.casehub.rule.language.api.ActionId;
import io.casehub.rule.language.api.TypeId;

import java.util.Map;

public record ActionForm(ActionId id, String pattern, Map<String, TypeId> parameters) {
    public ActionForm { parameters = Map.copyOf(parameters); }
}
