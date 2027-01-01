package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class PlaybookExtensionTest {

    @Test
    void from_returnsRecordForValidExtension() {
        var ext = Map.<String, Object>of("displayName", "Flash Crash Response", "category", "operational", "triggerType", "VOICE");
        var m = new PluginManifest(
            new PluginIdentity("flash-crash", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml-playbook", null), null,
            Map.of("playbook", ext));
        var result = PlaybookExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().displayName()).isEqualTo("Flash Crash Response");
        assertThat(result.get().category()).isEqualTo("operational");
        assertThat(result.get().triggerType()).isEqualTo("VOICE");
    }

    @Test
    void from_returnsRecordWithHero() {
        var hero = Map.<String, Object>of("title", "Flash Crash", "subtitle", "Emergency", "icon", "⚡");
        var ext = Map.<String, Object>of("displayName", "Test", "category", "ops", "hero", hero);
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null, null, null,
            Map.of("playbook", ext));
        var result = PlaybookExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().hero()).containsEntry("title", "Flash Crash");
        assertThat(result.get().hero()).containsEntry("icon", "⚡");
    }

    @Test
    void from_returnsRecordWithEstimated() {
        var ext = Map.<String, Object>of("displayName", "Test", "category", "ops", "estimated", "5 min");
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null, null, null,
            Map.of("playbook", ext));
        var result = PlaybookExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().estimated()).isEqualTo("5 min");
    }

    @Test
    void from_returnsEmptyForMissingExtension() {
        var m = new PluginManifest(new PluginIdentity("test", "1", null), null, null, null, null);
        assertThat(PlaybookExtension.from(m)).isEmpty();
    }

    @Test
    void from_returnsEmptyForInvalidData() {
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null, null, null,
            Map.of("playbook", Map.<String, Object>of("wrong", true)));
        assertThat(PlaybookExtension.from(m)).isEmpty();
    }
}
