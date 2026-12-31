package io.casehub.plugin.manifest;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CapabilityTest {

    @Test
    void standardNamespace_andName_constructsCorrectly() {
        var cap = new Capability("step.primitive", "rest-call", null);
        assertThat(cap.namespace()).isEqualTo("step.primitive");
        assertThat(cap.name()).isEqualTo("rest-call");
        assertThat(cap.constraint()).isNull();
    }

    @Test
    void nullConstraint_representsUnversionedCapability() {
        var cap = new Capability("resource.type", "monitoring-endpoint", null);
        assertThat(cap.constraint()).isNull();
    }

    @Test
    void versionConstraint_onProvides_storesExactVersion() {
        var cap = new Capability("resource.type", "monitoring-endpoint", "2.1");
        assertThat(cap.constraint()).isEqualTo("2.1");
    }

    @Test
    void rangeConstraint_onRequires_storesRangeString() {
        var cap = new Capability("runtime", "casehub", "[0.2,1.0)");
        assertThat(cap.constraint()).isEqualTo("[0.2,1.0)");
    }

    @Test
    void sameNamespaceAndName_differentConstraints_areDistinguishable() {
        var v1 = new Capability("resource.type", "endpoint", "1.0");
        var v2 = new Capability("resource.type", "endpoint", "2.0");
        assertThat(v1).isNotEqualTo(v2);
    }

    @Test
    void emptyNamespace_isRejected() {
        assertThatThrownBy(() -> new Capability("", "rest-call", null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void emptyName_isRejected() {
        assertThatThrownBy(() -> new Capability("step.primitive", "", null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullNamespace_isRejected() {
        assertThatThrownBy(() -> new Capability(null, "rest-call", null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullName_isRejected() {
        assertThatThrownBy(() -> new Capability("step.primitive", null, null))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
