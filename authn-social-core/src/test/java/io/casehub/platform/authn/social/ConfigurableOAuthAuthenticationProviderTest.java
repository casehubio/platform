package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.identity.PrincipalId;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.IdentityMapping;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.ProviderDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfigurableOAuthAuthenticationProviderTest {

    private static final String TENANT = "tenant-1";
    private static final String ORIGIN = "https://example.com";

    private OAuthTestFixtures.InMemOAuthTokenStore tokenStore;
    private OAuthTestFixtures.InMemIdentityBindingStore bindingStore;
    private OAuthTestFixtures.StubOAuthHttpClient httpClient;
    private OAuthTestFixtures.StubUserResolver userResolver;

    @BeforeEach
    void setUp() {
        tokenStore = new OAuthTestFixtures.InMemOAuthTokenStore();
        bindingStore = new OAuthTestFixtures.InMemIdentityBindingStore();
        httpClient = new OAuthTestFixtures.StubOAuthHttpClient();
        userResolver = new OAuthTestFixtures.StubUserResolver();
    }

    private ConfigurableOAuthAuthenticationProvider createProvider(ProviderDefinition definition) {
        return new ConfigurableOAuthAuthenticationProvider(
                definition, httpClient, tokenStore, bindingStore, userResolver,
                OAuthTestFixtures.NO_OP_LISTENER);
    }

    @Test
    void methodReturnsDefined() {
        var provider = createProvider(slackDefinition());
        assertThat(provider.method()).isEqualTo("slack");
    }

    @Test
    void descriptorReturnsDefinedMetadata() {
        var provider = createProvider(slackDefinition());
        var descriptor = provider.descriptor();

        assertThat(descriptor.providerId()).isEqualTo("slack");
        assertThat(descriptor.displayName()).isEqualTo("Slack");
        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.OAUTH);
        assertThat(descriptor.defaultScopes()).containsExactlyInAnyOrder("identity.basic", "identity.email");
    }

    @Test
    void initiateUrlUsesDefinedEndpoint() {
        var provider = createProvider(slackDefinition());
        var context = new AuthenticationContext("slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);

        assertThat(response.authorizationUrl()).contains("slack.com/oauth/v2/authorize");
        assertThat(response.authorizationUrl()).contains("client_id=slack-client-id");
    }

    @Test
    void verifyExtractsNestedIdentity() {
        var provider = createProvider(slackDefinition());
        userResolver.resolvedPrincipal = PrincipalId.human("U12345");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "xoxp-token", null, null, 0, "bearer", "identity.basic");
        httpClient.nextUserInfo = Map.of(
                "ok", true,
                "user", Map.of("id", "U12345", "name", "Jane", "email", "jane@example.com"));

        var context = new AuthenticationContext("slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "slack", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("U12345"));
        assertThat(result.method()).isEqualTo("slack");
    }

    @Test
    void verifyExtractsFlatIdentity() {
        var definition = githubDefinition();
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("12345");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "gho_token", null, null, 0, "bearer", "user:email");
        httpClient.nextUserInfo = Map.of(
                "id", 12345, "login", "octocat", "name", "The Octocat", "email", "octocat@github.com");

        var context = new AuthenticationContext("github", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "github", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("12345"));
    }

    @Test
    void verifyUsesNameFallback() {
        var definition = githubDefinition();
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("99");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "gho_token", null, null, 0, "bearer", "user");
        httpClient.nextUserInfo = Map.of("id", 99, "login", "devuser", "email", "dev@example.com");

        var context = new AuthenticationContext("github", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "github", TENANT, null, Instant.now(), response.expiresAt());

        provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(bindingStore.stored).hasSize(1);
    }

    @Test
    void verifyUsesEmailFallbackWhenPrimaryNull() {
        var definition = microsoftDefinition();
        var provider   = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("ms-123");
        httpClient.nextTokenResponse   = new OAuthTokenResponse(
                "token", null, null, 0, "bearer", "openid");
        httpClient.nextUserInfo        = Map.of(
                "id", "ms-123", "displayName", "Test User",
                "userPrincipalName", "test@outlook.com");

        var context  = new AuthenticationContext("microsoft", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "microsoft", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("ms-123"));
        assertThat(bindingStore.stored.values().iterator().next().email()).isEqualTo("test@outlook.com");
    }

    @Test
    void verifyIgnoresEmailFallbackWhenPrimaryPresent() {
        var definition = microsoftDefinition();
        var provider   = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("ms-456");
        httpClient.nextTokenResponse   = new OAuthTokenResponse(
                "token", null, null, 0, "bearer", "openid");
        httpClient.nextUserInfo        = Map.of(
                "id", "ms-456", "displayName", "Test User",
                "mail", "primary@example.com",
                "userPrincipalName", "fallback@outlook.com");

        var context  = new AuthenticationContext("microsoft", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "microsoft", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(bindingStore.stored.values().iterator().next().email()).isEqualTo("primary@example.com");
    }


    @Test
    void verifyConvertsNumericIdToString() {
        var definition = githubDefinition();
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("42");
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "token", null, null, 0, "bearer", "user");
        httpClient.nextUserInfo = Map.of("id", 42, "login", "user42", "email", "u@test.com");

        var context = new AuthenticationContext("github", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "github", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal().id()).isEqualTo("42");
        assertThat(bindingStore.stored.values().iterator().next().externalId()).isEqualTo("42");
    }

    @Test
    void verifyEnforcesEmailVerification() {
        var definition = googleDefinition();
        var provider = createProvider(definition);
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "ya29.token", null, null, 0, "bearer", "openid email");
        httpClient.nextUserInfo = Map.of(
                "sub", "google-123", "email", "user@gmail.com",
                "email_verified", false, "name", "User");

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
    void verifyThrowsWhenExternalIdMissing() {
        var provider = createProvider(slackDefinition());
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "token", null, null, 0, "bearer", "identity.basic");
        httpClient.nextUserInfo = Map.of("ok", true, "user", Map.of("name", "No ID"));

        var context = new AuthenticationContext("slack", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "slack", TENANT, null, Instant.now(), response.expiresAt());

        assertThatThrownBy(() -> provider.verify(challenge,
                Map.of("code", "code", "state", response.challengeId())))
                .isInstanceOf(OAuthException.class)
                .hasMessageContaining("user.id");
    }


    @Test
    void verify_extracts_token_from_nested_path_via_tokenMapping() {
        var tokenMapping = new TokenMapping("authed_user.access_token", null, null, null, null, null);
        var definition = new ProviderDefinition(
                "slack", "Slack",
                "slack-client-id", new StaticClientSecret("slack-client-secret"), "https://example.com/callback",
                "https://slack.com/oauth/v2/authorize",
                "https://slack.com/api/oauth.v2.access",
                "https://slack.com/api/users.identity",
                Set.of("identity.basic", "identity.email"),
                new IdentityMapping("user.id", "user.email", "user.name"),
                false, "user_scope", tokenMapping, null, null, null);
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = io.casehub.platform.api.identity.PrincipalId.human("U12345");

        httpClient.nextRawResponse = Map.of(
                "ok", true,
                "authed_user", Map.of("access_token", "xoxp-nested-token"));
        httpClient.nextUserInfo    = Map.of(
                "ok", true,
                "user", Map.of("id", "U12345", "name", "Jane", "email", "jane@example.com"));

        var context = new io.casehub.platform.api.authn.AuthenticationContext(
                "slack", "tenant-1", "https://example.com", Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new io.casehub.platform.api.authn.ChallengeRecord(
                response.challengeId(), "slack", "tenant-1", null, java.time.Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(io.casehub.platform.api.identity.PrincipalId.human("U12345"));
        assertThat(tokenStore.stored).hasSize(1);
        var token = tokenStore.stored.values().iterator().next();
        assertThat(token.accessToken()).isEqualTo("xoxp-nested-token");
    }

    @Test
    void resolveFieldHandlesDotPath() {
        var data = Map.<String, Object>of("user", Map.of("profile", Map.of("id", "deep-123")));
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveField(data, "user.profile.id"))
                .isEqualTo("deep-123");
    }

    @Test
    void resolveFieldHandlesFlatPath() {
        var data = Map.<String, Object>of("id", 42);
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveField(data, "id")).isEqualTo("42");
    }

    @Test
    void resolveFieldReturnsNullForMissingPath() {
        var data = Map.<String, Object>of("id", 42);
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveField(data, "user.id")).isNull();
    }

    @Test
    void resolveFieldHandlesArrayIndex() {
        var data = Map.<String, Object>of("emails", java.util.List.of(
                Map.of("email", "primary@test.com", "primary", true),
                Map.of("email", "secondary@test.com", "primary", false)));
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveField(data, "emails[0].email"))
                .isEqualTo("primary@test.com");
    }

    @Test
    void resolveFieldHandlesLeadingArrayIndex() {
        Object data = java.util.List.of(
                Map.of("email", "first@test.com"),
                Map.of("email", "second@test.com"));
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveRaw(data, "[1].email"))
                .isEqualTo("second@test.com");
    }

    @Test
    void resolveFieldReturnsNullForOutOfBoundsIndex() {
        var data = Map.<String, Object>of("emails", java.util.List.of(Map.of("email", "a@b.com")));
        assertThat(ConfigurableOAuthAuthenticationProvider.resolveField(data, "emails[5].email"))
                .isNull();
    }

    @Test
    void verifyFetchesEmailFromFallbackEndpoint() {
        var identityMapping = new IdentityMapping("id", "email", "name", "login", null, null,
                                                  "https://api.github.com/user/emails", "[0].email");
        var definition = new ProviderDefinition(
                "github", "GitHub",
                "github-client-id", "github-client-secret", "https://example.com/callback",
                "https://github.com/login/oauth/authorize",
                "https://github.com/login/oauth/access_token",
                "https://api.github.com/user",
                Set.of("user:email"), identityMapping, false);
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("42");

        httpClient.nextTokenResponse  = new OAuthTokenResponse("gho_token", null, null, 0, "bearer", "user:email");
        httpClient.nextUserInfo       = Map.of("id", 42, "login", "privateuser");
        httpClient.userInfoByEndpoint = Map.of(
                "https://api.github.com/user/emails",
                java.util.List.of(
                        Map.of("email", "private@example.com", "primary", true, "verified", true),
                        Map.of("email", "other@example.com", "primary", false, "verified", true)));

        var context  = new AuthenticationContext("github", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "github", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("42"));
        assertThat(bindingStore.stored.values().iterator().next().email()).isEqualTo("private@example.com");
    }

    @Test
    void verifySkipsFallbackWhenPrimaryEmailPresent() {
        var identityMapping = new IdentityMapping("id", "email", "name", "login", null, null,
                                                  "https://api.github.com/user/emails", "[0].email");
        var definition = new ProviderDefinition(
                "github", "GitHub",
                "github-client-id", "github-client-secret", "https://example.com/callback",
                "https://github.com/login/oauth/authorize",
                "https://github.com/login/oauth/access_token",
                "https://api.github.com/user",
                Set.of("user:email"), identityMapping, false);
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("42");

        httpClient.nextTokenResponse = new OAuthTokenResponse("gho_token", null, null, 0, "bearer", "user:email");
        httpClient.nextUserInfo      = Map.of("id", 42, "login", "publicuser", "email", "public@example.com");

        var context  = new AuthenticationContext("github", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "github", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("42"));
        assertThat(bindingStore.stored.values().iterator().next().email()).isEqualTo("public@example.com");
    }


    @Test
    void additionalAuthParamsAppearInAuthorizationUrl() {
        var definition = new ProviderDefinition(
                "apple", "Apple",
                "apple-client-id", new StaticClientSecret("apple-secret"), "https://example.com/callback",
                "https://appleid.apple.com/auth/authorize",
                "https://appleid.apple.com/auth/token",
                null,
                Set.of("openid", "email"),
                new IdentityMapping("sub", "email", null, null, null, null, null, null),
                false, "scope", null, null, null,
                Map.of("response_mode", "form_post"));
        var provider = createProvider(definition);

        var context  = new AuthenticationContext("apple", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);

        assertThat(response.authorizationUrl()).contains("response_mode=form_post");
    }

    @Test
    void extractsIdentityFromIdTokenWhenNoIdentityEndpoint() {
        var definition = new ProviderDefinition(
                "apple", "Apple",
                "apple-client-id", new StaticClientSecret("apple-secret"), "https://example.com/callback",
                "https://appleid.apple.com/auth/authorize",
                "https://appleid.apple.com/auth/token",
                null,
                Set.of("openid", "email"),
                new IdentityMapping("sub", "email", null, null, null, "email_verified", null, null),
                false, "scope", null, null, null, null);
        var provider = createProvider(definition);
        userResolver.resolvedPrincipal = PrincipalId.human("apple-sub-123");

        String idToken = fakeIdToken(Map.of(
                "sub", "apple-sub-123",
                "email", "user@icloud.com",
                "email_verified", true));
        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "access-token", null, idToken, 3600, "Bearer", "openid email");

        var context  = new AuthenticationContext("apple", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "apple", TENANT, null, Instant.now(), response.expiresAt());

        var result = provider.verify(challenge, Map.of("code", "code", "state", response.challengeId()));

        assertThat(result.principal()).isEqualTo(PrincipalId.human("apple-sub-123"));
        assertThat(bindingStore.stored.values().iterator().next().email()).isEqualTo("user@icloud.com");
    }

    @Test
    void throwsWhenNoIdentityEndpointAndNoIdToken() {
        var definition = new ProviderDefinition(
                "apple", "Apple",
                "apple-client-id", new StaticClientSecret("apple-secret"), "https://example.com/callback",
                "https://appleid.apple.com/auth/authorize",
                "https://appleid.apple.com/auth/token",
                null,
                Set.of("openid", "email"),
                new IdentityMapping("sub", "email", null, null, null, null, null, null),
                false, "scope", null, null, null, null);
        var provider = createProvider(definition);

        httpClient.nextTokenResponse = new OAuthTokenResponse(
                "access-token", null, null, 3600, "Bearer", "openid email");

        var context  = new AuthenticationContext("apple", TENANT, ORIGIN, Optional.empty(), Map.of());
        var response = (OAuthChallengeResponse) provider.initiate(context);
        var challenge = new ChallengeRecord(
                response.challengeId(), "apple", TENANT, null, Instant.now(), response.expiresAt());

        assertThatThrownBy(() -> provider.verify(challenge, Map.of("code", "code", "state", response.challengeId())))
                .isInstanceOf(OAuthException.class)
                .hasMessageContaining("ID token");
    }

    private static String fakeIdToken(Map<String, Object> claims) {
        try {
            String header = java.util.Base64.getUrlEncoder().withoutPadding()
                                            .encodeToString("{\"alg\":\"RS256\"}".getBytes());
            String payload = java.util.Base64.getUrlEncoder().withoutPadding()
                                             .encodeToString(new com.fasterxml.jackson.databind.ObjectMapper()
                                                                     .writeValueAsBytes(claims));
            return header + "." + payload + ".fake-signature";
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static ProviderDefinition slackDefinition() {
        return new ProviderDefinition(
                "slack", "Slack",
                "slack-client-id", "slack-client-secret", "https://example.com/callback",
                "https://slack.com/oauth/v2/authorize",
                "https://slack.com/api/oauth.v2.access",
                "https://slack.com/api/users.identity",
                Set.of("identity.basic", "identity.email"),
                new IdentityMapping("user.id", "user.email", "user.name"),
                false);
    }

    private static ProviderDefinition githubDefinition() {
        return new ProviderDefinition(
                "github", "GitHub",
                "github-client-id", "github-client-secret", "https://example.com/callback",
                "https://github.com/login/oauth/authorize",
                "https://github.com/login/oauth/access_token",
                "https://api.github.com/user",
                Set.of("user:email"),
                new IdentityMapping("id", "email", "name", "login", null),
                false);
    }

    private static ProviderDefinition googleDefinition() {
        return new ProviderDefinition(
                "google", "Google",
                "google-client-id", "google-client-secret", "https://example.com/callback",
                "https://accounts.google.com/o/oauth2/v2/auth",
                "https://oauth2.googleapis.com/token",
                "https://openidconnect.googleapis.com/v1/userinfo",
                Set.of("openid", "email", "profile"),
                new IdentityMapping("sub", "email", "name", null, "email_verified"),
                true);
    }

    private static ProviderDefinition microsoftDefinition() {
        return new ProviderDefinition(
                "microsoft", "Microsoft",
                "ms-client-id", "ms-client-secret", "https://example.com/callback",
                "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
                "https://login.microsoftonline.com/common/oauth2/v2.0/token",
                "https://graph.microsoft.com/v1.0/me",
                Set.of("openid", "profile", "email"),
                new IdentityMapping("id", "mail", "displayName", null, "userPrincipalName", null, null, null),
                false);
    }

}
