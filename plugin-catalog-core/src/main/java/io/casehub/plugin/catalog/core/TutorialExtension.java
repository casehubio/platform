package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.PluginManifest;
import java.util.Optional;

public record TutorialExtension(
    String difficulty,
    String area,
    String estimated,
    String contentType
) {
    public static Optional<TutorialExtension> from(PluginManifest m) {
        var ext = m.extensions().get("tutorial");
        if (ext == null) return Optional.empty();
        var area = ext.get("area");
        var contentType = ext.get("contentType");
        if (!(area instanceof String a) || !(contentType instanceof String ct)) {
            return Optional.empty();
        }
        var difficulty = ext.get("difficulty") instanceof String d ? d : null;
        var estimated = ext.get("estimated") instanceof String e ? e : null;
        return Optional.of(new TutorialExtension(difficulty, a, estimated, ct));
    }
}
