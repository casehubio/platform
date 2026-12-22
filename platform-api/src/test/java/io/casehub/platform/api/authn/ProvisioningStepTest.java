package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProvisioningStepTest {

    @Test
    void displayChallengeCarriesFields() {
        var step = new ProvisioningStep.DisplayChallenge(
                "Scan with Signal", "sgnl://link?uuid=abc", ChallengeFormat.QR_CODE);
        assertThat(step.label()).isEqualTo("Scan with Signal");
        assertThat(step.uri()).isEqualTo("sgnl://link?uuid=abc");
        assertThat(step.format()).isEqualTo(ChallengeFormat.QR_CODE);
        assertThat(step).isInstanceOf(ProvisioningStep.class);
    }

    @Test
    void collectInputReusesCredentialField() {
        var fields = List.of(
                new CredentialField("phone", "Phone Number", "text", true));
        var step = new ProvisioningStep.CollectInput("Enter phone", fields);
        assertThat(step.label()).isEqualTo("Enter phone");
        assertThat(step.fields()).hasSize(1);
        assertThat(step.fields().get(0).name()).isEqualTo("phone");
    }

    @Test
    void awaitResponseCarriesTimeoutAndStrategy() {
        var step = new ProvisioningStep.AwaitResponse(
                "Waiting...", Duration.ofMinutes(2), PollStrategy.POLL);
        assertThat(step.timeout()).isEqualTo(Duration.ofMinutes(2));
        assertThat(step.strategy()).isEqualTo(PollStrategy.POLL);
    }

    @Test
    void completeCarriesConnectionData() {
        var data = Map.<String, Object>of("deviceId", "dev-123", "key", "abc");
        var step = new ProvisioningStep.Complete(data);
        assertThat(step.connectionData()).containsEntry("deviceId", "dev-123");
    }

    @Test
    void customStepCarriesTypeAndSchema() {
        var schema = Map.<String, Object>of("type", "object");
        var data = Map.<String, Object>of("code", "123456");
        var step = new ProvisioningStep.CustomStep("sms_verify", schema, data);
        assertThat(step.type()).isEqualTo("sms_verify");
        assertThat(step.schema()).containsEntry("type", "object");
        assertThat(step.data()).containsEntry("code", "123456");
    }

    @Test
    void exhaustiveSwitchCoversKnownTypes() {
        ProvisioningStep step = new ProvisioningStep.DisplayChallenge(
                "test", "uri", ChallengeFormat.QR_CODE);
        String result = switch (step) {
            case ProvisioningStep.DisplayChallenge dc -> "display:" + dc.label();
            case ProvisioningStep.CollectInput ci -> "collect:" + ci.label();
            case ProvisioningStep.AwaitResponse ar -> "await:" + ar.label();
            case ProvisioningStep.Complete c -> "complete";
            case ProvisioningStep.CustomStep cs -> "custom:" + cs.type();
        };
        assertThat(result).isEqualTo("display:test");
    }

    @Test
    void provisioningFlowExceptionCarriesProviderAndFlowId() {
        var ex = new ProvisioningFlowException("signal", "flow-1", "Link rejected");
        assertThat(ex.provider()).isEqualTo("signal");
        assertThat(ex.flowId()).isEqualTo("flow-1");
        assertThat(ex.getMessage()).isEqualTo("Link rejected");
        assertThat(ex).isInstanceOf(RuntimeException.class);
    }

    @Test
    void provisioningFlowExceptionWithCause() {
        var cause = new RuntimeException("timeout");
        var ex = new ProvisioningFlowException("signal", "flow-1", "Failed", cause);
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void authenticationMethodTypeIncludesProvisioning() {
        assertThat(AuthenticationMethodType.PROVISIONING).isNotNull();
        assertThat(AuthenticationMethodType.values()).contains(
                AuthenticationMethodType.PROVISIONING);
    }
}
