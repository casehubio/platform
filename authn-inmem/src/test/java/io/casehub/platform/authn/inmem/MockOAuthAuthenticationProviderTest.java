package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.identity.PrincipalId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MockOAuthAuthenticationProviderTest {

    private static final String TENANT = "tenant-1";
    private static final String ORIGIN = "https://example.com";

    private final MockOAuthAuthenticationProvider provider = new MockOAuthAuthenticationProvider(
            "mock-slack", "Slack (Mock)", "https://app/callback",
            new MockOAuthAuthenticationProvider.MockIdentity("mock-1", "dev@localhost", "Dev User", true),
            Set.of("identity.basic"));

    @Test
    void method_returns_configured_name() {
        assertThat(provider.method()).isEqualTo("mock-slack");
    }

    @Test
    void descriptor_returns_oauth_type() {
        var descriptor = provider.descriptor();
        assertThat(descriptor.providerId()).isEqualTo("mock-slack");
        assertThat(descriptor.displayName()).isEqualTo("Slack (Mock)");
        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.OAUTH);
        assertThat(descriptor.defaultScopes()).containsExactly("identity.basic");
    }

    @Test
    void initiate_returns_callback_url_with_embedded_code() {
        var context = new AuthenticationContext("mock-slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = provider.initiate(context);

        assertThat(response).isInstanceOf(MockOAuthAuthenticationProvider.MockChallengeResponse.class);
        var mockResponse = (MockOAuthAuthenticationProvider.MockChallengeResponse) response;
        assertThat(mockResponse.authorizationUrl()).startsWith("https://app/callback?code=mock-");
        assertThat(mockResponse.authorizationUrl()).contains("&state=");
        assertThat(response.challengeId()).isNotBlank();
        assertThat(response.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void verify_accepts_mock_code_and_returns_identity() {
        var context = new AuthenticationContext("mock-slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var challenge = provider.initiate(context);

        var result = provider.verify(
                new ChallengeRecord(challenge.challengeId(), "mock-slack", TENANT,
                        null, Instant.now(), challenge.expiresAt()),
                Map.of("code", "mock-any-code"));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("mock-1"));
        assertThat(result.method()).isEqualTo("mock-slack");
        assertThat(result.metadata()).containsEntry("externalId", "mock-1");
        assertThat(result.metadata()).containsEntry("mock", true);
    }
}
