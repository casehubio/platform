package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class DefaultPluginCatalogTest {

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
    void emptyCatalog_returnsEmptyForAll() {
        var catalog = new DefaultPluginCatalog();
        assertThat(catalog.all()).isEmpty();
        assertThat(catalog.resolve("x", "1.0")).isEmpty();
        assertThat(catalog.providing("step.primitive", "x")).isEmpty();
        assertThat(catalog.conflicts()).isEmpty();
    }

    @Test
    void registerSingle_findableByResolveAndProviding() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "rest-call", null);
        var m = manifest("rest-call", "0", List.of(cap), List.of());

        catalog.register(m);

        assertThat(catalog.resolve("rest-call", "0")).contains(m);
        assertThat(catalog.providing("step.primitive", "rest-call")).containsExactly(m);
        assertThat(catalog.all()).containsExactly(m);
    }

    @Test
    void resolve_unknownName_returnsEmpty() {
        var catalog = new DefaultPluginCatalog();
        assertThat(catalog.resolve("unknown", "1.0")).isEmpty();
    }

    @Test
    void providing_returnsOnlyMatching() {
        var catalog = new DefaultPluginCatalog();
        var cap1 = new Capability("step.primitive", "rest-call", null);
        var cap2 = new Capability("resource.type", "endpoint", null);
        var m1 = manifest("rest-call", "0", List.of(cap1), List.of());
        var m2 = manifest("endpoint", "1", List.of(cap2), List.of());

        catalog.register(m1);
        catalog.register(m2);

        assertThat(catalog.providing("step.primitive", "rest-call")).containsExactly(m1);
        assertThat(catalog.providing("resource.type", "endpoint")).containsExactly(m2);
    }

    @Test
    void reRegister_sameIdentity_overwritesPrevious() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "x", null);
        var m1 = manifest("x", "0", List.of(cap), List.of());
        var m2 = new PluginManifest(
            new PluginIdentity("x", "0", null),
            new PluginCapabilities(List.of(cap), List.of()),
            new PluginDiscoverability("updated", List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "test", null),
            null);

        catalog.register(m1);
        catalog.register(m2);

        assertThat(catalog.all()).hasSize(1);
        assertThat(catalog.resolve("x", "0").get().discoverability().description()).isEqualTo("updated");
    }

    @Test
    void dependencyOrder_returnsProvidersBeforeConsumers() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "x", null);
        var provider = manifest("provider", "0", List.of(cap), List.of());
        var consumer = manifest("consumer", "0", List.of(), List.of(cap));

        catalog.register(consumer);
        catalog.register(provider);

        var order = catalog.dependencyOrder();
        assertThat(order.indexOf(provider)).isLessThan(order.indexOf(consumer));
    }

    @Test
    void conflicts_detectsDuplicateProviders() {
        var catalog = new DefaultPluginCatalog();
        var cap = new Capability("step.primitive", "rest-call", null);
        var m1 = manifest("plugin-a", "0", List.of(cap), List.of());
        var m2 = manifest("plugin-b", "0", List.of(cap), List.of());

        catalog.register(m1);
        catalog.register(m2);

        var conflicts = catalog.conflicts();
        assertThat(conflicts).hasSize(1);
        assertThat(conflicts.get(0).contested()).isEqualTo(cap);
    }

    @Test
    void registerAll_addsMultipleManifests() {
        var catalog = new DefaultPluginCatalog();
        var m1 = manifest("a", "0", List.of(), List.of());
        var m2 = manifest("b", "0", List.of(), List.of());

        catalog.registerAll(List.of(m1, m2));

        assertThat(catalog.all()).hasSize(2);
    }
}
