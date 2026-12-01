package io.casehub.yaml.step.catalog;

import io.casehub.platform.api.mcp.GeneratePlugin;
import io.casehub.platform.mcp.DomainModel;
import io.casehub.platform.mcp.DomainModelRegistry;
import io.casehub.platform.mcp.ModelScanComplete;
import io.casehub.platform.mcp.OperationDescriptor;
import io.casehub.platform.mcp.ParameterDescriptor;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.PluginRegistry;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class McpStepCatalogWiringTest {

    private DomainModelRegistry domainRegistry;
    private McpStepCatalogWiring wiring;
    private CompositePluginRegistry pluginRegistry;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        domainRegistry = new DomainModelRegistry();
        pluginRegistry = new CompositePluginRegistry();

        Instance<DomainModelRegistry> registryInstance = mock(Instance.class);
        when(registryInstance.isResolvable()).thenReturn(true);
        when(registryInstance.get()).thenReturn(domainRegistry);

        Instance<io.casehub.platform.api.mcp.ToolDispatcher> dispatcherInstance = mock(Instance.class);
        when(dispatcherInstance.isResolvable()).thenReturn(false);

        Instance<PluginRegistry> pluginRegistryInst = mock(Instance.class);
        when(pluginRegistryInst.isResolvable()).thenReturn(true);
        when(pluginRegistryInst.get()).thenReturn(pluginRegistry);

        wiring = new McpStepCatalogWiring();
        wiring.registryInstance = registryInstance;
        wiring.dispatcherInstance = dispatcherInstance;
        wiring.pluginRegistryInstance = pluginRegistryInst;
    }

    @Test
    void populatesToolsFromDomainRegistry() {
        domainRegistry.register(new DomainModel("acl", null, "Access control", List.of(
                new OperationDescriptor("canAccess", OperationDescriptor.OperationType.QUERY,
                        "Check access",
                        List.of(new ParameterDescriptor("actorId", "String", true, "Actor ID", Map.of()),
                                new ParameterDescriptor("resourceId", "String", true, "Resource ID", Map.of())),
                        "Boolean", null, null)
        ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("acl_canAccess")).isPresent();
        var def = pluginRegistry.resolve("acl_canAccess").get();
        assertThat(def.inputs()).containsKey("actorId");
        assertThat(def.inputs()).containsKey("resourceId");
        assertThat(def.inputs().get("actorId").type()).isEqualTo(ParameterType.STRING);
        assertThat(def.inputs().get("actorId").required()).isTrue();
    }

    @Test
    void skipsStreamOperations() {
        domainRegistry.register(new DomainModel("events", null, "Events", List.of(
                new OperationDescriptor("subscribe", OperationDescriptor.OperationType.STREAM,
                        "Subscribe", List.of(), "Publisher", null, null),
                new OperationDescriptor("list", OperationDescriptor.OperationType.QUERY,
                        "List events", List.of(), "List", null, null)
        ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("events_list")).isPresent();
        assertThat(pluginRegistry.resolve("events_subscribe")).isEmpty();
    }

    @Test
    void mapsParameterTypes() {
        domainRegistry.register(new DomainModel("test", null, null, List.of(
                new OperationDescriptor("op", OperationDescriptor.OperationType.MUTATION, null,
                        List.of(new ParameterDescriptor("count", "Integer", false, null, Map.of()),
                                new ParameterDescriptor("ratio", "Double", false, null, Map.of()),
                                new ParameterDescriptor("active", "Boolean", false, null, Map.of()),
                                new ParameterDescriptor("tags", "List<String>", false, null, Map.of()),
                                new ParameterDescriptor("meta", "CustomType", false, null, Map.of())),
                        "void", null, null)
        ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        var def = pluginRegistry.resolve("test_op").get();
        assertThat(def.inputs().get("count").type()).isEqualTo(ParameterType.INTEGER);
        assertThat(def.inputs().get("ratio").type()).isEqualTo(ParameterType.NUMBER);
        assertThat(def.inputs().get("active").type()).isEqualTo(ParameterType.BOOLEAN);
        assertThat(def.inputs().get("tags").type()).isEqualTo(ParameterType.ARRAY);
        assertThat(def.inputs().get("meta").type()).isEqualTo(ParameterType.OBJECT);
    }

    @Test
    @SuppressWarnings("unchecked")
    void inertWhenRegistryNotResolvable() {
        Instance<DomainModelRegistry> absent = mock(Instance.class);
        when(absent.isResolvable()).thenReturn(false);
        wiring.registryInstance = absent;

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.availableActions()).isEmpty();
    }

    @Test
    void mapsNullTypeNameToString() {
        assertThat(McpStepCatalogWiring.mapType(null)).isEqualTo(ParameterType.STRING);
    }

    @Test
    void mapsCollectionToArray() {
        assertThat(McpStepCatalogWiring.mapType("Collection<Foo>")).isEqualTo(ParameterType.ARRAY);
    }

    @Test
    void mapsPrimitiveTypes() {
        assertThat(McpStepCatalogWiring.mapType("int")).isEqualTo(ParameterType.INTEGER);
        assertThat(McpStepCatalogWiring.mapType("long")).isEqualTo(ParameterType.INTEGER);
        assertThat(McpStepCatalogWiring.mapType("double")).isEqualTo(ParameterType.NUMBER);
        assertThat(McpStepCatalogWiring.mapType("float")).isEqualTo(ParameterType.NUMBER);
        assertThat(McpStepCatalogWiring.mapType("boolean")).isEqualTo(ParameterType.BOOLEAN);
    }

    interface SampleDomain {
        @GeneratePlugin(subject = "channelId")
        String sendMessage(String channelId, String message);

        String listMessages();

        @GeneratePlugin(exclude = true)
        void internalOp();

        @GeneratePlugin(name = "custom-name", description = "Custom desc", absorb = true)
        void namedOp();

        @GeneratePlugin(optionalParams = {"limit"})
        void search(String query, int limit);
    }

    interface RecordReturnDomain {
        record ChannelInfo(String id, String name, int memberCount) {}

        @GeneratePlugin
        ChannelInfo getChannel(String channelId);

        @GeneratePlugin
        List<String> listNames();

        @GeneratePlugin
        void deleteChannel(String channelId);
    }

    interface VoiceConnectorDomain {
        @GeneratePlugin
        void speak(String text);
    }

    interface VoiceIntegrationDomain {
        @GeneratePlugin
        void speak(String text);
    }

    interface OptionalReturnDomain {
        @GeneratePlugin
        java.util.Optional<String> findName(String id);
    }


    @Test
    void derivePluginName_simpleDomain() {
        assertThat(McpStepCatalogWiring.derivePluginName("acl", "canAccess"))
                .isEqualTo("acl-can-access");
    }

    @Test
    void derivePluginName_slashDomain() {
        assertThat(McpStepCatalogWiring.derivePluginName("connectors/voice", "speak"))
                .isEqualTo("voice-speak");
    }

    @Test
    void derivePluginName_consecutiveUppercase() {
        assertThat(McpStepCatalogWiring.derivePluginName("agent-http", "listHTTPMethods"))
                .isEqualTo("agent-http-list-http-methods");
    }

    @Test
    void derivePluginName_noCollision_usesShortName() {
        Set<String> collisions = Set.of();
        assertThat(McpStepCatalogWiring.derivePluginName("connectors/voice", "speak", collisions))
                .isEqualTo("voice-speak");
    }

    @Test
    void derivePluginName_collision_usesFullDomainPath() {
        Set<String> collisions = Set.of("voice-speak");
        assertThat(McpStepCatalogWiring.derivePluginName("connectors/voice", "speak", collisions))
                .isEqualTo("connectors-voice-speak");
    }

    @Test
    void derivePluginName_simpleDomain_unaffectedByCollision() {
        Set<String> collisions = Set.of("voice-speak");
        assertThat(McpStepCatalogWiring.derivePluginName("labels", "children", collisions))
                .isEqualTo("labels-children");
    }


    @Test
    void annotatedOperation_registersUnderDerivedName() throws Exception {
        Method method = SampleDomain.class.getMethod("sendMessage", String.class, String.class);
        domainRegistry.register(new DomainModel("test", null, "Test", List.of(
                new OperationDescriptor("sendMessage", OperationDescriptor.OperationType.MUTATION,
                                        "Send a message",
                                        List.of(new ParameterDescriptor("channelId", "String", true, null, Map.of()),
                                                new ParameterDescriptor("message", "String", true, null, Map.of())),
                                        "String", method, null)
                                                                             ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("test-send-message")).isPresent();
        var def  = pluginRegistry.resolve("test-send-message").get();
        var keys = def.inputs().keySet().stream().toList();
        assertThat(keys.get(0)).isEqualTo("channelId");
        assertThat(def.inputs().get("channelId").required()).isTrue();
    }

    @Test
    void excludedOperation_notRegistered() throws Exception {
        Method method = SampleDomain.class.getMethod("internalOp");
        domainRegistry.register(new DomainModel("test", null, "Test", List.of(
                new OperationDescriptor("internalOp", OperationDescriptor.OperationType.MUTATION,
                                        "Internal", List.of(), "void", method, null)
                                                                             ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("test-internal-op")).isEmpty();
        assertThat(pluginRegistry.resolve("test_internalOp")).isEmpty();
    }

    @Test
    void namedOperation_registersUnderExplicitName() throws Exception {
        Method method = SampleDomain.class.getMethod("namedOp");
        domainRegistry.register(new DomainModel("test", null, "Test", List.of(
                new OperationDescriptor("namedOp", OperationDescriptor.OperationType.MUTATION,
                                        "Named op", List.of(), "void", method, null)
                                                                             ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("custom-name")).isPresent();
        var def = pluginRegistry.resolve("custom-name").get();
        assertThat(def.description()).isEqualTo("Custom desc");
        assertThat(def.absorbSiblings()).isTrue();
    }

    @Test
    void optionalParamsOverride() throws Exception {
        Method method = SampleDomain.class.getMethod("search", String.class, int.class);
        domainRegistry.register(new DomainModel("test", null, "Test", List.of(
                new OperationDescriptor("search", OperationDescriptor.OperationType.QUERY,
                                        "Search",
                                        List.of(new ParameterDescriptor("query", "String", true, null, Map.of()),
                                                new ParameterDescriptor("limit", "int", true, null, Map.of())),
                                        "void", method, null)
                                                                             ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("test-search")).isPresent();
        var def = pluginRegistry.resolve("test-search").get();
        assertThat(def.inputs().get("query").required()).isTrue();
        assertThat(def.inputs().get("limit").required()).isFalse();
    }

    @Test
    void nonAnnotatedOperation_registersWithFlatName() {
        domainRegistry.register(new DomainModel("acl", null, "ACL", List.of(
                new OperationDescriptor("canAccess", OperationDescriptor.OperationType.QUERY,
                                        "Check", List.of(), "Boolean", null, null)
                                                                           ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("acl_canAccess")).isPresent();
        assertThat(pluginRegistry.resolve("acl-can-access")).isEmpty();
    }

    @Test
    void recordReturnType_producesComponentOutputs() throws Exception {
        Method method = RecordReturnDomain.class.getMethod("getChannel", String.class);
        domainRegistry.register(new DomainModel("channels", null, "Channels", List.of(
                new OperationDescriptor("getChannel", OperationDescriptor.OperationType.QUERY,
                                        "Get channel",
                                        List.of(new ParameterDescriptor("channelId", "String", true, null, Map.of())),
                                        "ChannelInfo", method, null)
                                                                                     ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("channels-get-channel")).isPresent();
        var def = pluginRegistry.resolve("channels-get-channel").get();
        assertThat(def.outputs()).containsKey("id");
        assertThat(def.outputs()).containsKey("name");
        assertThat(def.outputs()).containsKey("memberCount");
        assertThat(def.outputs().get("id").type()).isEqualTo(ParameterType.STRING);
        assertThat(def.outputs().get("memberCount").type()).isEqualTo(ParameterType.INTEGER);
    }

    @Test
    void listReturnType_producesItemsOutput() throws Exception {
        Method method = RecordReturnDomain.class.getMethod("listNames");
        domainRegistry.register(new DomainModel("channels", null, "Channels", List.of(
                new OperationDescriptor("listNames", OperationDescriptor.OperationType.QUERY,
                                        "List names", List.of(), "List", method, null)
                                                                                     ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("channels-list-names")).isPresent();
        var def = pluginRegistry.resolve("channels-list-names").get();
        assertThat(def.outputs()).containsKey("items");
        assertThat(def.outputs().get("items").type()).isEqualTo(ParameterType.ARRAY);
    }

    @Test
    void voidReturnType_producesEmptyOutputs() throws Exception {
        Method method = RecordReturnDomain.class.getMethod("deleteChannel", String.class);
        domainRegistry.register(new DomainModel("channels", null, "Channels", List.of(
                new OperationDescriptor("deleteChannel", OperationDescriptor.OperationType.MUTATION,
                                        "Delete", List.of(new ParameterDescriptor("channelId", "String", true, null, Map.of())),
                                        "void", method, null)
                                                                                     ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("channels-delete-channel")).isPresent();
        var def = pluginRegistry.resolve("channels-delete-channel").get();
        assertThat(def.outputs()).isEmpty();
    }

    @Test
    void collisionDetection_usesFullDomainPath() throws Exception {
        Method voiceConnectorSpeak   = VoiceConnectorDomain.class.getMethod("speak", String.class);
        Method voiceIntegrationSpeak = VoiceIntegrationDomain.class.getMethod("speak", String.class);

        domainRegistry.register(new DomainModel("connectors/voice", null, "Voice connector", List.of(
                new OperationDescriptor("speak", OperationDescriptor.OperationType.MUTATION,
                                        "Speak via connector",
                                        List.of(new ParameterDescriptor("text", "String", true, null, Map.of())),
                                        "void", voiceConnectorSpeak, null)
                                                                                                    ), List.of(), Map.of()));

        domainRegistry.register(new DomainModel("integrations/voice", null, "Voice integration", List.of(
                new OperationDescriptor("speak", OperationDescriptor.OperationType.MUTATION,
                                        "Speak via integration",
                                        List.of(new ParameterDescriptor("text", "String", true, null, Map.of())),
                                        "void", voiceIntegrationSpeak, null)
                                                                                                        ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("connectors-voice-speak")).isPresent();
        assertThat(pluginRegistry.resolve("integrations-voice-speak")).isPresent();
        assertThat(pluginRegistry.resolve("voice-speak")).isEmpty();
    }

    @Test
    void optionalReturnType_producesObjectOutput() throws Exception {
        Method method = OptionalReturnDomain.class.getMethod("findName", String.class);
        domainRegistry.register(new DomainModel("test", null, "Test", List.of(
                new OperationDescriptor("findName", OperationDescriptor.OperationType.QUERY,
                                        "Find name",
                                        List.of(new ParameterDescriptor("id", "String", true, null, Map.of())),
                                        "Optional", method, null)
                                                                             ), List.of(), Map.of()));

        wiring.onScanComplete(new ModelScanComplete());

        assertThat(pluginRegistry.resolve("test-find-name")).isPresent();
        var def = pluginRegistry.resolve("test-find-name").get();
        assertThat(def.outputs()).containsKey("result");
        assertThat(def.outputs().get("result").type()).isEqualTo(ParameterType.OBJECT);
    }
}
