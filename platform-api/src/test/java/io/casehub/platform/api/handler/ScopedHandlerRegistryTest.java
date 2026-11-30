package io.casehub.platform.api.handler;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScopedHandlerRegistryTest {

    @Test
    void dispatch_resolvesScopedHandler() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.register("tenant-a", "length", String::length);
        assertThat(registry.dispatch("tenant-a", "length", "hello")).isEqualTo(5);
    }

    @Test
    void dispatch_fallsBackToGlobal() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.registerGlobal("length", String::length);
        assertThat(registry.dispatch("any-scope", "length", "hello")).isEqualTo(5);
    }

    @Test
    void dispatch_scopedTakesPrecedenceOverGlobal() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.registerGlobal("length", s -> -1);
        registry.register("tenant-a", "length", String::length);
        assertThat(registry.dispatch("tenant-a", "length", "hello")).isEqualTo(5);
        assertThat(registry.dispatch("tenant-b", "length", "hello")).isEqualTo(-1);
    }

    @Test
    void dispatch_throwsWhenNeitherScopedNorGlobal() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        assertThatThrownBy(() -> registry.dispatch("scope", "missing", "x"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void contains_checksScopedThenGlobal() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.registerGlobal("global-only", String::length);
        registry.register("s1", "scoped-only", String::length);
        assertThat(registry.contains("s1", "global-only")).isTrue();
        assertThat(registry.contains("s1", "scoped-only")).isTrue();
        assertThat(registry.contains("s2", "scoped-only")).isFalse();
    }

    @Test
    void names_returnsScopedUnionGlobal() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.registerGlobal("g1", s -> 1);
        registry.register("s1", "s1only", s -> 2);
        Set<String> names = registry.names("s1");
        assertThat(names).containsExactlyInAnyOrder("g1", "s1only");
    }

    @Test
    void names_returnsGlobalOnlyForUnknownScope() {
        ScopedHandlerRegistry<String, Integer, String> registry = new ScopedHandlerRegistry<>();
        registry.registerGlobal("g1", s -> 1);
        assertThat(registry.names("unknown")).containsExactly("g1");
    }
}
