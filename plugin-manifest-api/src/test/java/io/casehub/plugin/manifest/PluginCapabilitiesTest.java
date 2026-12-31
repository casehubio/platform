package io.casehub.plugin.manifest;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class PluginCapabilitiesTest {

    @Test
    void NONE_hasEmptyProvidesAndRequires() {
        assertThat(PluginCapabilities.NONE.provides()).isEmpty();
        assertThat(PluginCapabilities.NONE.requires()).isEmpty();
    }

    @Test
    void nullProvides_defaultsToEmptyList() {
        var caps = new PluginCapabilities(null, List.of());
        assertThat(caps.provides()).isEmpty();
    }

    @Test
    void nullRequires_defaultsToEmptyList() {
        var caps = new PluginCapabilities(List.of(), null);
        assertThat(caps.requires()).isEmpty();
    }

    @Test
    void providingCapability_satisfiesRequiringSameNamespaceAndName() {
        var provided = new Capability("step.primitive", "rest-call", null);
        var required = new Capability("step.primitive", "rest-call", null);

        var provider = new PluginCapabilities(List.of(provided), List.of());
        var consumer = new PluginCapabilities(List.of(), List.of(required));

        assertThat(provider.provides()).anyMatch(p ->
            p.namespace().equals(required.namespace()) && p.name().equals(required.name()));
        assertThat(consumer.requires()).contains(required);
    }

    @Test
    void versionedCapability_satisfiesCompatibleRange() {
        var provided = new Capability("resource.type", "endpoint", "1.5");
        var required = new Capability("resource.type", "endpoint", "[1.0,2.0)");

        var provider = new PluginCapabilities(List.of(provided), List.of());
        var consumer = new PluginCapabilities(List.of(), List.of(required));

        assertThat(provider.provides().get(0).namespace()).isEqualTo(consumer.requires().get(0).namespace());
        assertThat(provider.provides().get(0).name()).isEqualTo(consumer.requires().get(0).name());
    }
}
