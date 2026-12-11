package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;

import java.util.List;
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
