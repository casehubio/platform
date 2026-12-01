package io.casehub.rule.language;

import io.casehub.rule.language.api.DefinitionId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.DefinitionTree;

import java.util.*;

public final class DefinitionRegistry {

    private final Map<DefinitionId, DefinitionTree> definitions = new LinkedHashMap<>();
    private final Map<DefinitionId, Set<DefinitionId>> dependencies = new LinkedHashMap<>();

    public void register(DefinitionTree definition) {
        definitions.put(definition.id(), definition);
    }

    public DefinitionTree resolve(DefinitionId id) {
        return definitions.get(id);
    }

    public DefinitionTree resolveByAdjective(String adjective) {
        for (var def : definitions.values()) {
            if (def.adjective().equals(adjective)) return def;
        }
        return null;
    }

    public ConditionGroup expand(DefinitionId id, BindingId argument) {
        var def = definitions.get(id);
        if (def == null) return null;
        return def.conditions();
    }

    public void addDependency(DefinitionId from, DefinitionId to) {
        dependencies.computeIfAbsent(from, k -> new LinkedHashSet<>()).add(to);
    }

    public boolean hasCycle(DefinitionId start) {
        var visited = new HashSet<DefinitionId>();
        var stack = new ArrayDeque<DefinitionId>();
        stack.push(start);

        while (!stack.isEmpty()) {
            var current = stack.pop();
            if (!visited.add(current) && current.equals(start) && visited.size() > 1) {
                return true;
            }
            var deps = dependencies.get(current);
            if (deps != null) {
                for (var dep : deps) {
                    if (dep.equals(start)) return true;
                    if (!visited.contains(dep)) stack.push(dep);
                }
            }
        }
        return false;
    }

    public Collection<DefinitionTree> all() {
        return Collections.unmodifiableCollection(definitions.values());
    }
}
