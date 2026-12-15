package io.casehub.rule.language;

import io.casehub.rule.language.api.DefinitionId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.DefinitionTree;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
        if (hasCycle(id)) {return null;}
        return expandInternal(id, argument, new java.util.HashSet<>());
    }

    private io.casehub.rule.language.api.tree.ConditionGroup expandInternal(
            DefinitionId id, io.casehub.rule.language.api.tree.BindingId argument,
            Set<DefinitionId> visiting) {
        if (!visiting.add(id)) {return null;}
        var def = definitions.get(id);
        if (def == null) {return null;}

        var expandedItems = new java.util.ArrayList<io.casehub.rule.language.api.tree.ConditionItem>();
        for (var item : def.conditions().items()) {
            if (item instanceof io.casehub.rule.language.api.tree.ConditionItem.Line line
                && line.clause() instanceof io.casehub.rule.language.api.tree.Clause.DefinitionRef ref) {
                var inner = expandInternal(ref.definitionId(), argument, visiting);
                if (inner != null) {
                    expandedItems.add(new io.casehub.rule.language.api.tree.ConditionItem.Nested(inner));
                }
            } else {
                expandedItems.add(item);
            }
        }
        visiting.remove(id);
        return new io.casehub.rule.language.api.tree.ConditionGroup(def.conditions().kind(), expandedItems);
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
