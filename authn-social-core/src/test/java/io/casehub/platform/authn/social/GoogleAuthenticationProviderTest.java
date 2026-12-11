package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.identity.PrincipalId;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.IdentityMapping;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.ProviderDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleAuthenticationProviderTest {

    private static final String TENANT = "tenant-1";
    private static final String ORIGIN = "https://example.com";

    private OAuthTestFixtures.InMemOAuthTokenStore tokenStore;
    private OAuthTestFixtures.InMemIdentityBindingStore bindingStore;
    private OAuthTestFixtures.StubOAuthHttpClient httpClient;
    private OAuthTestFixtures.StubUserResolver userResolver;
    private GoogleAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        tokenStore = new OAuthTestFixtures.InMemOAuthTokenStore();
        bindingStore = new OAuthTestFixtures.InMemIdentityBindingStore();
        httpClient = new OAuthTestFixtures.StubOAuthHttpClient();
        userResolver = new OAuthTestFixtures.StubUserResolver();

        var definition = new ProviderDefinition(
                "google", "Google",
                "google-client-id", "google-client-secret", "https://example.com/callback",
                "https://accounts.google.com/o/oauth2/v2/auth",
                "https://oauth2.googleapis.com/token",
                "https://openidconnect.googleapis.com/v1/userinfo",
                Set.of("openid", "email", "profile"),
                new IdentityMapping("sub", "email", "name", null, "email_verified"),
                true);
        provider = new GoogleAuthenticationProvider(definition, httpClient, tokenStore, bindingStore, userResolver, OAuthTestFixtures.NO_OP_LISTENER);
    }

    @Test
    void verifyExtractsIdentityFromIdToken() {
        userResolver.resolvedPrincipal = PrincipalId.human("google-123");
        String idToken = fakeIdToken(Map.of(
                "sub", "google-123", "email", "user@gmail.com",
                "email_verified", true, "name", "Test User"));
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "ya29.token", null, idToken, 3600, "Bearer", "openid email profile");

        var context = new AuthenticationContext("google", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "google", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("google-123"));
    }

    @Test
    void verifyFallsBackToUserInfoWhenNoIdToken() {
        userResolver.resolvedPrincipal = PrincipalId.human("google-456");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "ya29.token", null, null, 3600, "Bearer", "openid email");
        httpClient.nextUserInfo = Map.of(
                "sub", "google-456", "email", "user@gmail.com",
                "email_verified", true, "name", "Fallback User");

        var context = new AuthenticationContext("google", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "google", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("google-456"));
    }

    @Test
    void verifyRejectsUnverifiedEmailFromIdToken() {
        String idToken = fakeIdToken(Map.of(
                "sub", "google-789", "email", "unverified@gmail.com",
                "email_verified", false, "name", "Unverified"));
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "ya29.token", null, idToken, 3600, "Bearer", "openid email");

        var context = new AuthenticationContext("google", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "google", TENANT, null, Instant.now(), response.expiresAt());

        assertThatThrownBy(() -> provider.verify(challenge,
                Map.of("code", "code", "state", response.challengeId())))
                .isInstanceOf(OAuthException.class)
                .hasMessageContaining("email not verified");
    }

    @Test
    void initiateIncludesConsentParamsWhenAdditionalScopesPresent() {
        var context = new AuthenticationContext("google", TENANT, ORIGIN, Optional.empty(),
                Map.of("additionalScopes", Set.of("drive")));
        var response = (OAuthChallengeResponse) provider.initiate(context);

        assertThat(response.authorizationUrl()).contains("access_type=offline");
        assertThat(response.authorizationUrl()).contains("prompt=consent");
    }

    @Test
    void initiateOmitsConsentParamsWithoutAdditionalScopes() {
        var context = new AuthenticationContext("google", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);

        assertThat(response.authorizationUrl()).doesNotContain("access_type");
        assertThat(response.authorizationUrl()).doesNotContain("prompt");
    }

    private static String fakeIdToken(Map<String, Object> claims) {
        try {
            String header = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString("{\"alg\":\"RS256\"}".getBytes());
            String payload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(new com.fasterxml.jackson.databind.ObjectMapper()
                            .writeValueAsBytes(claims));
            return header + "." + payload + ".fake-signature";
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
