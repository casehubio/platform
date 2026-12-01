package io.casehub.rule.language.drl;

import java.util.List;

public record DrlGroup(String keyword, List<String> elements) {
    public DrlGroup { elements = List.copyOf(elements); }
}
