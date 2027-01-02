package io.casehub.plugin.catalog.mcp;

import io.casehub.platform.mcp.DomainModelRegistry;
import io.casehub.plugin.manifest.Capability;
import io.casehub.plugin.manifest.CatalogStartupComplete;
import io.casehub.plugin.manifest.ContentMode;
import io.casehub.plugin.manifest.LifecycleStatus;
import io.casehub.plugin.manifest.PluginCapabilities;
import io.casehub.plugin.manifest.PluginContent;
import io.casehub.plugin.manifest.PluginDeregisteredEvent;
import io.casehub.plugin.manifest.PluginDiscoverability;
import io.casehub.plugin.manifest.PluginIdentity;
import io.casehub.plugin.manifest.PluginLifecycle;
import io.casehub.plugin.manifest.PluginManifest;
import io.casehub.plugin.manifest.PluginRegisteredEvent;
import io.casehub.plugin.manifest.RegistrationPhase;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.StepPluginExecutor;
import io.casehub.yaml.step.catalog.CompositePluginRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class McpCatalogProjectionIntegrationTest {

    private StubPluginCatalog catalog;
    private DomainModelRegistry domainModelRegistry;
    private StubToolManager toolManager;
    private CompositePluginRegistry stepRegistry;
    private McpCatalogProjection projection;

    @BeforeEach
    void setUp() {
        catalog = new StubPluginCatalog();
        domainModelRegistry = new DomainModelRegistry();
        toolManager = new StubToolManager();
        stepRegistry = new CompositePluginRegistry();

        var serviceRegistry = new MapServiceRegistry();
        var stepExecutor = new StepPluginExecutor(stepRegistry, serviceRegistry);

        projection = new McpCatalogProjection(
            catalog, domainModelRegistry, toolManager,
            List.of(stepExecutor), List.of("step.primitive"));
    }

    @Test
    void fullLifecycle_register_discover_invoke_deregister() {
        stepRegistry.register(Definition.of("rest-call")
            .description("Makes an HTTP request")
            .execute((params, svc) -> Result.of(Map.of(
                "status-code", 200,
                "body", "response for " + params.get("url"))))
            .build());

        catalog.add(manifest("rest-call", "Makes an HTTP request"));
        projection.onCatalogStartupComplete(new CatalogStartupComplete(1));

        assertThat(projection.projectedToolNames()).containsExactly("step_rest_call");
        assertThat(toolManager.toolNames()).containsExactly("step_rest_call");
        assertThat(domainModelRegistry.getDomain("step.primitive")).isPresent();
        assertThat(domainModelRegistry.getDomain("step.primitive").get().operations()).hasSize(1);

        var response = toolManager.invoke("step_rest_call", Map.of("url", "http://example.com"));
        assertThat(response.isError()).isFalse();
        var text = response.firstContent().asText().text();
        assertThat(text).contains("\"status-code\":200");
        assertThat(text).contains("response for http://example.com");

        projection.onPluginDeregistered(new PluginDeregisteredEvent(
            new PluginIdentity("rest-call", "1", null)));
        assertThat(projection.projectedToolNames()).isEmpty();
        assertThat(domainModelRegistry.getDomain("step.primitive")).isEmpty();
    }

    @Test
    void lateRegistration_addsToolAndDomainModel() {
        projection.onCatalogStartupComplete(new CatalogStartupComplete(0));
        assertThat(projection.projectedToolNames()).isEmpty();

        stepRegistry.register(Definition.of("send-email")
            .description("Sends an email")
            .execute((params, svc) -> Result.of(Map.of("sent", true)))
            .build());

        var manifest = manifest("send-email", "Sends an email");
        projection.onPluginRegistered(new PluginRegisteredEvent(manifest, RegistrationPhase.LATE));

        assertThat(projection.projectedToolNames()).containsExactly("step_send_email");
        assertThat(domainModelRegistry.getDomain("step.primitive")).isPresent();

        var response = toolManager.invoke("step_send_email", Map.of());
        assertThat(response.isError()).isFalse();
        assertThat(response.firstContent().asText().text()).contains("\"sent\":true");
    }

    @Test
    void invokeWithMissingDefinition_returnsError() {
        catalog.add(manifest("no-definition", "Has no step Definition"));
        projection.onCatalogStartupComplete(new CatalogStartupComplete(1));

        var response = toolManager.invoke("step_no_definition", Map.of());
        assertThat(response.isError()).isTrue();
        assertThat(response.firstContent().asText().text()).contains("no-definition");
    }

    @Test
    void invokeWithFailingStep_returnsError() {
        stepRegistry.register(Definition.of("failing-step")
            .description("Always fails")
            .execute((params, svc) -> Result.failed("database unreachable"))
            .build());

        catalog.add(manifest("failing-step", "Always fails"));
        projection.onCatalogStartupComplete(new CatalogStartupComplete(1));

        var response = toolManager.invoke("step_failing_step", Map.of());
        assertThat(response.isError()).isTrue();
        assertThat(response.firstContent().asText().text()).contains("database unreachable");
    }

    @Test
    void multipleSteps_allProjectedAndInvocable() {
        stepRegistry.register(Definition.of("rest-call")
            .description("HTTP")
            .execute((params, svc) -> Result.of(Map.of("step", "rest-call")))
            .build());
        stepRegistry.register(Definition.of("send-email")
            .description("Email")
            .execute((params, svc) -> Result.of(Map.of("step", "send-email")))
            .build());

        catalog.add(manifest("rest-call", "HTTP"));
        catalog.add(manifest("send-email", "Email"));
        projection.onCatalogStartupComplete(new CatalogStartupComplete(2));

        assertThat(projection.projectedToolNames())
            .containsExactlyInAnyOrder("step_rest_call", "step_send_email");

        var r1 = toolManager.invoke("step_rest_call", Map.of());
        assertThat(r1.firstContent().asText().text()).contains("\"step\":\"rest-call\"");

        var r2 = toolManager.invoke("step_send_email", Map.of());
        assertThat(r2.firstContent().asText().text()).contains("\"step\":\"send-email\"");
    }


    @Test
    void mvelPlaybook_fullLifecycle() {
        var playbookStore   = new io.casehub.plugin.catalog.core.InMemoryPlaybookStore();
        var mvelExecutor    = new MvelPluginExecutor(playbookStore);
        var serviceRegistry = new MapServiceRegistry();
        var stepExecutor    = new StepPluginExecutor(stepRegistry, serviceRegistry);

        var projectionWithPlaybooks = new McpCatalogProjection(
                catalog, domainModelRegistry, toolManager,
                List.of(stepExecutor, mvelExecutor),
                List.of("step.primitive", "playbook"));

        var identity = new PluginIdentity("greet-user", "1", null);
        playbookStore.store(identity, "String greeting = \"Hello \" + name; return greeting;");

        var cap = new Capability("playbook", "greet-user", "1");
        var playbookManifest = new PluginManifest(
                identity,
                new PluginCapabilities(List.of(cap), List.of()),
                new PluginDiscoverability("Greets a user", List.of(), List.of(), null, null),
                new PluginContent(ContentMode.STORED, "mvel", null),
                new PluginLifecycle(LifecycleStatus.ACTIVE, null));

        catalog.add(playbookManifest);
        projectionWithPlaybooks.onCatalogStartupComplete(new CatalogStartupComplete(1));

        assertThat(projectionWithPlaybooks.projectedToolNames())
                .containsExactly("step_greet_user");

        var response = toolManager.invoke("step_greet_user", Map.of("name", "Alice"));
        assertThat(response.isError()).isFalse();
        assertThat(response.firstContent().asText().text()).contains("Hello Alice");
    }

    @Test
    void mvelPlaybook_runtimeError_returnsErrorResponse() {
        var playbookStore = new io.casehub.plugin.catalog.core.InMemoryPlaybookStore();
        var mvelExecutor  = new MvelPluginExecutor(playbookStore);

        var projectionWithPlaybooks = new McpCatalogProjection(
                catalog, domainModelRegistry, toolManager,
                List.of(mvelExecutor),
                List.of("playbook"));

        var identity = new PluginIdentity("bad-playbook", "1", null);
        playbookStore.store(identity, "Object x = null; return x.toString();");

        var cap = new Capability("playbook", "bad-playbook", "1");
        var playbookManifest = new PluginManifest(
                identity,
                new PluginCapabilities(List.of(cap), List.of()),
                new PluginDiscoverability("A bad playbook", List.of(), List.of(), null, null),
                new PluginContent(ContentMode.STORED, "mvel", null),
                new PluginLifecycle(LifecycleStatus.ACTIVE, null));

        catalog.add(playbookManifest);
        projectionWithPlaybooks.onCatalogStartupComplete(new CatalogStartupComplete(1));

        var response = toolManager.invoke("step_bad_playbook", Map.of());
        assertThat(response.isError()).isTrue();
    }

    private static PluginManifest manifest(String name, String description) {
        var cap = new Capability("step.primitive", name, "1");
        return new PluginManifest(
            new PluginIdentity(name, "1", null),
            new PluginCapabilities(List.of(cap), List.of()),
            new PluginDiscoverability(description, List.of(), List.of(), null, null),
            new PluginContent(ContentMode.REFERENCED, "java", null),
            new PluginLifecycle(LifecycleStatus.ACTIVE, null));
    }
}
