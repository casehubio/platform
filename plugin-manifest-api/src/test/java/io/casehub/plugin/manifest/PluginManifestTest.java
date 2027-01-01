package io.casehub.plugin.manifest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PluginManifestTest {

    @Test
    void allFiveFacets_populated_constructsCorrectly() {
        var identity = new PluginIdentity("test-plugin", "1.0", null);
        var caps = new PluginCapabilities(
            List.of(new Capability("step.primitive", "rest-call", null)),
            List.of());
        var disc = new PluginDiscoverability("A test plugin", List.of(), List.of(), null, null);
        var content = new PluginContent(ContentMode.REFERENCED, "java-plugin", null);
        var lifecycle = new PluginLifecycle(LifecycleStatus.ACTIVE, null);

        var manifest = new PluginManifest(identity, caps, disc, content, lifecycle);

        assertThat(manifest.identity()).isEqualTo(identity);
        assertThat(manifest.capabilities()).isEqualTo(caps);
        assertThat(manifest.discoverability()).isEqualTo(disc);
        assertThat(manifest.content()).isEqualTo(content);
        assertThat(manifest.lifecycle()).isEqualTo(lifecycle);
    }

    @Test
    void withCapabilitiesNONE_hasEmptyProvidesAndRequires() {
        var manifest = new PluginManifest(
            new PluginIdentity("empty", "1.0", null),
            PluginCapabilities.NONE,
            null, null, null);

        assertThat(manifest.capabilities().provides()).isEmpty();
        assertThat(manifest.capabilities().requires()).isEmpty();
    }

    @Test
    void nullCapabilities_defaultsToNONE() {
        var manifest = new PluginManifest(
            new PluginIdentity("empty", "1.0", null),
            null, null, null, null);

        assertThat(manifest.capabilities()).isEqualTo(PluginCapabilities.NONE);
    }

    @Test
    void nullCoordinates_doesNotBreak() {
        var identity = new PluginIdentity("test", "1.0", null);
        assertThat(identity.coordinates()).isNull();

        var manifest = new PluginManifest(identity, null, null, null, null);
        assertThat(manifest.identity().coordinates()).isNull();
    }

    @Test
    void nullLifecycle_defaultsToActive() {
        var manifest = new PluginManifest(
            new PluginIdentity("test", "1.0", null),
            null, null, null, null);

        assertThat(manifest.lifecycle().status()).isEqualTo(LifecycleStatus.ACTIVE);
        assertThat(manifest.lifecycle().supersededBy()).isNull();
    }

    @Test
    void nullIdentity_isRejected() {
        assertThatThrownBy(() -> new PluginManifest(null, null, null, null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("identity");
    }

    @Test
    void extensions_defaultsToEmptyMap() {
        var manifest = new PluginManifest(
                new PluginIdentity("test", "1.0", null), null, null, null, null);
        assertThat(manifest.extensions()).isNotNull().isEmpty();
    }

    @Test
    void extensions_preservedWhenProvided() {
        var ext = Map.of("playbook", Map.<String, Object>of("displayName", "Test"));
        var manifest = new PluginManifest(
                new PluginIdentity("test", "1.0", null), null, null, null, null, ext);
        assertThat(manifest.extensions()).containsKey("playbook");
        assertThat(manifest.extensions().get("playbook")).containsEntry("displayName", "Test");
    }

    @Test
    void fiveArgConstructor_producesEmptyExtensions() {
        var manifest = new PluginManifest(
                new PluginIdentity("test", "1.0", null), null, null, null, null);
        assertThat(manifest.extensions()).isEmpty();
    }

}
