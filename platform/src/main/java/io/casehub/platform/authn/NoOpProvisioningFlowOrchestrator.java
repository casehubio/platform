package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.FlowResponse;
import io.casehub.platform.api.authn.ProviderUnavailableException;
import io.casehub.platform.api.authn.ProvisioningContext;
import io.casehub.platform.api.authn.ProvisioningFlowOrchestrator;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;
import java.util.Set;

@DefaultBean
@ApplicationScoped
public class NoOpProvisioningFlowOrchestrator implements ProvisioningFlowOrchestrator {

    @Override
    public FlowResponse initiate(ProvisioningContext context) {
        throw new ProviderUnavailableException(context.provider(),
                "No ProvisioningFlowProvider configured");
    }

    @Override
    public FlowResponse advance(String flowId, String actorId, String tenancyId,
                                Map<String, Object> stepData) {
        throw new ProviderUnavailableException(flowId,
                "No ProvisioningFlowProvider configured");
    }

    @Override
    public Set<String> availableMethods() {
        return Set.of();
    }

    @Override
    public List<AuthenticationProviderDescriptor> providerDescriptors() {
        return List.of();
    }
}
