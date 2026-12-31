package io.casehub.plugin.manifest;

import java.util.List;
import java.util.Map;

public record PluginDiscoverability(
    String description,
    List<String> intentPatterns,
    List<String> tags,
    Map<String, Object> inputSchema,
    Map<String, Object> outputSchema
) {
    public PluginDiscoverability {
        if (intentPatterns == null) { intentPatterns = List.of(); }
        if (tags == null) { tags = List.of(); }
    }
}
