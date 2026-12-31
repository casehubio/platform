package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class ConflictDetectorTest {

    static PluginManifest manifest(String name, List<Capability> provides) {
        return new PluginManifest(
            new PluginIdentity(name, "0", null),
            new PluginCapabilities(provides, List.of()),
            new PluginDiscoverability(null, List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "test", null),
            null
        );
    }

    @Test
    void noConflicts_returnsEmpty() {
        var cap1 = new Capability("step.primitive", "rest-call", null);
        var cap2 = new Capability("step.primitive", "log", null);
        var m1 = manifest("rest-call", List.of(cap1));
        var m2 = manifest("log", List.of(cap2));

        assertThat(ConflictDetector.detect(List.of(m1, m2))).isEmpty();
    }

    @Test
    void duplicateProvider_detected() {
        var cap = new Capability("step.primitive", "rest-call", null);
        var m1 = manifest("plugin-a", List.of(cap));
        var m2 = manifest("plugin-b", List.of(cap));

        var conflicts = ConflictDetector.detect(List.of(m1, m2));
        assertThat(conflicts).hasSize(1);
        assertThat(conflicts.get(0).kind()).isEqualTo(ConflictKind.DUPLICATE_PROVIDER);
        assertThat(conflicts.get(0).contested()).isEqualTo(cap);
    }

    @Test
    void sameIdentity_noConflict() {
        var cap = new Capability("step.primitive", "rest-call", null);
        var m1 = manifest("same-plugin", List.of(cap));
        var m2 = manifest("same-plugin", List.of(cap));

        assertThat(ConflictDetector.detect(List.of(m1, m2))).isEmpty();
    }

    @Test
    void emptyManifests_returnsEmpty() {
        assertThat(ConflictDetector.detect(List.of())).isEmpty();
    }
}
