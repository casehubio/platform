package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.PluginManifest;
import java.util.Map;
import java.util.Optional;

public record PlaybookExtension(
    String displayName,
    String category,
    String triggerType,
    Map<String, String> hero,
    String estimated
) {
    public static Optional<PlaybookExtension> from(PluginManifest m) {
        var ext = m.extensions().get("playbook");
        if (ext == null) return Optional.empty();
        var displayName = ext.get("displayName");
        var category = ext.get("category");
        if (!(displayName instanceof String dn) || !(category instanceof String cat)) {
            return Optional.empty();
        }
        var triggerType = ext.get("triggerType") instanceof String tt ? tt : null;
        var estimated = ext.get("estimated") instanceof String est ? est : null;
        Map<String, String> hero = null;
        if (ext.get("hero") instanceof Map<?,?> heroMap && heroMap.get("title") instanceof String ht) {
            hero = Map.of(
                "title", ht,
                "subtitle", heroMap.get("subtitle") instanceof String hs ? hs : "",
                "icon", heroMap.get("icon") instanceof String hi ? hi : ""
            );
        }
        return Optional.of(new PlaybookExtension(dn, cat, triggerType, hero, estimated));
    }
}
