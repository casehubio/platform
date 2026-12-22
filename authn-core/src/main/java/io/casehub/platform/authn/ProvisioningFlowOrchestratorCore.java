package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.FlowRecord;
import io.casehub.platform.api.authn.FlowResponse;
import io.casehub.platform.api.authn.FlowStateStore;
import io.casehub.platform.api.authn.ProviderUnavailableException;
import io.casehub.platform.api.authn.ProvisioningConnectionRecord;
import io.casehub.platform.api.authn.ProvisioningConnectionStore;
import io.casehub.platform.api.authn.ProvisioningContext;
import io.casehub.platform.api.authn.ProvisioningFlowException;
import io.casehub.platform.api.authn.ProvisioningFlowOrchestrator;
import io.casehub.platform.api.authn.ProvisioningFlowProvider;
import io.casehub.platform.api.authn.ProvisioningStep;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class ProvisioningFlowOrchestratorCore implements ProvisioningFlowOrchestrator {

    private static final long DEFAULT_FLOW_TTL_SECONDS = 600;

    private final Map<String, ProvisioningFlowProvider> providers;
    private final FlowStateStore flowStateStore;
    private final ProvisioningConnectionStore connectionStore;

    public ProvisioningFlowOrchestratorCore(
            List<ProvisioningFlowProvider> providers,
            FlowStateStore flowStateStore,
            ProvisioningConnectionStore connectionStore) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        ProvisioningFlowProvider::method, p -> p));
        this.flowStateStore = flowStateStore;
        this.connectionStore = connectionStore;
    }

    @Override
    public FlowResponse initiate(ProvisioningContext context) {
        var provider  = resolveProvider(context.provider());
        var flowId    = UUID.randomUUID().toString();
        var now       = Instant.now();
        var firstStep = provider.initiate(flowId, context);
        var record = new FlowRecord(flowId, context.provider(),
                                    context.actorId(), context.tenancyId(),
                                    now, now.plusSeconds(DEFAULT_FLOW_TTL_SECONDS));
        flowStateStore.store(record);
        if (firstStep instanceof ProvisioningStep.Complete complete) {
            connectionStore.store(new ProvisioningConnectionRecord(
                    context.actorId(), context.provider(), context.tenancyId(),
                    complete.connectionData(), Instant.now()));
            flowStateStore.complete(flowId);
        }
        return new FlowResponse(flowId, firstStep);
    }

    @Override
    public FlowResponse advance(String flowId, String actorId, String tenancyId,
                                Map<String, Object> stepData) {
        var record = flowStateStore.load(flowId)
                .orElseThrow(() -> new ProvisioningFlowException(
                        "unknown", flowId, "Flow not found: " + flowId));
        if (record.expiresAt().isBefore(Instant.now())) {
            flowStateStore.complete(flowId);
            throw new ProvisioningFlowException(
                    record.provider(), flowId, "Flow expired: " + flowId);
        }
        if (!record.actorId().equals(actorId)) {
            throw new ProvisioningFlowException(
                    record.provider(), flowId,
                    "Actor mismatch on flow: " + flowId);
        }
        if (!record.tenancyId().equals(tenancyId)) {
            throw new ProvisioningFlowException(
                    record.provider(), flowId,
                    "Tenant mismatch on flow: " + flowId);
        }
        var provider = resolveProvider(record.provider());
        ProvisioningStep nextStep;
        try {
            nextStep = provider.advance(flowId, stepData);
        } catch (ProvisioningFlowException e) {
            flowStateStore.complete(flowId);
            throw e;
        }
        if (nextStep instanceof ProvisioningStep.Complete complete) {
            connectionStore.store(new ProvisioningConnectionRecord(
                    record.actorId(), record.provider(), record.tenancyId(),
                    complete.connectionData(), Instant.now()));
            flowStateStore.complete(flowId);
        }
        return new FlowResponse(flowId, nextStep);
    }

    @Override
    public Set<String> availableMethods() {
        return providers.keySet();
    }

    @Override
    public List<AuthenticationProviderDescriptor> providerDescriptors() {
        return providers.values().stream()
                .map(ProvisioningFlowProvider::descriptor)
                .toList();
    }

    private ProvisioningFlowProvider resolveProvider(String method) {
        var provider = providers.get(method);
        if (provider == null) {
            throw new ProviderUnavailableException(method,
                    "No provisioning provider for method: " + method);
        }
        return provider;
    }
}
