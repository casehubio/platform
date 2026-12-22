package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ProviderUnavailableException;
import io.casehub.platform.api.authn.ProvisioningContext;
import io.casehub.platform.api.authn.ProvisioningFlowOrchestrator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoOpProvisioningFlowOrchestratorTest {

    private final ProvisioningFlowOrchestrator orchestrator =
            new NoOpProvisioningFlowOrchestrator();

    @Test
    void initiateThrowsProviderUnavailable() {
        var ctx = new ProvisioningContext("actor", "t1", "signal", Map.of());
        assertThatThrownBy(() -> orchestrator.initiate(ctx))
                .isInstanceOf(ProviderUnavailableException.class)
                .hasMessageContaining("No ProvisioningFlowProvider configured");
    }

    @Test
    void advanceThrowsProviderUnavailable() {
        assertThatThrownBy(() -> orchestrator.advance("flow-1", "actor", "t1", Map.of()))
                .isInstanceOf(ProviderUnavailableException.class);
    }

    @Test
    void availableMethodsReturnsEmpty() {
        assertThat(orchestrator.availableMethods()).isEmpty();
    }

    @Test
    void providerDescriptorsReturnsEmpty() {
        assertThat(orchestrator.providerDescriptors()).isEmpty();
    }
}
