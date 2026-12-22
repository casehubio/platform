package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Set;

public interface ProvisioningFlowProvider {

    String method();

    ProvisioningStep initiate(String flowId, ProvisioningContext context);

    ProvisioningStep advance(String flowId, Map<String, Object> stepData)
            throws ProvisioningFlowException;

    default AuthenticationProviderDescriptor descriptor() {
        return new AuthenticationProviderDescriptor(
                method(), method(), AuthenticationMethodType.PROVISIONING,
                Set.of());
    }
}
