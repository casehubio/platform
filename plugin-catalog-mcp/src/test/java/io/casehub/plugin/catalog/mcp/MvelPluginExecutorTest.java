package io.casehub.plugin.catalog.mcp;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

class MvelPluginExecutorTest {

    private InlinePlaybookStore store;
    private MvelPluginExecutor executor;

    @BeforeEach
    void setUp() {
        store = new InlinePlaybookStore();
        executor = new MvelPluginExecutor(store);
    }

    @Test
    void supportsStoredMvelManifests() {
        var manifest = manifest("my-playbook", ContentMode.STORED, "mvel");
        assertThat(executor.supports(manifest)).isTrue();
    }

    @Test
    void doesNotSupportReferencedManifests() {
        var manifest = manifest("my-playbook", ContentMode.REFERENCED, "mvel");
        assertThat(executor.supports(manifest)).isFalse();
    }

    @Test
    void doesNotSupportNonMvelFormat() {
        var manifest = manifest("my-playbook", ContentMode.STORED, "java");
        assertThat(executor.supports(manifest)).isFalse();
    }

    @Test
    void executesScriptAndReturnsResult() {
        store.put("greet", "1", "String greeting = \"Hello \" + name; return greeting;");
        var manifest = manifest("greet", ContentMode.STORED, "mvel");
        var result = executor.execute(manifest, Map.of("name", "World"));
        assertThat(result).isEqualTo("Hello World");
    }

    @Test
    void executesScriptWithMapResult() {
        store.put("compute", "1",
            "java.util.Map result = new java.util.HashMap(); result.put(\"sum\", a + b); return result;");
        var manifest = manifest("compute", ContentMode.STORED, "mvel");
        @SuppressWarnings("unchecked")
        var result = (Map<String, Object>) executor.execute(manifest, Map.of("a", 2, "b", 3));
        assertThat(result).containsEntry("sum", 5);
    }

    @Test
    void throwsWhenScriptNotInStore() {
        var manifest = manifest("missing", ContentMode.STORED, "mvel");
        assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("missing:1");
    }

    @Test
    void throwsOnCompilationError() {
        store.put("bad-syntax", "1", "this is not valid mvel {{{");
        var manifest = manifest("bad-syntax", ContentMode.STORED, "mvel");
        assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Failed to compile");
    }

    @Test
    void throwsOnRuntimeError() {
        store.put("null-deref", "1", "Object x = null; return x.toString();");
        var manifest = manifest("null-deref", ContentMode.STORED, "mvel");
        assertThatThrownBy(() -> executor.execute(manifest, Map.of()))
            .isInstanceOf(RuntimeException.class);
    }

    @Test
    void cachesCompiledEvaluator() {
        store.put("cached", "1", "return \"result\";");
        var manifest = manifest("cached", ContentMode.STORED, "mvel");
        executor.execute(manifest, Map.of());
        store.put("cached", "1", "return \"different\";");
        var result = executor.execute(manifest, Map.of());
        assertThat(result).isEqualTo("result");
    }

    private static PluginManifest manifest(String name, ContentMode mode, String format) {
        var cap = new Capability("playbook", name, "1");
        return new PluginManifest(
            new PluginIdentity(name, "1", null),
            new PluginCapabilities(List.of(cap), List.of()),
            new PluginDiscoverability("desc", List.of(), List.of(), null, null),
            new PluginContent(mode, format, null),
            new PluginLifecycle(LifecycleStatus.ACTIVE, null));
    }

    private static class InlinePlaybookStore implements PlaybookStore {
        private final Map<String, String> scripts = new java.util.concurrent.ConcurrentHashMap<>();

        void put(String name, String version, String script) {
            scripts.put(name + ":" + version, script);
        }

        @Override
        public void store(PluginIdentity identity, String content) {
            scripts.put(identity.name() + ":" + identity.version(), content);
        }

        @Override
        public Optional<String> load(PluginIdentity identity) {
            return Optional.ofNullable(scripts.get(identity.name() + ":" + identity.version()));
        }

        @Override
        public void remove(PluginIdentity identity) {
            scripts.remove(identity.name() + ":" + identity.version());
        }

        @Override
        public List<PluginIdentity> list() {
            return List.of();
        }
    }
}
