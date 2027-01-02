package io.casehub.yaml.step;

import io.casehub.plugin.manifest.*;
import io.casehub.yaml.plugin.api.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class StepPluginExecutorTest {

    private MapServiceRegistry serviceRegistry;
    private StepPluginExecutor executor;

    @BeforeEach
    void setUp() {
        serviceRegistry = new MapServiceRegistry();
    }

    @Test
    void supportsJavaReferencedManifests() {
        executor = new StepPluginExecutor(null, null);
        var manifest = manifest("rest-call", ContentMode.REFERENCED, "java");
        assertThat(executor.supports(manifest)).isTrue();
    }

    @Test
    void doesNotSupportStoredManifests() {
        executor = new StepPluginExecutor(null, null);
        var manifest = manifest("rest-call", ContentMode.STORED, "java");
        assertThat(executor.supports(manifest)).isFalse();
    }

    @Test
    void doesNotSupportNonJavaFormat() {
        executor = new StepPluginExecutor(null, null);
        var manifest = manifest("some-step", ContentMode.REFERENCED, "mvel");
        assertThat(executor.supports(manifest)).isFalse();
    }

    @Test
    void executesStepAndReturnsOutput() {
        var registry = new InMemoryPluginRegistry();
        registry.register(Definition.of("rest-call")
            .description("test step")
            .execute((params, svc) -> Result.of(Map.of("result", "ok", "input", params.get("url"))))
            .build());
        executor = new StepPluginExecutor(registry, serviceRegistry);

        var manifest = manifest("rest-call", ContentMode.REFERENCED, "java");
        @SuppressWarnings("unchecked")
        var result = (Map<String, Object>) executor.execute(manifest, Map.of("url", "http://example.com"));
        assertThat(result).containsEntry("result", "ok");
        assertThat(result).containsEntry("input", "http://example.com");
    }

    @Test
    void throwsWhenDefinitionNotFound() {
        var registry = new InMemoryPluginRegistry();
        executor = new StepPluginExecutor(registry, serviceRegistry);

        var manifest = manifest("missing-step", ContentMode.REFERENCED, "java");
        assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("missing-step");
    }

    @Test
    void throwsOnStepFailure() {
        var registry = new InMemoryPluginRegistry();
        registry.register(Definition.of("failing-step")
            .description("fails")
            .execute((params, svc) -> Result.failed("something broke"))
            .build());
        executor = new StepPluginExecutor(registry, serviceRegistry);

        var manifest = manifest("failing-step", ContentMode.REFERENCED, "java");
        assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("something broke");
    }

    @Test
    void returnsEmptyMapOnSkippedResult() {
        var registry = new InMemoryPluginRegistry();
        registry.register(Definition.of("skippable-step")
            .description("skips")
            .execute((params, svc) -> Result.skipped())
            .build());
        executor = new StepPluginExecutor(registry, serviceRegistry);

        var manifest = manifest("skippable-step", ContentMode.REFERENCED, "java");
        @SuppressWarnings("unchecked")
        var result = (Map<String, Object>) executor.execute(manifest, Map.of());
        assertThat(result).isEmpty();
    }

    private static PluginManifest manifest(String name, ContentMode mode, String format) {
        var cap = new Capability("step.primitive", name, "1");
        return new PluginManifest(
            new PluginIdentity(name, "1", null),
            new PluginCapabilities(List.of(cap), List.of()),
            new PluginDiscoverability("desc", List.of(), List.of(), null, null),
            new PluginContent(mode, format, null),
            new PluginLifecycle(LifecycleStatus.ACTIVE, null));
    }

    private static class InMemoryPluginRegistry implements PluginRegistry {
        private final Map<String, Definition> definitions = new java.util.concurrent.ConcurrentHashMap<>();

        @Override
        public void register(Definition definition) {
            definitions.put(definition.name(), definition);
        }

        @Override
        public java.util.Optional<Definition> unregister(String actionName) {
            return java.util.Optional.ofNullable(definitions.remove(actionName));
        }

        @Override
        public java.util.Optional<Definition> resolve(String actionName) {
            return java.util.Optional.ofNullable(definitions.get(actionName));
        }

        @Override
        public java.util.Set<String> availableActions() {
            return java.util.Set.copyOf(definitions.keySet());
        }
    }
}
