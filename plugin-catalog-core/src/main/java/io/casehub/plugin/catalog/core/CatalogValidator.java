package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.stream.Collectors;

@ApplicationScoped
public class CatalogValidator {

    private final PluginCatalog catalog;

    @Inject
    public CatalogValidator(PluginCatalog catalog) {
        this.catalog = catalog;
    }

    public void validateAll(String runtimeVersion) {
        var manifests = catalog.all();
        var available = manifests.stream()
            .flatMap(m -> m.capabilities().provides().stream())
            .map(c -> c.namespace() + ":" + c.name())
            .collect(Collectors.toSet());

        var violations = CapabilityValidator.validate(manifests, runtimeVersion, available);
        if (!violations.isEmpty()) {
            throw new IllegalStateException(CapabilityValidator.formatViolations(violations));
        }

        var conflicts = catalog.conflicts();
        if (!conflicts.isEmpty()) {
            var sb = new StringBuilder("Plugin capability conflicts:\n");
            for (var c : conflicts) {
                sb.append("  %s and %s both provide %s:%s\n".formatted(
                    c.provider1().name(), c.provider2().name(),
                    c.contested().namespace(), c.contested().name()));
            }
            throw new IllegalStateException(sb.toString().stripTrailing());
        }
    }
}
