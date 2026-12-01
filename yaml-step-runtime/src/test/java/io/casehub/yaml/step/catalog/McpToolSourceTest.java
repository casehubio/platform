package io.casehub.yaml.step.catalog;

import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.core.step.InvokeBinding;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.Parameter;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.Portability;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolSourceTest {

    @Test
    void populatesRegistryFromDeclarations() {
        Declaration decl = new Declaration("acl_canAccess", "Check access",
                Map.of("actorId", new Parameter(ParameterType.STRING, true, null, null, null, "Actor ID"),
                       "resourceId", new Parameter(ParameterType.STRING, true, null, null, null, "Resource ID")),
                Map.of(), new InvokeBinding.Mcp("acl_canAccess"));

        BiFunction<String, Map<String, Object>, Map<String, Object>> invoker =
                (name, params) -> Map.of("allowed", true);

        McpToolSource source = new McpToolSource(Map.of("acl_canAccess", decl), invoker);

        var registry = new CompositePluginRegistry();
        source.populate(registry);

        assertThat(registry.resolve("acl_canAccess")).isPresent();
        Definition def = registry.resolve("acl_canAccess").get();
        assertThat(def.inputs()).containsKey("actorId");
        assertThat(def.inputs()).containsKey("resourceId");
    }

    @Test
    void actionPassesParamsToInvoker() {
        Declaration decl = new Declaration("acl_canAccess", null,
                Map.of("actorId", new Parameter(ParameterType.STRING, true, null, null, null, null)),
                Map.of(), new InvokeBinding.Mcp("acl_canAccess"));

        AtomicReference<Map<String, Object>> captured = new AtomicReference<>();
        BiFunction<String, Map<String, Object>, Map<String, Object>> invoker =
                (name, params) -> { captured.set(params); return Map.of("ok", true); };

        McpToolSource source = new McpToolSource(Map.of("acl_canAccess", decl), invoker);

        var registry = new CompositePluginRegistry();
        source.populate(registry);

        Map<String, Object> params = Map.of("actorId", "user-1", "resourceId", "case:42");
        Result              result = registry.resolve("acl_canAccess").get().action().execute(params, null);

        assertThat(result.isSuccess()).isTrue();
        assertThat(captured.get()).containsEntry("actorId", "user-1");
    }

    @Test
    void actionHandlesInvokerException() {
        Declaration decl = new Declaration("bad_tool", null,
                Map.of(), Map.of(), new InvokeBinding.Mcp("bad_tool"));

        McpToolSource source = new McpToolSource(Map.of("bad_tool", decl),
                (name, params) -> { throw new RuntimeException("connection refused"); });

        var registry = new CompositePluginRegistry();
        source.populate(registry);

        Result result = registry.resolve("bad_tool").get().action().execute(Map.of(), null);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result).isInstanceOf(Result.Failure.class);
    }

    @Test
    void lastRegistrationWins() {
        Declaration decl = new Declaration("tool", null, Map.of(), Map.of(),
                                           new InvokeBinding.Mcp("tool"));

        McpToolSource source = new McpToolSource(Map.of("tool", decl),
                                                 (name, params) -> Map.of());

        var registry = new CompositePluginRegistry();
        registry.register(new Definition("tool", "existing", Map.of(), Map.of(),
                                         Portability.JAVA, (params, services) -> Result.of(Map.of()), null));

        source.populate(registry);

        assertThat(registry.resolve("tool").get().description()).isNull();
    }

    @Test
    void populateWithPluginMeta_usesOverriddenName() {
        Map<String, Parameter> inputs = Map.of(
                "actorId", new Parameter(ParameterType.STRING, true, null, null, null, "Actor ID"));
        Declaration decl = new Declaration("acl_canAccess", "Check access",
                                           inputs, Map.of(), new InvokeBinding.Mcp("acl_canAccess"));

        Map<String, Parameter> outputs = Map.of(
                "result", new Parameter(ParameterType.BOOLEAN, false, null, null, null, null));
        PluginMeta meta = new PluginMeta("acl-can-access", "", false, "",
                                         "", false, new String[0], outputs);

        Map<String, Declaration> declarations  = Map.of("acl_canAccess", decl);
        Map<String, String>      actionDomains = Map.of("acl_canAccess", "acl");
        Map<String, PluginMeta>  pluginMetas   = Map.of("acl_canAccess", meta);

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(declarations, actionDomains,
                                                 pluginMetas, (tool, params) -> Map.of());
        source.populate(registry);

        assertThat(registry.resolve("acl-can-access")).isPresent();
        assertThat(registry.resolve("acl_canAccess")).isEmpty();

        Definition def = registry.resolve("acl-can-access").get();
        assertThat(def.outputs()).containsKey("result");
        assertThat(def.outputs().get("result").type()).isEqualTo(ParameterType.BOOLEAN);
    }

    @Test
    void populateWithPluginMeta_setsCapabilityAndAbsorb() {
        Declaration decl = new Declaration("test_op", "Test op",
                                           Map.of(), Map.of(), new InvokeBinding.Mcp("test_op"));

        PluginMeta meta = new PluginMeta("test-op", "", true, "",
                                         "my-capability", false, new String[0], Map.of());

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(
                Map.of("test_op", decl), Map.of("test_op", "test"),
                Map.of("test_op", meta), (tool, params) -> Map.of());
        source.populate(registry);

        Definition def = registry.resolve("test-op").get();
        assertThat(def.capability()).isEqualTo("my-capability");
        assertThat(def.absorbSiblings()).isTrue();
    }

    @Test
    void populateWithoutPluginMeta_usesExistingBehavior() {
        Declaration decl = new Declaration("acl_canAccess", "Check access",
                                           Map.of(), Map.of(), new InvokeBinding.Mcp("acl_canAccess"));

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(
                Map.of("acl_canAccess", decl), Map.of("acl_canAccess", "acl"),
                Map.of(), (tool, params) -> Map.of());
        source.populate(registry);

        assertThat(registry.resolve("acl_canAccess")).isPresent();
        Definition def = registry.resolve("acl_canAccess").get();
        assertThat(def.capability()).isEqualTo("mcp-invoke");
        assertThat(def.absorbSiblings()).isFalse();
    }

    @Test
    void populateWithPluginMeta_appliesSubjectReordering() {
        Map<String, Parameter> inputs = new LinkedHashMap<>();
        inputs.put("actorId", new Parameter(ParameterType.STRING, true, null, null, null, null));
        inputs.put("channelId", new Parameter(ParameterType.STRING, false, null, null, null, null));
        inputs.put("message", new Parameter(ParameterType.STRING, true, null, null, null, null));

        Declaration decl = new Declaration("test_send", "Send",
                                           inputs, Map.of(), new InvokeBinding.Mcp("test_send"));

        PluginMeta meta = new PluginMeta("test-send", "", false, "channelId",
                                         "", false, new String[0], Map.of());

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(
                Map.of("test_send", decl), Map.of("test_send", "test"),
                Map.of("test_send", meta), (tool, params) -> Map.of());
        source.populate(registry);

        Definition def  = registry.resolve("test-send").get();
        var        keys = def.inputs().keySet().stream().toList();
        assertThat(keys.get(0)).isEqualTo("channelId");
        assertThat(def.inputs().get("channelId").required()).isTrue();
    }

    @Test
    void populateWithPluginMeta_appliesOptionalParams() {
        Map<String, Parameter> inputs = new LinkedHashMap<>();
        inputs.put("actorId", new Parameter(ParameterType.STRING, true, null, null, null, null));
        inputs.put("limit", new Parameter(ParameterType.INTEGER, true, null, null, null, null));

        Declaration decl = new Declaration("test_list", "List",
                                           inputs, Map.of(), new InvokeBinding.Mcp("test_list"));

        PluginMeta meta = new PluginMeta("test-list", "", false, "",
                                         "", false, new String[]{"limit"}, Map.of());

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(
                Map.of("test_list", decl), Map.of("test_list", "test"),
                Map.of("test_list", meta), (tool, params) -> Map.of());
        source.populate(registry);

        Definition def = registry.resolve("test-list").get();
        assertThat(def.inputs().get("actorId").required()).isTrue();
        assertThat(def.inputs().get("limit").required()).isFalse();
    }

    @Test
    void populateWithPluginMeta_usesDescriptionOverride() {
        Declaration decl = new Declaration("test_op", "Original description",
                                           Map.of(), Map.of(), new InvokeBinding.Mcp("test_op"));

        PluginMeta meta = new PluginMeta("test-op", "Better description", false, "",
                                         "", false, new String[0], Map.of());

        CompositePluginRegistry registry = new CompositePluginRegistry();
        McpToolSource source = new McpToolSource(
                Map.of("test_op", decl), Map.of("test_op", "test"),
                Map.of("test_op", meta), (tool, params) -> Map.of());
        source.populate(registry);

        Definition def = registry.resolve("test-op").get();
        assertThat(def.description()).isEqualTo("Better description");
    }
}
