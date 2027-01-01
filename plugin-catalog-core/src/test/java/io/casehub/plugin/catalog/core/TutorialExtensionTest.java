package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class TutorialExtensionTest {

    @Test
    void from_returnsRecordForValidExtension() {
        var ext = Map.<String, Object>of("area", "architecture", "contentType", "hands-on", "difficulty", "beginner");
        var m = new PluginManifest(
            new PluginIdentity("arch-tutorial", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml-playbook", null), null,
            Map.of("tutorial", ext));
        var result = TutorialExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().area()).isEqualTo("architecture");
        assertThat(result.get().contentType()).isEqualTo("hands-on");
        assertThat(result.get().difficulty()).isEqualTo("beginner");
    }

    @Test
    void from_returnsRecordWithoutOptionalFields() {
        var ext = Map.<String, Object>of("area", "architecture", "contentType", "slides-only");
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null, null, null,
            Map.of("tutorial", ext));
        var result = TutorialExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().difficulty()).isNull();
        assertThat(result.get().estimated()).isNull();
    }

    @Test
    void from_returnsEmptyForMissingExtension() {
        var m = new PluginManifest(new PluginIdentity("test", "1", null), null, null, null, null);
        assertThat(TutorialExtension.from(m)).isEmpty();
    }

    @Test
    void from_returnsEmptyForInvalidData() {
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null, null, null,
            Map.of("tutorial", Map.<String, Object>of("wrong", true)));
        assertThat(TutorialExtension.from(m)).isEmpty();
    }
}
