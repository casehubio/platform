package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class DependencyResolverTest {

    static PluginManifest plugin(String name, List<Capability> provides, List<Capability> requires) {
        return new PluginManifest(
            new PluginIdentity(name, "0", null),
            new PluginCapabilities(provides, requires),
            new PluginDiscoverability(null, List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "test", null),
            null);
    }

    @Test
    void emptySet_returnsEmptyOrder() {
        assertThat(DependencyResolver.resolve(List.of())).isEmpty();
    }

    @Test
    void singlePlugin_noDeps_returnsSelf() {
        var p = plugin("a", List.of(), List.of());
        assertThat(DependencyResolver.resolve(List.of(p))).containsExactly(p);
    }

    @Test
    void linearChain_producesCorrectOrder() {
        var cap = new Capability("step.primitive", "x", null);
        var provider = plugin("provider", List.of(cap), List.of());
        var consumer = plugin("consumer", List.of(), List.of(cap));

        var order = DependencyResolver.resolve(List.of(consumer, provider));

        assertThat(order).containsExactly(provider, consumer);
    }

    @Test
    void diamondDependency_producesValidOrder() {
        var capA = new Capability("step.primitive", "a", null);
        var capB = new Capability("step.primitive", "b", null);
        var root = plugin("root", List.of(capA, capB), List.of());
        var midA = plugin("midA", List.of(), List.of(capA));
        var midB = plugin("midB", List.of(), List.of(capB));

        var order = DependencyResolver.resolve(List.of(midB, midA, root));

        assertThat(order.indexOf(root)).isLessThan(order.indexOf(midA));
        assertThat(order.indexOf(root)).isLessThan(order.indexOf(midB));
    }

    @Test
    void selfCycle_isIgnored() {
        var cap = new Capability("resource.type", "self", null);
        var p = plugin("self", List.of(cap), List.of(cap));

        var order = DependencyResolver.resolve(List.of(p));

        assertThat(order).containsExactly(p);
    }

    @Test
    void twoNodeCycle_throwsWithPath() {
        var capA = new Capability("step.primitive", "a", null);
        var capB = new Capability("step.primitive", "b", null);
        var pA = plugin("A", List.of(capA), List.of(capB));
        var pB = plugin("B", List.of(capB), List.of(capA));

        assertThatThrownBy(() -> DependencyResolver.resolve(List.of(pA, pB)))
            .isInstanceOf(DependencyResolver.CycleException.class)
            .hasMessageContaining("A")
            .hasMessageContaining("B");
    }

    @Test
    void crossNamespace_dependencyChain_resolvesCorrectly() {
        var stepCap = new Capability("step.primitive", "rest-call", null);
        var resCap = new Capability("resource.type", "endpoint", null);
        var stepPlugin = plugin("rest-call", List.of(stepCap), List.of());
        var resPlugin = plugin("endpoint", List.of(resCap), List.of(stepCap));

        var order = DependencyResolver.resolve(List.of(resPlugin, stepPlugin));

        assertThat(order).containsExactly(stepPlugin, resPlugin);
    }
}
