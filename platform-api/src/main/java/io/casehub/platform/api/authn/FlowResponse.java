package io.casehub.platform.api.authn;

public record FlowResponse(String flowId, ProvisioningStep currentStep) {}
