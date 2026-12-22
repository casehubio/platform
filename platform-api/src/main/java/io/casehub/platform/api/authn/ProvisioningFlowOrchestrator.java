package io.casehub.platform.api.authn;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ProvisioningFlowOrchestrator {

    FlowResponse initiate(ProvisioningContext context);

    FlowResponse advance(String flowId, String actorId, String tenancyId,
                         Map<String, Object> stepData);

    Set<String> availableMethods();

    List<AuthenticationProviderDescriptor> providerDescriptors();
}
