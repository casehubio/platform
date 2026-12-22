package io.casehub.platform.authn.social;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthProviderDefinitionLoaderTest {

    @Test
    void discoversBuiltInProviders() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).extracting(OAuthProviderDefinitionLoader.ProviderDescriptor::method)
                .containsExactlyInAnyOrder("google", "github", "slack", "discord", "linkedin", "microsoft", "apple");
    }

    @Test
    void allOAuthProvidersHaveRequiredFields() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.method()).as("method for %s", d.displayName()).isNotBlank();
            assertThat(d.displayName()).as("displayName for %s", d.method()).isNotBlank();
        });
    }

    @Test
    void allOAuthProvidersHaveValidEndpoints() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.authorizationEndpoint()).as("authorizationEndpoint for %s", d.method())
                                                 .isNotBlank().startsWith("https://");
            assertThat(d.tokenEndpoint()).as("tokenEndpoint for %s", d.method())
                                         .isNotBlank().startsWith("https://");
            if (d.identityEndpoint() != null) {
                assertThat(d.identityEndpoint()).as("identityEndpoint for %s", d.method())
                                                .isNotBlank().startsWith("https://");
            }
        });
    }

    @Test
    void allOAuthProvidersHaveIdentityMapping() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.identity()).as("identity for %s", d.method()).isNotNull();
            assertThat(d.identity().externalId()).as("identity.externalId for %s", d.method()).isNotBlank();
            assertThat(d.identity().email()).as("identity.email for %s", d.method()).isNotBlank();
            if (d.identity().name() != null) {
                assertThat(d.identity().name()).as("identity.name for %s", d.method()).isNotBlank();
            }
        });
    }

    @Test
    void allOAuthProvidersHaveScopes() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.scopes()).as("scopes for %s", d.method()).isNotEmpty();
        });
    }

    @Test
    void allOAuthProvidersHaveCategory() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        assertThat(descriptors).allSatisfy(d -> {
            assertThat(d.category()).as("category for %s", d.method()).isNotBlank();
        });
    }


    @Test
    void googleDefinitionHasCorrectEndpoints() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var google = descriptors.stream().filter(d -> "google".equals(d.method())).findFirst().orElseThrow();

        assertThat(google.displayName()).isEqualTo("Google");
        assertThat(google.authorizationEndpoint()).contains("accounts.google.com");
        assertThat(google.tokenEndpoint()).contains("googleapis.com");
        assertThat(google.identityEndpoint()).contains("openidconnect.googleapis.com");
        assertThat(google.scopes()).containsExactlyInAnyOrder("openid", "email", "profile");
        assertThat(google.requireVerifiedEmail()).isTrue();
        assertThat(google.identity().externalId()).isEqualTo("sub");
        assertThat(google.identity().emailVerified()).isEqualTo("email_verified");
    }

    @Test
    void slackDefinitionHasNestedIdentityPaths() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var slack = descriptors.stream().filter(d -> "slack".equals(d.method())).findFirst().orElseThrow();

        assertThat(slack.identity().externalId()).isEqualTo("user.id");
        assertThat(slack.identity().email()).isEqualTo("user.email");
        assertThat(slack.identity().name()).isEqualTo("user.name");
        assertThat(slack.scopeParameterName()).isEqualTo("user_scope");
    }

    @Test
    void githubDefinitionHasNameFallback() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var github = descriptors.stream().filter(d -> "github".equals(d.method())).findFirst().orElseThrow();

        assertThat(github.identity().nameFallback()).isEqualTo("login");
    }

    @Test
    void linkedinDefinitionHasCorrectEndpoints() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var linkedin = descriptors.stream().filter(d -> "linkedin".equals(d.method())).findFirst().orElseThrow();

        assertThat(linkedin.displayName()).isEqualTo("LinkedIn");
        assertThat(linkedin.authorizationEndpoint()).contains("linkedin.com");
        assertThat(linkedin.tokenEndpoint()).contains("linkedin.com");
        assertThat(linkedin.identityEndpoint()).contains("linkedin.com");
        assertThat(linkedin.scopes()).containsExactlyInAnyOrder("openid", "profile", "email");
        assertThat(linkedin.identity().externalId()).isEqualTo("sub");
        assertThat(linkedin.identity().email()).isEqualTo("email");
        assertThat(linkedin.identity().name()).isEqualTo("name");
        assertThat(linkedin.category()).isEqualTo("general");
    }

    @Test
    void microsoftDefinitionHasCorrectEndpoints() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var microsoft = descriptors.stream().filter(d -> "microsoft".equals(d.method())).findFirst().orElseThrow();

        assertThat(microsoft.displayName()).isEqualTo("Microsoft");
        assertThat(microsoft.authorizationEndpoint()).contains("login.microsoftonline.com");
        assertThat(microsoft.tokenEndpoint()).contains("login.microsoftonline.com");
        assertThat(microsoft.identityEndpoint()).contains("graph.microsoft.com");
        assertThat(microsoft.scopes()).contains("openid", "User.Read");
        assertThat(microsoft.identity().externalId()).isEqualTo("id");
        assertThat(microsoft.identity().email()).isEqualTo("mail");
        assertThat(microsoft.identity().name()).isEqualTo("displayName");
        assertThat(microsoft.identity().nameFallback()).isEqualTo("userPrincipalName");
        assertThat(microsoft.category()).isEqualTo("general");
    }

    @Test
    void microsoftDefinitionHasEmailFallback() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var microsoft = descriptors.stream().filter(d -> "microsoft".equals(d.method())).findFirst().orElseThrow();

        assertThat(microsoft.identity().emailFallback()).isEqualTo("userPrincipalName");
    }


    @Test
    void mergeProducesCompleteDefinition() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "test", "Test Provider",
                "https://test.com/authorize", "https://test.com/token",
                "https://test.com/userinfo", Set.of("profile"),
                new OAuthProviderDefinitionLoader.IdentityDescriptor("id", "email", "name", null, null, null, null, null),
                false, null, null, null, null, null, null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                "client-123", "secret-456", "https://app.com/callback");

        assertThat(definition.method()).isEqualTo("test");
        assertThat(definition.clientId()).isEqualTo("client-123");
        assertThat(definition.clientSecret()).isEqualTo("secret-456");
        assertThat(definition.redirectUri()).isEqualTo("https://app.com/callback");
        assertThat(definition.authorizationEndpoint()).isEqualTo("https://test.com/authorize");
        assertThat(definition.identityMapping().externalId()).isEqualTo("id");
    }

    @Test
    void mergeUsesDescriptorScopesWhenConfigScopesNull() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "test", "Test", "https://test.com/auth", "https://test.com/token",
                "https://test.com/userinfo", Set.of("openid", "email"),
                null, false, null, null, null, null, null, null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                "id", "secret", "https://app.com/cb", null);

        assertThat(definition.scopes()).containsExactlyInAnyOrder("openid", "email");
    }

    @Test
    void mergeUsesConfigScopesWhenProvided() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "test", "Test", "https://test.com/auth", "https://test.com/token",
                "https://test.com/userinfo", Set.of("openid", "email"),
                null, false, null, null, null, null, null, null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                "id", "secret", "https://app.com/cb", Set.of("openid", "email", "drive"));

        assertThat(definition.scopes()).containsExactlyInAnyOrder("openid", "email", "drive");
    }

    @Test
    void mergeIgnoresEmptyConfigScopes() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "test", "Test", "https://test.com/auth", "https://test.com/token",
                "https://test.com/userinfo", Set.of("profile"),
                null, false, null, null, null, null, null, null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                "id", "secret", "https://app.com/cb", Set.of());

        assertThat(definition.scopes()).containsExactly("profile");
    }

    @Test
    void slackDefinitionHasMessagingCategory() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var slack = descriptors.stream().filter(d -> "slack".equals(d.method())).findFirst().orElseThrow();

        assertThat(slack.category()).isEqualTo("messaging");
    }

    @Test
    void mergePropagatesCategory() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "test", "Test", "https://test.com/auth", "https://test.com/token",
                "https://test.com/userinfo", Set.of("profile"),
                null, false, null, null, null, null, "development", null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                                                             "id", "secret", "https://app.com/cb");

        assertThat(definition.category()).isEqualTo("development");
    }

    @Test
    void microsoftDescriptorIncludesClientCredentials() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        var microsoft = descriptors.stream()
                                   .filter(d -> "microsoft".equals(d.method()))
                                   .findFirst()
                                   .orElseThrow();

        assertThat(microsoft.grantTypes()).contains("client_credentials");
        assertThat(microsoft.clientCredentials()).isNotNull();
        assertThat(microsoft.clientCredentials().tokenEndpoint()).contains("${tenantId}");
        assertThat(microsoft.clientCredentials().defaultScopes()).isNotEmpty();
    }

    @Test
    void githubDescriptorHasNoClientCredentials() {
        var descriptors = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());

        var github = descriptors.stream()
                                .filter(d -> "github".equals(d.method()))
                                .findFirst()
                                .orElseThrow();

        assertThat(github.clientCredentials()).isNull();
    }

    @Test
    void mergeWithJwtDescriptorBuildsJwtStrategy() {
        var jwtDesc = new JwtClientSecret.JwtClientSecretDescriptor(
                "jwt", "ES256", "TEAM1", "KEY1", "https://appleid.apple.com", null);
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "apple", "Apple",
                "https://appleid.apple.com/auth/authorize",
                "https://appleid.apple.com/auth/token",
                "https://appleid.apple.com/auth/userinfo",
                Set.of("openid"),
                new OAuthProviderDefinitionLoader.IdentityDescriptor("sub", "email", "name", null, null, null, null, null),
                null, null, null, null, null, null, null, null, null, jwtDesc, null);

        var pem = generateTestPkcs8Pem();

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                                                             "apple-client-id", "unused", "https://example.com/callback",
                                                             null, pem, null, null);

        String secret = definition.clientSecret();
        assertThat(secret).contains(".");
        assertThat(secret.split("\\.")).hasSize(3);
    }

    @Test
    void mergeWithoutJwtDescriptorUsesStaticSecret() {
        var descriptor = new OAuthProviderDefinitionLoader.ProviderDescriptor(
                "github", "GitHub",
                "https://github.com/login/oauth/authorize",
                "https://github.com/login/oauth/access_token",
                "https://api.github.com/user",
                Set.of("user:email"),
                new OAuthProviderDefinitionLoader.IdentityDescriptor("id", "email", "name", "login", null, null, null, null),
                null, null, null, null, null, null, null, null, null, null, null);

        var definition = OAuthProviderDefinitionLoader.merge(descriptor,
                                                             "gh-id", "gh-secret", "https://example.com/callback",
                                                             null, null, null, null);

        assertThat(definition.clientSecret()).isEqualTo("gh-secret");
    }

    private static String generateTestPkcs8Pem() {
        try {
            var gen = java.security.KeyPairGenerator.getInstance("EC");
            gen.initialize(new java.security.spec.ECGenParameterSpec("secp256r1"));
            var kp = gen.generateKeyPair();
            return "-----BEGIN PRIVATE KEY-----\n"
                   + java.util.Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(
                    kp.getPrivate().getEncoded())
                   + "\n-----END PRIVATE KEY-----";
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
