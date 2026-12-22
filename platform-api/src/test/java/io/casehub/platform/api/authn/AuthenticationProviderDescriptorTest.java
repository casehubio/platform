package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationProviderDescriptorTest {

    @Test
    void recordFieldsAccessible() {
        var descriptor = new AuthenticationProviderDescriptor(
                "google", "Google", AuthenticationMethodType.OAUTH,
                Set.of("openid", "email", "profile"));

        assertThat(descriptor.providerId()).isEqualTo("google");
        assertThat(descriptor.displayName()).isEqualTo("Google");
        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.OAUTH);
        assertThat(descriptor.defaultScopes()).containsExactlyInAnyOrder("openid", "email", "profile");
    }

    @Test
    void webauthnDescriptorHasEmptyScopes() {
        var descriptor = new AuthenticationProviderDescriptor(
                "webauthn", "Passkey", AuthenticationMethodType.WEBAUTHN, Set.of());

        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.WEBAUTHN);
        assertThat(descriptor.defaultScopes()).isEmpty();
    }

    @Test
    void tokenDescriptorCarriesConsoleMetadata() {
        var descriptor = new AuthenticationProviderDescriptor(
                "telegram", "Telegram", AuthenticationMethodType.TOKEN, Set.of(),
                "https://t.me/BotFather", "BotFather", "Create a bot",
                "messaging", null, null);

        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.TOKEN);
        assertThat(descriptor.consoleUrl()).isEqualTo("https://t.me/BotFather");
        assertThat(descriptor.consoleLabel()).isEqualTo("BotFather");
        assertThat(descriptor.instructions()).isEqualTo("Create a bot");
        assertThat(descriptor.category()).isEqualTo("messaging");
        assertThat(descriptor.defaultScopes()).isEmpty();
    }

    @Test
    void convenienceConstructorDefaultsConsoleFieldsToNull() {
        var descriptor = new AuthenticationProviderDescriptor(
                "google", "Google", AuthenticationMethodType.OAUTH, Set.of("openid"));

        assertThat(descriptor.consoleUrl()).isNull();
        assertThat(descriptor.consoleLabel()).isNull();
        assertThat(descriptor.instructions()).isNull();
        assertThat(descriptor.category()).isNull();
        assertThat(descriptor.iconUrl()).isNull();
    }

    @Test
    void categoryConvenienceConstructorSetsCategory() {
        var descriptor = new AuthenticationProviderDescriptor(
                "slack", "Slack", AuthenticationMethodType.OAUTH, Set.of("identity.basic"),
                "messaging");

        assertThat(descriptor.category()).isEqualTo("messaging");
        assertThat(descriptor.iconUrl()).isNull();
        assertThat(descriptor.consoleUrl()).isNull();
        assertThat(descriptor.consoleLabel()).isNull();
        assertThat(descriptor.instructions()).isNull();
    }

    @Test
    void fullConstructorCarriesIconUrl() {
        var descriptor = new AuthenticationProviderDescriptor(
                "slack", "Slack", AuthenticationMethodType.OAUTH, Set.of("identity.basic"),
                null, null, null, "messaging", "icons/slack.svg", null);

        assertThat(descriptor.iconUrl()).isEqualTo("icons/slack.svg");
        assertThat(descriptor.category()).isEqualTo("messaging");
    }

    @Test
    void credentialSchemaCarriesFields() {
        var schema = java.util.List.of(
                new CredentialField("account-sid", "Account SID", "text", true),
                new CredentialField("auth-token", "Auth Token", "secret", true));
        var descriptor = new AuthenticationProviderDescriptor(
                "twilio", "Twilio", AuthenticationMethodType.TOKEN, Set.of(),
                "https://console.twilio.com/", "Twilio Console",
                "Copy your Account SID and Auth Token",
                "mobile", null, schema);

        assertThat(descriptor.credentialSchema()).hasSize(2);
        assertThat(descriptor.credentialSchema().get(0).name()).isEqualTo("account-sid");
        assertThat(descriptor.credentialSchema().get(0).label()).isEqualTo("Account SID");
        assertThat(descriptor.credentialSchema().get(0).type()).isEqualTo("text");
        assertThat(descriptor.credentialSchema().get(0).required()).isTrue();
        assertThat(descriptor.credentialSchema().get(1).name()).isEqualTo("auth-token");
        assertThat(descriptor.credentialSchema().get(1).type()).isEqualTo("secret");
    }

    @Test
    void convenienceConstructorDefaultsCredentialSchemaToEmpty() {
        var descriptor = new AuthenticationProviderDescriptor(
                "google", "Google", AuthenticationMethodType.OAUTH, Set.of("openid"));

        assertThat(descriptor.credentialSchema()).isEmpty();
    }

    @Test
    void nullCredentialSchemaNormalisedToEmptyList() {
        var descriptor = new AuthenticationProviderDescriptor(
                "test", "Test", AuthenticationMethodType.TOKEN, Set.of(),
                null, null, null, null, null, null);

        assertThat(descriptor.credentialSchema()).isEmpty();
    }


    @Test
    void defaultDescriptorOnAuthenticationProvider() {
        AuthenticationProvider provider = new AuthenticationProvider() {
            @Override public String method() { return "test-method"; }
            @Override public ChallengeResponse initiate(AuthenticationContext ctx) { return null; }
            @Override public AuthenticationResult verify(ChallengeRecord challenge, Map<String, Object> data) { return null; }
        };

        var descriptor = provider.descriptor();

        assertThat(descriptor.providerId()).isEqualTo("test-method");
        assertThat(descriptor.displayName()).isEqualTo("test-method");
        assertThat(descriptor.type()).isEqualTo(AuthenticationMethodType.OAUTH);
        assertThat(descriptor.defaultScopes()).isEmpty();
    }

    @Test
    void defaultProviderDescriptorsOnRouterReturnsEmptyList() {
        AuthenticationRouter router = new AuthenticationRouter() {
            @Override public ChallengeResponse initiate(AuthenticationContext ctx) { return null; }
            @Override public AuthenticationResult verify(String method, String challengeId, Map<String, Object> data) { return null; }
            @Override public Set<String> availableMethods() { return Set.of(); }
        };

        assertThat(router.providerDescriptors()).isEmpty();
    }
}
