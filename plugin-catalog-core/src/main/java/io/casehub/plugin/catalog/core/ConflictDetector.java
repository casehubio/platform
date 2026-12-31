package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;

import java.util.*;

public final class ConflictDetector {

    public static List<Conflict> detect(Collection<PluginManifest> manifests) {
        Map<String, PluginManifest> seen = new HashMap<>();
        List<Conflict> conflicts = new ArrayList<>();

        for (var manifest : manifests) {
            for (var cap : manifest.capabilities().provides()) {
                String key = cap.namespace() + ":" + cap.name();
                var existing = seen.get(key);
                if (existing != null
                        && !existing.identity().equals(manifest.identity())) {
                    conflicts.add(new Conflict(
                        existing.identity(), manifest.identity(),
                        cap, ConflictKind.DUPLICATE_PROVIDER));
                } else {
                    seen.put(key, manifest);
                }
            }
        }

        return List.copyOf(conflicts);
    }

    private ConflictDetector() {}
}
