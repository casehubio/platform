package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.AuthenticationProvider;
import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.AuthenticationResult;
import io.casehub.platform.api.authn.ChallengeRecord;
import io.casehub.platform.api.authn.ChallengeResponse;
import io.casehub.platform.api.identity.PrincipalId;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MockOAuthAuthenticationProvider implements AuthenticationProvider {

    private final String method;
    private final String displayName;
    private final String redirectUri;
    private final MockIdentity mockIdentity;
    private final Set<String> scopes;
    private final ConcurrentHashMap<String, String> pendingStates = new ConcurrentHashMap<>();

    public record MockIdentity(String externalId, String email, String name, boolean emailVerified) {}

    public MockOAuthAuthenticationProvider(String method, String displayName,
                                            String redirectUri, MockIdentity mockIdentity,
                                            Set<String> scopes) {
        this.method = method;
        this.displayName = displayName;
        this.redirectUri = redirectUri;
        this.mockIdentity = mockIdentity;
        this.scopes = scopes;
    }

    @Override
    public String method() {
        return method;
    }

    @Override
    public AuthenticationProviderDescriptor descriptor() {
        return new AuthenticationProviderDescriptor(method, displayName,
                AuthenticationMethodType.OAUTH, scopes);
    }

    @Override
    public ChallengeResponse initiate(AuthenticationContext context) {
        String state = UUID.randomUUID().toString();
        String code = "mock-" + UUID.randomUUID();
        pendingStates.put(state, context.tenancyId());
        Instant expiresAt = Instant.now().plusSeconds(600);
        String url = redirectUri + "?code=" + code + "&state=" + state;
        return new MockChallengeResponse(state, expiresAt, url);
    }

    @Override
    public AuthenticationResult verify(ChallengeRecord challenge, Map<String, Object> data) {
        pendingStates.remove(challenge.challengeId());
        return new AuthenticationResult(
                PrincipalId.human(mockIdentity.externalId()),
                challenge.tenancyId(),
                Set.of(), method,
                Map.of("externalId", mockIdentity.externalId(),
                        "firstLogin", true,
                        "mock", true));
    }

    public record MockChallengeResponse(String challengeId, Instant expiresAt,
                                         String authorizationUrl) implements ChallengeResponse {}
}
