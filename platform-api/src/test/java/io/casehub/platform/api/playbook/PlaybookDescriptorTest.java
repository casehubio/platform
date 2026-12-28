package io.casehub.platform.api.playbook;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlaybookDescriptorTest {

    @Test
    void constructionWithAllFields() {
        var param = new PlaybookParameter("instrument", "string", "AAPL", true);
        var descriptor = new PlaybookDescriptor(
            "flash-crash-response",
            "fsitrading",
            "Flash Crash Response",
            "Automated response to flash crash events",
            TriggerType.VOICE,
            List.of(param),
            List.of("handle the flash crash", "execute flash crash protocol"),
            "playbooks/flash-crash-response.yaml"
        );

        assertEquals("flash-crash-response", descriptor.name());
        assertEquals("fsitrading", descriptor.namespace());
        assertEquals("Flash Crash Response", descriptor.displayName());
        assertEquals(TriggerType.VOICE, descriptor.triggerType());
        assertEquals(1, descriptor.parameters().size());
        assertEquals("instrument", descriptor.parameters().get(0).name());
        assertEquals(2, descriptor.voiceCommands().size());
        assertEquals("playbooks/flash-crash-response.yaml", descriptor.playbookPath());
    }

    @Test
    void parameterWithDefaultValue() {
        var param = new PlaybookParameter("threshold", "double", "0.07", false);
        assertEquals("0.07", param.defaultValue());
        assertFalse(param.required());
    }

    @Test
    void parameterWithoutDefaultValue() {
        var param = new PlaybookParameter("instrument", "string", null, true);
        assertNull(param.defaultValue());
        assertTrue(param.required());
    }

    @Test
    void activeInstanceWithStateAndTimestamp() {
        var now = Instant.now();
        var instance = new ActiveInstance(
            "flash-crash-response",
            "running",
            now,
            Map.of("instrument", "AAPL", "step", "3")
        );

        assertEquals("flash-crash-response", instance.playbookName());
        assertEquals("running", instance.state());
        assertEquals(now, instance.startedAt());
        assertEquals("AAPL", instance.context().get("instrument"));
    }

    @Test
    void triggerTypeValues() {
        assertEquals(4, TriggerType.values().length);
        assertNotNull(TriggerType.VOICE);
        assertNotNull(TriggerType.EVENT);
        assertNotNull(TriggerType.SCHEDULE);
        assertNotNull(TriggerType.MANUAL);
    }
}
