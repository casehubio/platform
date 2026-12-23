package io.casehub.platform.agent.vendor;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VendorChatModelFactoryTest {

    @Test
    void unknownVendorThrows() {
        assertThatThrownBy(() ->
                VendorChatModelFactory.create("unknown", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown vendor");
    }

    @Test
    void anthropicRequiresCredential() {
        assertThatThrownBy(() ->
                VendorChatModelFactory.create("anthropic", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("credential");
    }

    @Test
    void vertexRequiresProjectAndLocation() {
        assertThatThrownBy(() ->
                VendorChatModelFactory.create("vertex", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("project");
    }

    @Test
    void vertexWithProjectButNoLocationThrows() {
        assertThatThrownBy(() ->
                VendorChatModelFactory.create("vertex", Map.of("project", "my-project")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("location");
    }

    @Test
    void vendorNameIsCaseInsensitive() {
        assertThatThrownBy(() ->
                VendorChatModelFactory.create("ANTHROPIC", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("credential");
    }
}
