package io.casehub.plugin.manifest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

public final class CapabilityValidator {

    public record Violation(String pluginName, String pluginVersion, String message) {}

    public static List<Violation> validate(
            Collection<PluginManifest> manifests,
            String runtimeVersion,
            Set<String> availableCapabilities) {

        List<Violation> violations = new ArrayList<>();

        for (PluginManifest manifest : manifests) {
            var caps = manifest.capabilities();
            if (caps == null || caps.equals(PluginCapabilities.NONE)) {
                continue;
            }

            String pluginName = manifest.identity().name();
            String pluginVersion = manifest.identity().version();

            for (Capability req : caps.requires()) {
                if ("runtime".equals(req.namespace())) {
                    if (req.constraint() != null
                            && !"unknown".equals(runtimeVersion)
                            && !VersionRangeChecker.contains(req.constraint(), runtimeVersion)) {
                        violations.add(new Violation(pluginName, pluginVersion,
                            "Runtime version %s is outside required range %s"
                                .formatted(runtimeVersion, req.constraint())));
                    }
                } else {
                    String capKey = req.namespace() + ":" + req.name();
                    if (!availableCapabilities.contains(capKey)) {
                        violations.add(new Violation(pluginName, pluginVersion,
                            "Required capability '%s:%s' is not available"
                                .formatted(req.namespace(), req.name())));
                    }
                }
            }
        }

        return List.copyOf(violations);
    }

    public static String formatViolations(List<Violation> violations) {
        var sb = new StringBuilder("Plugin validation failed:\n");
        var byPlugin = new LinkedHashMap<String, List<Violation>>();
        for (var v : violations) {
            byPlugin.computeIfAbsent(v.pluginName() + " v" + v.pluginVersion(),
                k -> new ArrayList<>()).add(v);
        }
        for (var entry : byPlugin.entrySet()) {
            sb.append("  ").append(entry.getKey()).append(":\n");
            for (var v : entry.getValue()) {
                sb.append("    - ").append(v.message()).append("\n");
            }
        }
        return sb.toString().stripTrailing();
    }

    private CapabilityValidator() {}
}
