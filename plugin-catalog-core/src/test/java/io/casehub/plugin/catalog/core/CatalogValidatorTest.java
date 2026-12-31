package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class CatalogValidatorTest {

    static PluginManifest manifest(String name, String version,
                                    List<Capability> provides,
                                    List<Capability> requires) {
        return new PluginManifest(
            new PluginIdentity(name, version, null),
            new PluginCapabilities(provides, requires),
            new PluginDiscoverability(null, List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "test", null),
            null
        );
    }

    @Test
    void allSatisfied_noException() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "rest-call", null);
        catalog.register(manifest("provider", "0", List.of(cap), List.of()));
        catalog.register(manifest("consumer", "0", List.of(), List.of(cap)));

        var validator = new CatalogValidator(catalog);
        assertThatCode(() -> validator.validateAll("1.0")).doesNotThrowAnyException();
    }

    @Test
    void missingCapability_throwsWithMessage() {
        var catalog = new DefaultPluginCatalog();
        catalog.register(manifest("consumer", "0", List.of(),
            List.of(new Capability("step.primitive", "rest-call", null))));

        var validator = new CatalogValidator(catalog);
        assertThatThrownBy(() -> validator.validateAll("1.0"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("rest-call");
    }

    @Test
    void duplicateProviders_throwsWithConflict() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "rest-call", null);
        catalog.register(manifest("plugin-a", "0", List.of(cap), List.of()));
        catalog.register(manifest("plugin-b", "0", List.of(cap), List.of()));

        var validator = new CatalogValidator(catalog);
        assertThatThrownBy(() -> validator.validateAll("1.0"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("plugin-a")
            .hasMessageContaining("plugin-b");
    }
}
