package io.casehub.platform.api.handler;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatchingHandlerRegistryTest {

    @Test
    void dispatch_invokesFirstMatchingHandler() {
        MatchingHandlerRegistry<String, Integer> registry = new MatchingHandlerRegistry<>();
        registry.register(String::length, s -> s.startsWith("h"));
        assertThat(registry.dispatch("hello")).isEqualTo(5);
    }

    @Test
    void dispatch_throwsWhenNoMatch() {
        MatchingHandlerRegistry<String, Integer> registry = new MatchingHandlerRegistry<>();
        registry.register(String::length, s -> s.startsWith("x"));
        assertThatThrownBy(() -> registry.dispatch("hello"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dispatch_respectsPriorityOrder() {
        MatchingHandlerRegistry<String, String> registry = new MatchingHandlerRegistry<>();
        registry.register(s -> "low", s -> true, 10);
        registry.register(s -> "high", s -> true, 1);
        assertThat(registry.dispatch("x")).isEqualTo("high");
    }

    @Test
    void dispatch_defaultPriorityIsZero() {
        MatchingHandlerRegistry<String, String> registry = new MatchingHandlerRegistry<>();
        registry.register(s -> "default-prio", s -> true);
        registry.register(s -> "prio-1", s -> true, 1);
        assertThat(registry.dispatch("x")).isEqualTo("default-prio");
    }

    @Test
    void dispatchAll_returnsAllMatchesInPriorityOrder() {
        MatchingHandlerRegistry<Integer, String> registry = new MatchingHandlerRegistry<>();
        registry.register(n -> "even", n -> n % 2 == 0, 1);
        registry.register(n -> "positive", n -> n > 0, 2);
        registry.register(n -> "small", n -> n < 100, 3);
        List<String> results = registry.dispatchAll(4);
        assertThat(results).containsExactly("even", "positive", "small");
    }

    @Test
    void dispatchAll_returnsEmptyWhenNoMatch() {
        MatchingHandlerRegistry<String, Integer> registry = new MatchingHandlerRegistry<>();
        registry.register(String::length, s -> s.startsWith("x"));
        assertThat(registry.dispatchAll("hello")).isEmpty();
    }

    @Test
    void dispatchAll_skipsNonMatching() {
        MatchingHandlerRegistry<Integer, String> registry = new MatchingHandlerRegistry<>();
        registry.register(n -> "even", n -> n % 2 == 0, 1);
        registry.register(n -> "odd", n -> n % 2 != 0, 2);
        assertThat(registry.dispatchAll(3)).containsExactly("odd");
    }

    @Test
    void sizeAndIsEmpty_reflectState() {
        MatchingHandlerRegistry<String, Integer> registry = new MatchingHandlerRegistry<>();
        assertThat(registry.isEmpty()).isTrue();
        assertThat(registry.size()).isEqualTo(0);
        registry.register(String::length, s -> true);
        assertThat(registry.isEmpty()).isFalse();
        assertThat(registry.size()).isEqualTo(1);
    }

    @Test
    void equalPriority_preservesRegistrationOrder() {
        MatchingHandlerRegistry<String, String> registry = new MatchingHandlerRegistry<>();
        registry.register(s -> "first", s -> true, 5);
        registry.register(s -> "second", s -> true, 5);
        assertThat(registry.dispatch("x")).isEqualTo("first");
    }
}
