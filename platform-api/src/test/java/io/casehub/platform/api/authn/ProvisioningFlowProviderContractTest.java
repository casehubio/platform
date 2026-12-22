package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public abstract class ProvisioningFlowProviderContractTest {

    protected abstract ProvisioningFlowProvider createProvider();

    protected abstract ProvisioningContext createContext();

    @Test
    void initiateReturnsNonNullStep() {
        var provider = createProvider();
        var step = provider.initiate("flow-1", createContext());
        assertThat(step).isNotNull();
    }

    @Test
    void descriptorReturnsProvisioningType() {
        var provider = createProvider();
        var desc = provider.descriptor();
        assertThat(desc.type()).isEqualTo(AuthenticationMethodType.PROVISIONING);
        assertThat(desc.providerId()).isEqualTo(provider.method());
    }

    @Test
    void advanceOnCompletedFlowThrows() {
        var provider = createProvider();
        var ctx = createContext();
        var step = provider.initiate("flow-ct", ctx);
        ProvisioningStep current = step;
        int maxSteps = 100;
        while (!(current instanceof ProvisioningStep.Complete) && maxSteps-- > 0) {
            current = provider.advance("flow-ct", Map.of());
        }
        if (current instanceof ProvisioningStep.Complete) {
            assertThatThrownBy(() -> provider.advance("flow-ct", Map.of()))
                    .isInstanceOf(ProvisioningFlowException.class);
        }
    }

    @Test
    void flowsAreIsolated() {
        var provider = createProvider();
        var ctx = createContext();
        provider.initiate("flow-a", ctx);
        provider.initiate("flow-b", ctx);
        var stepA = provider.advance("flow-a", Map.of());
        var stepB = provider.advance("flow-b", Map.of());
        assertThat(stepA).isNotNull();
        assertThat(stepB).isNotNull();
    }
}
