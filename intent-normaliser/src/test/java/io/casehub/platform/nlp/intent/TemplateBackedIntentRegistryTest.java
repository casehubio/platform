package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.template.registry.TemplateSchema;
import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateBackedIntentRegistryTest {

    private StubTemplateRegistry templateRegistry;
    private TemplateBackedIntentRegistry registry;

    @BeforeEach
    void setUp() {
        templateRegistry = new StubTemplateRegistry();
        registry = new TemplateBackedIntentRegistry(templateRegistry);
    }

    @Test
    void registerAndResolveExplicitIntent() {
        var intent = new AtomicIntent("check-balance", "banking", Set.of("accountId"));
        registry.register(intent);

        var resolved = registry.resolve("check-balance", "banking");

        assertThat(resolved).isPresent();
        assertThat(resolved.get()).isEqualTo(intent);
    }

    @Test
    void resolveUnknownIntentReturnsEmpty() {
        assertThat(registry.resolve("nonexistent", "banking")).isEmpty();
    }

    @Test
    void allIntentsInNamespace() {
        var i1 = new AtomicIntent("check-balance", "banking", Set.of("accountId"));
        var i2 = new AtomicIntent("transfer-funds", "banking", Set.of("amount"));
        var i3 = new AtomicIntent("set-temperature", "household", Set.of("temp"));
        registry.register(i1);
        registry.register(i2);
        registry.register(i3);

        assertThat(registry.allIntents("banking")).containsExactlyInAnyOrder(i1, i2);
        assertThat(registry.allIntents("household")).containsExactlyInAnyOrder(i3);
        assertThat(registry.allIntents("unknown")).isEmpty();
    }

    @Test
    void scanPopulatesIntentsFromTemplateSchemas() {
        templateRegistry.addSchema(new TemplateSchema(
                "banking", "check-balance",
                List.of("check balance for ${accountId}"),
                Map.of("accountId", new VariableConstraint.StringConstraint(false)),
                List.of()));
        templateRegistry.addSchema(new TemplateSchema(
                "banking", "transfer-funds",
                List.of("transfer ${amount}"),
                Map.of("amount", new VariableConstraint.StringConstraint(false)),
                List.of()));

        registry.scan();

        assertThat(registry.allIntents("banking")).hasSize(2);
        var checkBalance = registry.resolve("check-balance", "banking");
        assertThat(checkBalance).isPresent();
        assertThat(checkBalance.get().parameters()).containsExactly("accountId");
    }

    @Test
    void scanPreservesExplicitRegistrations() {
        var explicit = new AtomicIntent("llm-only-intent", "banking", Set.of());
        registry.register(explicit);

        templateRegistry.addSchema(new TemplateSchema(
                "banking", "check-balance",
                List.of("check balance"),
                Map.of(),
                List.of()));
        registry.scan();

        assertThat(registry.allIntents("banking")).hasSize(2);
        assertThat(registry.resolve("llm-only-intent", "banking")).isPresent();
    }

    @Test
    void explicitRegistrationOverridesScanned() {
        templateRegistry.addSchema(new TemplateSchema(
                "banking", "check-balance",
                List.of("check balance"),
                Map.of(),
                List.of()));
        registry.scan();

        var override = new AtomicIntent("check-balance", "banking",
                Set.of("accountId", "currency"));
        registry.register(override);

        var resolved = registry.resolve("check-balance", "banking");
        assertThat(resolved).isPresent();
        assertThat(resolved.get().parameters()).containsExactlyInAnyOrder("accountId", "currency");
    }
}
