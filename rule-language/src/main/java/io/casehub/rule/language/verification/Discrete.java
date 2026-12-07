package io.casehub.rule.language.verification;

import java.util.LinkedHashSet;
import java.util.Set;

public record Discrete(Set<String> values) {

    public Discrete { values = Set.copyOf(values); }

    public boolean isEmpty() { return values.isEmpty(); }

    public Discrete intersect(Discrete other) {
        var result = new LinkedHashSet<>(this.values);
        result.retainAll(other.values);
        return new Discrete(result);
    }

    public Discrete union(Discrete other) {
        var result = new LinkedHashSet<>(this.values);
        result.addAll(other.values);
        return new Discrete(result);
    }

    public Discrete complement(Set<String> domain) {
        var result = new LinkedHashSet<>(domain);
        result.removeAll(this.values);
        return new Discrete(result);
    }

    public boolean contains(Discrete other) {
        return this.values.containsAll(other.values);
    }
}
