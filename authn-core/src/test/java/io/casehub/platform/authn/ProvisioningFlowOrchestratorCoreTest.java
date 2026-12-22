package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.ChallengeFormat;
import io.casehub.platform.api.authn.FlowRecord;
import io.casehub.platform.api.authn.FlowStateStore;
import io.casehub.platform.api.authn.PollStrategy;
import io.casehub.platform.api.authn.ProviderUnavailableException;
import io.casehub.platform.api.authn.ProvisioningConnectionRecord;
import io.casehub.platform.api.authn.ProvisioningConnectionStore;
import io.casehub.platform.api.authn.ProvisioningContext;
import io.casehub.platform.api.authn.ProvisioningFlowException;
import io.casehub.platform.api.authn.ProvisioningFlowProvider;
import io.casehub.platform.api.authn.ProvisioningStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProvisioningFlowOrchestratorCoreTest {

    private TestFlowStateStore flowStore;
    private TestProvisioningConnectionStore connectionStore;
    private ProvisioningFlowOrchestratorCore orchestrator;

    @BeforeEach
    void setUp() {
        flowStore = new TestFlowStateStore();
        connectionStore = new TestProvisioningConnectionStore();
        var provider = new StubProvisioningFlowProvider();
        orchestrator = new ProvisioningFlowOrchestratorCore(
                List.of(provider), flowStore, connectionStore);
    }

    @Test
    void initiateCreatesFlowAndReturnsFirstStep() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var response = orchestrator.initiate(ctx);
        assertThat(response.flowId()).isNotNull().isNotEmpty();
        assertThat(response.currentStep()).isInstanceOf(ProvisioningStep.DisplayChallenge.class);
        assertThat(flowStore.load(response.flowId())).isPresent();
    }

    @Test
    void initiateThrowsForUnknownProvider() {
        var ctx = new ProvisioningContext("actor", "t1", "unknown", Map.of());
        assertThatThrownBy(() -> orchestrator.initiate(ctx))
                .isInstanceOf(ProviderUnavailableException.class);
    }

    @Test
    void advanceProgressesFlow() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var init = orchestrator.initiate(ctx);
        var advanced = orchestrator.advance(
                init.flowId(), "actor", "t1", Map.of());
        assertThat(advanced.currentStep()).isInstanceOf(ProvisioningStep.AwaitResponse.class);
    }

    @Test
    void advanceToCompleteStoresConnection() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var init = orchestrator.initiate(ctx);
        orchestrator.advance(init.flowId(), "actor", "t1", Map.of());
        var complete = orchestrator.advance(init.flowId(), "actor", "t1", Map.of());
        assertThat(complete.currentStep()).isInstanceOf(ProvisioningStep.Complete.class);
        assertThat(connectionStore.load("actor", "stub", "t1")).isPresent();
        assertThat(flowStore.load(init.flowId())).isEmpty();
    }

    @Test
    void advanceRejectsMismatchedActor() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var init = orchestrator.initiate(ctx);
        assertThatThrownBy(() ->
                orchestrator.advance(init.flowId(), "other-actor", "t1", Map.of()))
                .isInstanceOf(ProvisioningFlowException.class);
    }

    @Test
    void advanceRejectsMismatchedTenant() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var init = orchestrator.initiate(ctx);
        assertThatThrownBy(() ->
                orchestrator.advance(init.flowId(), "actor", "other-tenant", Map.of()))
                .isInstanceOf(ProvisioningFlowException.class);
    }

    @Test
    void advanceRejectsExpiredFlow() {
        var ctx = new ProvisioningContext("actor", "t1", "stub", Map.of());
        var init = orchestrator.initiate(ctx);
        var record = flowStore.load(init.flowId()).orElseThrow();
        flowStore.store(new FlowRecord(record.flowId(), record.provider(),
                record.actorId(), record.tenancyId(),
                record.createdAt(), Instant.now().minusSeconds(1)));
        assertThatThrownBy(() ->
                orchestrator.advance(init.flowId(), "actor", "t1", Map.of()))
                .isInstanceOf(ProvisioningFlowException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void advanceRejectsUnknownFlowId() {
        assertThatThrownBy(() ->
                orchestrator.advance("unknown", "actor", "t1", Map.of()))
                .isInstanceOf(ProvisioningFlowException.class);
    }

    @Test
    void advanceCleansUpOnProviderException() {
        var failProvider = new FailingProvisioningFlowProvider();
        var orch = new ProvisioningFlowOrchestratorCore(
                List.of(failProvider), flowStore, connectionStore);
        var ctx = new ProvisioningContext("actor", "t1", "fail-stub", Map.of());
        var init = orch.initiate(ctx);
        assertThatThrownBy(() ->
                orch.advance(init.flowId(), "actor", "t1", Map.of()))
                .isInstanceOf(ProvisioningFlowException.class);
        assertThat(flowStore.load(init.flowId())).isEmpty();
    }

    @Test
    void availableMethodsReturnsProviderMethods() {
        assertThat(orchestrator.availableMethods()).containsExactly("stub");
    }

    @Test
    void providerDescriptorsReturnsDescriptors() {
        var descriptors = orchestrator.providerDescriptors();
        assertThat(descriptors).hasSize(1);
        assertThat(descriptors.get(0).type())
                .isEqualTo(AuthenticationMethodType.PROVISIONING);
    }

    @Test
    void initiateSingleStepCompleteStoresConnectionAndCleansUpFlow() {
        var singleStepProvider = new ProvisioningFlowProvider() {
            @Override
            public String method() {return "single-step";}

            @Override
            public ProvisioningStep initiate(String flowId, ProvisioningContext context) {
                return new ProvisioningStep.Complete(Map.of("key", "value"));
            }

            @Override
            public ProvisioningStep advance(String flowId, Map<String, Object> stepData) {
                throw new ProvisioningFlowException("single-step", flowId, "Already completed");
            }
        };
        var orch = new ProvisioningFlowOrchestratorCore(
                List.of(singleStepProvider), flowStore, connectionStore);
        var ctx      = new ProvisioningContext("actor", "t1", "single-step", Map.of());
        var response = orch.initiate(ctx);
        assertThat(response.currentStep()).isInstanceOf(ProvisioningStep.Complete.class);
        assertThat(connectionStore.load("actor", "single-step", "t1")).isPresent();
        assertThat(flowStore.load(response.flowId())).isEmpty();
    }


    static class StubProvisioningFlowProvider implements ProvisioningFlowProvider {
        private final Map<String, Integer> stepCounters = new ConcurrentHashMap<>();

        @Override public String method() { return "stub"; }

        @Override
        public ProvisioningStep initiate(String flowId, ProvisioningContext context) {
            stepCounters.put(flowId, 0);
            return new ProvisioningStep.DisplayChallenge(
                    "Scan", "stub://link", ChallengeFormat.QR_CODE);
        }

        @Override
        public ProvisioningStep advance(String flowId, Map<String, Object> stepData) {
            int step = stepCounters.merge(flowId, 1, Integer::sum);
            return switch (step) {
                case 1 -> new ProvisioningStep.AwaitResponse(
                        "Waiting", Duration.ofMinutes(2), PollStrategy.POLL);
                case 2 -> new ProvisioningStep.Complete(
                        Map.of("deviceId", "dev-123"));
                default -> throw new ProvisioningFlowException(
                        "stub", flowId, "Flow already completed");
            };
        }
    }

    static class FailingProvisioningFlowProvider implements ProvisioningFlowProvider {
        @Override public String method() { return "fail-stub"; }

        @Override
        public ProvisioningStep initiate(String flowId, ProvisioningContext context) {
            return new ProvisioningStep.DisplayChallenge(
                    "Will fail", "stub://fail", ChallengeFormat.QR_CODE);
        }

        @Override
        public ProvisioningStep advance(String flowId, Map<String, Object> stepData) {
            throw new ProvisioningFlowException("fail-stub", flowId, "Simulated failure");
        }
    }

    static class TestFlowStateStore implements FlowStateStore {
        private final ConcurrentHashMap<String, FlowRecord> flows = new ConcurrentHashMap<>();

        @Override public void store(FlowRecord record) { flows.put(record.flowId(), record); }
        @Override public Optional<FlowRecord> load(String flowId) { return Optional.ofNullable(flows.get(flowId)); }
        @Override public void complete(String flowId) { flows.remove(flowId); }
        @Override public int purgeExpired(Instant cutoff) {
            int[] c = {0};
            flows.entrySet().removeIf(e -> { if (e.getValue().expiresAt().isBefore(cutoff)) { c[0]++; return true; } return false; });
            return c[0];
        }
    }

    static class TestProvisioningConnectionStore implements ProvisioningConnectionStore {
        private final ConcurrentHashMap<String, ProvisioningConnectionRecord> connections = new ConcurrentHashMap<>();

        @Override public void store(ProvisioningConnectionRecord record) { connections.put(key(record), record); }
        @Override public Optional<ProvisioningConnectionRecord> load(String actorId, String provider, String tenancyId) { return Optional.ofNullable(connections.get(actorId + "|" + provider + "|" + tenancyId)); }
        @Override public void delete(String actorId, String provider, String tenancyId) { connections.remove(actorId + "|" + provider + "|" + tenancyId); }
        private static String key(ProvisioningConnectionRecord r) { return r.actorId() + "|" + r.provider() + "|" + r.tenancyId(); }
    }
}
