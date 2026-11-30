package io.casehub.platform.api.handler;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NamedHandlerRegistryTest {

    @Test
    void dispatch_invokesRegisteredHandler() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        registry.register("length", String::length);
        assertThat(registry.dispatch("length", "hello")).isEqualTo(5);
    }

    @Test
    void dispatch_throwsOnMissingHandler() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        assertThatThrownBy(() -> registry.dispatch("missing", "hello"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void register_overwritesExistingHandler() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        registry.register("len", s -> 0);
        registry.register("len", String::length);
        assertThat(registry.dispatch("len", "hello")).isEqualTo(5);
    }

    @Test
    void contains_returnsTrueForRegistered() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        registry.register("len", String::length);
        assertThat(registry.contains("len")).isTrue();
        assertThat(registry.contains("missing")).isFalse();
    }

    @Test
    void names_returnsUnmodifiableSnapshot() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        registry.register("a", s -> 1);
        registry.register("b", s -> 2);
        assertThat(registry.names()).containsExactlyInAnyOrder("a", "b");
        assertThatThrownBy(() -> registry.names().add("c"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void sizeAndIsEmpty_reflectState() {
        NamedHandlerRegistry<String, Integer> registry = new NamedHandlerRegistry<>();
        assertThat(registry.isEmpty()).isTrue();
        assertThat(registry.size()).isEqualTo(0);
        registry.register("a", s -> 1);
        assertThat(registry.isEmpty()).isFalse();
        assertThat(registry.size()).isEqualTo(1);
    }

    @Test
    void dispatch_worksWithVoidHandler() {
        NamedHandlerRegistry<String, Void> registry = new NamedHandlerRegistry<>();
        AtomicReference<String> captured = new AtomicReference<>();
        registry.register("log", (VoidHandler<String>) captured::set);
        registry.dispatch("log", "hello");
        assertThat(captured.get()).isEqualTo("hello");
    }
}
