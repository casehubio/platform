package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProvisioningTypesTest {

    @Test
    void provisioningContextRequiresNonNullFields() {
        assertThatThrownBy(() -> new ProvisioningContext(null, "t1", "signal", Map.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProvisioningContext("actor", null, "signal", Map.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ProvisioningContext("actor", "t1", null, Map.of()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void provisioningContextDefaultsHintsToEmptyMap() {
        var ctx = new ProvisioningContext("actor", "t1", "signal", null);
        assertThat(ctx.hints()).isNotNull().isEmpty();
    }

    @Test
    void provisioningContextCopiesHints() {
        var hints = new java.util.HashMap<String, Object>();
        hints.put("phone", "+1234567890");
        var ctx = new ProvisioningContext("actor", "t1", "signal", hints);
        assertThat(ctx.hints()).containsEntry("phone", "+1234567890");
        assertThatThrownBy(() -> ctx.hints().put("extra", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void flowRecordRequiresNonNullFields() {
        assertThatThrownBy(() -> new FlowRecord(
                null, "signal", "actor", "t1", Instant.now(), Instant.now().plusSeconds(300)))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void provisioningConnectionRecordDefaultsEmptyData() {
        var record = new ProvisioningConnectionRecord(
                "actor", "signal", "t1", null, Instant.now());
        assertThat(record.connectionData()).isNotNull().isEmpty();
    }

    @Test
    void provisioningConnectionRecordCopiesData() {
        var data = new java.util.HashMap<String, Object>();
        data.put("deviceId", "dev-1");
        var record = new ProvisioningConnectionRecord(
                "actor", "signal", "t1", data, Instant.now());
        assertThat(record.connectionData()).containsEntry("deviceId", "dev-1");
        assertThatThrownBy(() -> record.connectionData().put("extra", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void flowResponseCarriesFlowIdAndStep() {
        var step = new ProvisioningStep.DisplayChallenge(
                "Scan", "uri", ChallengeFormat.QR_CODE);
        var response = new FlowResponse("flow-1", step);
        assertThat(response.flowId()).isEqualTo("flow-1");
        assertThat(response.currentStep()).isSameAs(step);
    }

    @Test
    void provisioningFlowProviderDescriptorDefaultsToProvisioning() {
        ProvisioningFlowProvider provider = new ProvisioningFlowProvider() {
            @Override public String method() { return "test"; }
            @Override public ProvisioningStep initiate(String flowId, ProvisioningContext ctx) { return null; }
            @Override public ProvisioningStep advance(String flowId, Map<String, Object> data) { return null; }
        };
        var desc = provider.descriptor();
        assertThat(desc.type()).isEqualTo(AuthenticationMethodType.PROVISIONING);
        assertThat(desc.providerId()).isEqualTo("test");
    }

    @Test
    void provisioningFlowOrchestratorIsAnInterface() {
        assertThat(ProvisioningFlowOrchestrator.class.isInterface()).isTrue();
    }
}
