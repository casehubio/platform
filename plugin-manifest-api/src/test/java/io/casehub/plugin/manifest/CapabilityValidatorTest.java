package io.casehub.plugin.manifest;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;

class CapabilityValidatorTest {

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
    void allRequiredCapabilities_satisfied_passesValidation() {
        var provider = manifest("provider", "1.0",
            List.of(new Capability("step.primitive", "rest-call", null)), List.of());
        var consumer = manifest("consumer", "1.0",
            List.of(), List.of(new Capability("step.primitive", "rest-call", null)));

        var violations = CapabilityValidator.validate(
            List.of(provider, consumer), "1.0",
            Set.of("step.primitive:rest-call"));

        assertThat(violations).isEmpty();
    }

    @Test
    void missingRequiredCapability_producesDescriptiveError() {
        var consumer = manifest("consumer", "1.0",
            List.of(), List.of(new Capability("step.primitive", "rest-call", null)));

        var violations = CapabilityValidator.validate(
            List.of(consumer), "1.0", Set.of());

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).message()).contains("rest-call");
    }

    @Test
    void versionRangeNotSatisfied_producesError() {
        var consumer = manifest("consumer", "1.0",
            List.of(), List.of(new Capability("runtime", "casehub", "[2.0,3.0)")));

        var violations = CapabilityValidator.validate(
            List.of(consumer), "1.0", Set.of());

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).message()).contains("1.0").contains("[2.0,3.0)");
    }

    @Test
    void nullVersionRange_onRequires_matchesAnyProvider() {
        var consumer = manifest("consumer", "1.0",
            List.of(), List.of(new Capability("step.primitive", "rest-call", null)));

        var violations = CapabilityValidator.validate(
            List.of(consumer), "1.0",
            Set.of("step.primitive:rest-call"));

        assertThat(violations).isEmpty();
    }

    @Test
    void runtimeVersionUnknown_bypassesVersionRangeCheck() {
        var consumer = manifest("consumer", "1.0",
            List.of(), List.of(new Capability("runtime", "casehub", "[2.0,3.0)")));

        var violations = CapabilityValidator.validate(
            List.of(consumer), "unknown", Set.of());

        assertThat(violations).isEmpty();
    }

    @Test
    void pluginWithNONE_capabilities_passesValidation() {
        var plugin = new PluginManifest(
            new PluginIdentity("empty", "1.0", null),
            PluginCapabilities.NONE,
            new PluginDiscoverability(null, List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "test", null),
            null
        );

        var violations = CapabilityValidator.validate(
            List.of(plugin), "1.0", Set.of());

        assertThat(violations).isEmpty();
    }

    @Test
    void multipleViolations_allReported() {
        var consumer = manifest("consumer", "1.0", List.of(),
            List.of(
                new Capability("step.primitive", "rest-call", null),
                new Capability("step.primitive", "log", null)));

        var violations = CapabilityValidator.validate(
            List.of(consumer), "1.0", Set.of());

        assertThat(violations).hasSize(2);
    }

    @Test
    void formatViolations_groupsByPlugin() {
        var violations = List.of(
            new CapabilityValidator.Violation("consumer", "1.0", "Missing rest-call"),
            new CapabilityValidator.Violation("consumer", "1.0", "Missing log"));

        var formatted = CapabilityValidator.formatViolations(violations);

        assertThat(formatted).contains("consumer v1.0");
        assertThat(formatted).contains("Missing rest-call");
        assertThat(formatted).contains("Missing log");
    }
}
