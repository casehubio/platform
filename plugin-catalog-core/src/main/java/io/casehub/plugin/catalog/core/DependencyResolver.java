package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.PluginManifest;

import java.util.*;

public final class DependencyResolver {

    public static class CycleException extends RuntimeException {
        private final List<String> cyclePath;
        public CycleException(List<String> cyclePath) {
            super("Dependency cycle detected: " + String.join(" → ", cyclePath));
            this.cyclePath = List.copyOf(cyclePath);
        }
        public List<String> cyclePath() { return cyclePath; }
    }

    public static List<PluginManifest> resolve(Collection<PluginManifest> plugins) {
        if (plugins.isEmpty()) { return List.of(); }

        Map<String, PluginManifest> byName = new LinkedHashMap<>();
        Map<String, Set<String>> capProviders = new HashMap<>();

        for (var p : plugins) {
            byName.put(p.identity().name(), p);
            for (var cap : p.capabilities().provides()) {
                capProviders.computeIfAbsent(cap.namespace() + ":" + cap.name(),
                    k -> new LinkedHashSet<>()).add(p.identity().name());
            }
        }

        Map<String, Set<String>> deps = new LinkedHashMap<>();
        for (var p : plugins) {
            var pluginDeps = new LinkedHashSet<String>();
            for (var req : p.capabilities().requires()) {
                String key = req.namespace() + ":" + req.name();
                var providers = capProviders.getOrDefault(key, Set.of());
                for (String provider : providers) {
                    if (!provider.equals(p.identity().name())) {
                        pluginDeps.add(provider);
                    }
                }
            }
            deps.put(p.identity().name(), pluginDeps);
        }

        List<String> sorted = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        Set<String> inStack = new LinkedHashSet<>();

        for (String name : byName.keySet()) {
            if (!visited.contains(name)) {
                topoSort(name, deps, visited, inStack, sorted);
            }
        }

        return sorted.stream().map(byName::get).toList();
    }

    private static void topoSort(String node, Map<String, Set<String>> deps,
                                  Set<String> visited, Set<String> inStack,
                                  List<String> sorted) {
        if (inStack.contains(node)) {
            List<String> cycle = new ArrayList<>(inStack);
            cycle.add(node);
            int start = cycle.indexOf(node);
            throw new CycleException(cycle.subList(start, cycle.size()));
        }
        if (visited.contains(node)) { return; }

        inStack.add(node);
        for (String dep : deps.getOrDefault(node, Set.of())) {
            topoSort(dep, deps, visited, inStack, sorted);
        }
        inStack.remove(node);
        visited.add(node);
        sorted.add(node);
    }

    private DependencyResolver() {}
}
