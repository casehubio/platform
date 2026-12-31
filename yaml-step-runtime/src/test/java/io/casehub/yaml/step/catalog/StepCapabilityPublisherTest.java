package io.casehub.yaml.step.catalog;

import io.casehub.plugin.manifest.*;
import io.casehub.yaml.plugin.api.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class StepCapabilityPublisherTest {

    @Test
    void definition_withDefaultCapability_mapsToStepPrimitive() {
        var reg = new CompositePluginRegistry();
        reg.register(Definition.of("rest-call")
            .description("Make a REST call")
            .input("url", ParameterType.STRING, true)
            .output("response", ParameterType.STRING)
            .execute((params, services) -> Result.of(Map.of()))
            .build());

        var publisher = new StepCapabilityPublisher(reg);
        var manifests = publisher.discover();

        assertThat(manifests).hasSize(1);
        var m = manifests.get(0);
        assertThat(m.identity().name()).isEqualTo("rest-call");
        assertThat(m.identity().version()).isEqualTo("0");
        assertThat(m.capabilities().provides())
            .containsExactly(new Capability("step.primitive", "rest-call", null));
        assertThat(m.discoverability().description()).isEqualTo("Make a REST call");
        assertThat(m.content().mode()).isEqualTo(ContentMode.REFERENCED);
        assertThat(m.content().format()).isEqualTo("java-plugin");
    }

    @Test
    void definition_withCustomCapability_preservedAsTag() {
        var reg = new CompositePluginRegistry();
        reg.register(Definition.of("health-check")
            .description("Check health")
            .capability("condition-probes")
            .execute((params, services) -> Result.of(Map.of()))
            .build());

        var publisher = new StepCapabilityPublisher(reg);
        var m = publisher.discover().get(0);

        assertThat(m.capabilities().provides())
            .containsExactly(new Capability("step.primitive", "health-check", null));
        assertThat(m.discoverability().tags()).contains("capability:condition-probes");
    }

    @Test
    void definition_withDomain_preservedAsTag() {
        var reg = new CompositePluginRegistry();
        reg.register(Definition.of("observe")
            .description("Observe")
            .domain("observability")
            .execute((params, services) -> Result.of(Map.of()))
            .build());

        var publisher = new StepCapabilityPublisher(reg);
        var m = publisher.discover().get(0);

        assertThat(m.discoverability().tags()).contains("domain:observability");
    }

    @Test
    void emptyRegistry_returnsEmptyList() {
        var publisher = new StepCapabilityPublisher(new CompositePluginRegistry());
        assertThat(publisher.discover()).isEmpty();
    }

    @Test
    void definition_withNullDescription_producesManifestWithNullDescription() {
        var reg = new CompositePluginRegistry();
        reg.register(Definition.of("x")
            .execute((params, services) -> Result.of(Map.of()))
            .build());

        var publisher = new StepCapabilityPublisher(reg);
        var m = publisher.discover().get(0);

        assertThat(m.discoverability().description()).isNull();
    }
}
