package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.identity.PrincipalId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlackAuthenticationProviderTest {

    private static final String TENANT = "tenant-1";
    private static final String ORIGIN = "https://example.com";

    private OAuthTestFixtures.InMemOAuthTokenStore tokenStore;
    private OAuthTestFixtures.InMemIdentityBindingStore bindingStore;
    private OAuthTestFixtures.StubOAuthHttpClient httpClient;
    private OAuthTestFixtures.StubUserResolver userResolver;
    private SlackAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        tokenStore = new OAuthTestFixtures.InMemOAuthTokenStore();
        bindingStore = new OAuthTestFixtures.InMemIdentityBindingStore();
        httpClient = new OAuthTestFixtures.StubOAuthHttpClient();
        userResolver = new OAuthTestFixtures.StubUserResolver();

        var config = new SlackAuthenticationProvider.SlackConfig(
                "slack-client-id", "slack-client-secret",
                "https://example.com/callback");
        provider = new SlackAuthenticationProvider(config, httpClient, tokenStore, bindingStore, userResolver, OAuthTestFixtures.NO_OP_LISTENER);
    }

    @Test
    void methodReturnsSlack() {
        assertThat(provider.method()).isEqualTo("slack");
    }

    @Test
    void descriptorReturnsSlackMetadata() {
        var descriptor = provider.descriptor();

        assertThat(descriptor.providerId()).isEqualTo("slack");
        assertThat(descriptor.displayName()).isEqualTo("Slack");
        assertThat(descriptor.defaultScopes()).containsExactlyInAnyOrder("identity.basic", "identity.email");
    }

    @Test
    void initiateUrlPointsToSlack() {
        var context = new AuthenticationContext(
                "slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);

        assertThat(response.authorizationUrl()).contains("slack.com/oauth/v2/authorize");
        assertThat(response.authorizationUrl()).contains("client_id=slack-client-id");
    }

    @Test
    void verifyExtractsIdentityFromSlackApi() {
        userResolver.resolvedPrincipal = PrincipalId.human("U12345");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "xoxp-access-token", null, null, 0, "bearer", "identity.basic,identity.email");
        httpClient.nextUserInfo = Map.of(
                "ok", true,
                "user", Map.of(
                        "id", "U12345",
                        "name", "Jane Doe",
                        "email", "jane@example.com"));

        var context = new AuthenticationContext(
                "slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "slack", TENANT,
                null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of(
                "code", "slack-code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("U12345"));
        assertThat(result.method()).isEqualTo("slack");
    }

    @Test
    void verifyStoresIdentityBinding() {
        userResolver.resolvedPrincipal = PrincipalId.human("U99999");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "xoxp-token", null, null, 0, "bearer", "identity.basic");
        httpClient.nextUserInfo = Map.of(
                "ok", true,
                "user", Map.of(
                        "id", "U99999",
                        "name", "Bot User",
                        "email", "bot@slack.com"));

        var context = new AuthenticationContext(
                "slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "slack", TENANT,
                null, Instant.now(), response.expiresAt());

        provider.verify(challenge, Map.of(
                "code", "code", "state", response.challengeId()));

        assertThat(bindingStore.stored).hasSize(1);
        assertThat(bindingStore.stored.values().iterator().next().externalId()).isEqualTo("U99999");
    }

    @Test
    void verifyThrowsWhenUserFieldMissing() {
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "xoxp-token", null, null, 0, "bearer", "identity.basic");
        httpClient.nextUserInfo = Map.of("ok", true);

        var context = new AuthenticationContext(
                "slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "slack", TENANT,
                null, Instant.now(), response.expiresAt());

        assertThatThrownBy(() -> provider.verify(challenge, Map.of(
                "code", "code", "state", response.challengeId())))
                .isInstanceOf(OAuthException.class)
                .hasMessageContaining("user");
    }
}
