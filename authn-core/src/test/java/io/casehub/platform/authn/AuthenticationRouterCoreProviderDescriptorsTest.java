package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.AuthenticationProvider;
import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.AuthenticationResult;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.authn.ChallengeResponse;
import io.casehub.platform.api.authn.ChallengeStore;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationRouterCoreProviderDescriptorsTest {

    @Test
    void providerDescriptorsReturnsDescriptorsFromAllProviders() {
        var google = stubProvider("google",
                new AuthenticationProviderDescriptor("google", "Google",
                        AuthenticationMethodType.OAUTH, Set.of("openid", "email", "profile")));
        var webauthn = stubProvider("webauthn",
                new AuthenticationProviderDescriptor("webauthn", "Passkey",
                        AuthenticationMethodType.WEBAUTHN, Set.of()));

        var router = new AuthenticationRouterCore(
                List.of(google, webauthn), noOpChallengeStore(), noOpEventListener());

        var descriptors = router.providerDescriptors();

        assertThat(descriptors).hasSize(2);
        assertThat(descriptors).extracting(AuthenticationProviderDescriptor::providerId)
                .containsExactlyInAnyOrder("google", "webauthn");
        assertThat(descriptors).extracting(AuthenticationProviderDescriptor::displayName)
                .containsExactlyInAnyOrder("Google", "Passkey");
    }

    @Test
    void providerDescriptorsEmptyWhenNoProviders() {
        var router = new AuthenticationRouterCore(
                List.of(), noOpChallengeStore(), noOpEventListener());

        assertThat(router.providerDescriptors()).isEmpty();
    }

    private static AuthenticationProvider stubProvider(String method,
                                                        AuthenticationProviderDescriptor descriptor) {
        return new AuthenticationProvider() {
            @Override public String method() { return method; }
            @Override public ChallengeResponse initiate(AuthenticationContext ctx) { return null; }
            @Override public AuthenticationResult verify(ChallengeRecord challenge, Map<String, Object> data) { return null; }
            @Override public AuthenticationProviderDescriptor descriptor() { return descriptor; }
        };
    }

    private static ChallengeStore noOpChallengeStore() {
        return new ChallengeStore() {
            @Override public void store(ChallengeRecord record) {}
            @Override public Optional<ChallengeRecord> consume(String id) { return Optional.empty(); }
        };
    }

    private static AuthenticationEventListener noOpEventListener() {
        return new AuthenticationEventListener() {};
    }
}
