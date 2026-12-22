package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.AuthenticationResult;
import io.casehub.platform.api.authn.AuthenticationRouter;
import io.casehub.platform.api.authn.ChallengeResponse;
import io.casehub.platform.api.authn.ConsentRequest;
import io.casehub.platform.api.authn.IncrementalConsentHandler;
import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.authn.ServiceConnection;
import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.ServiceConnectionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ConnectionEndpointCoreTest {

    private ConnectionEndpointCore   endpoint;
    private StubConnectionProvider   connectionProvider;
    private StubConsentHandler       consentHandler;
    private StubAuthenticationRouter authenticationRouter;

    @BeforeEach
    void setUp() {
        connectionProvider   = new StubConnectionProvider();
        consentHandler       = new StubConsentHandler();
        authenticationRouter = new StubAuthenticationRouter();
        endpoint             = new ConnectionEndpointCore(connectionProvider, consentHandler, authenticationRouter);
    }

    @Test
    void listConnectionsDelegatesToProvider() {
        connectionProvider.connections = List.of(
                new ServiceConnection("user-1", "google", "tenant-1",
                                      ServiceConnectionStatus.CONNECTED,
                                      Set.of("email", "calendar"), Set.of(), Instant.now(),
                                      "default", true, null));

        var result = endpoint.listConnections("user-1", "tenant-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).provider()).isEqualTo("google");
        assertThat(result.get(0).status()).isEqualTo(ServiceConnectionStatus.CONNECTED);
    }

    @Test
    void getConnectionDelegatesToProvider() {
        connectionProvider.singleConnection = new ServiceConnection(
                "user-1", "github", "tenant-1",
                ServiceConnectionStatus.PARTIAL,
                Set.of("repo"), Set.of("admin:org"), Instant.now(),
                "default", true, null);

        var result = endpoint.getConnection("github", "user-1", "tenant-1");

        assertThat(result.provider()).isEqualTo("github");
        assertThat(result.status()).isEqualTo(ServiceConnectionStatus.PARTIAL);
        assertThat(result.missingScopes()).containsExactly("admin:org");
    }

    @Test
    void getAccessTokenDelegatesToProvider() {
        connectionProvider.accessToken = new ServiceAccessToken(
                "ya29.access-token-value",
                Instant.now().plusSeconds(3600),
                Set.of("email", "calendar"));

        var result = endpoint.getAccessToken("google", "user-1", "tenant-1");

        assertThat(result.accessToken()).isEqualTo("ya29.access-token-value");
        assertThat(result.grantedScopes()).containsExactlyInAnyOrder("email", "calendar");
        assertThat(result.expiresAt()).isAfter(Instant.now());
    }


    @Test
    void requestConsentDelegatesToHandler() {
        consentHandler.response = new ConsentRequest(
                "https://accounts.google.com/o/oauth2/auth?scope=calendar",
                "google", Set.of("calendar"), "state-123");

        var result = endpoint.requestConsent("google", Set.of("calendar"), "user-1", "tenant-1");

        assertThat(result.authorizationUrl()).contains("google");
        assertThat(result.provider()).isEqualTo("google");
        assertThat(result.requestedScopes()).containsExactly("calendar");
    }

    @Test
    void disconnectDelegatesToProvider() {
        endpoint.disconnect("github", "user-1", "tenant-1");

        assertThat(connectionProvider.disconnectedProvider).isEqualTo("github");
        assertThat(connectionProvider.disconnectedActor).isEqualTo("user-1");
        assertThat(connectionProvider.disconnectedTenant).isEqualTo("tenant-1");
    }

    @Test
    void listProvidersDelegatesToRouter() {
        authenticationRouter.descriptors = List.of(
                new AuthenticationProviderDescriptor("google", "Google",
                                                     AuthenticationMethodType.OAUTH, Set.of("openid", "email", "profile")),
                new AuthenticationProviderDescriptor("webauthn", "Passkey",
                                                     AuthenticationMethodType.WEBAUTHN, Set.of()));

        var result = endpoint.listProviders();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AuthenticationProviderDescriptor::providerId)
                          .containsExactlyInAnyOrder("google", "webauthn");
        assertThat(result).extracting(AuthenticationProviderDescriptor::displayName)
                          .containsExactlyInAnyOrder("Google", "Passkey");
    }

    @Test
    void listProvidersMergesAdditionalProviders() {
        authenticationRouter.descriptors = List.of(
                new AuthenticationProviderDescriptor("google", "Google",
                                                     AuthenticationMethodType.OAUTH, Set.of("openid")));

        var additional = List.of(
                new AuthenticationProviderDescriptor("telegram", "Telegram",
                                                     AuthenticationMethodType.TOKEN, Set.of(),
                                                     "https://t.me/BotFather", "BotFather", "Create a bot",
                                                     "messaging", null, null));

        var endpointWithAdditional = new ConnectionEndpointCore(
                connectionProvider, consentHandler, authenticationRouter, additional);

        var result = endpointWithAdditional.listProviders();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AuthenticationProviderDescriptor::providerId)
                          .containsExactlyInAnyOrder("google", "telegram");

        var telegram = result.stream()
                             .filter(d -> "telegram".equals(d.providerId()))
                             .findFirst().orElseThrow();
        assertThat(telegram.type()).isEqualTo(AuthenticationMethodType.TOKEN);
        assertThat(telegram.consoleUrl()).isEqualTo("https://t.me/BotFather");
        assertThat(telegram.consoleLabel()).isEqualTo("BotFather");
        assertThat(telegram.instructions()).isEqualTo("Create a bot");
    }

    @Test
    void listProvidersIncludesProvisioningProviders() {
        authenticationRouter.descriptors = List.of(
                new AuthenticationProviderDescriptor("google", "Google",
                                                     AuthenticationMethodType.OAUTH, Set.of("openid")));

        var provisioningOrch = new StubProvisioningFlowOrchestrator();
        var endpointWithProvisioning = new ConnectionEndpointCore(
                connectionProvider, consentHandler, authenticationRouter,
                List.of(), provisioningOrch);

        var result = endpointWithProvisioning.listProviders();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AuthenticationProviderDescriptor::providerId)
                          .containsExactlyInAnyOrder("google", "stub-prov");
        assertThat(result).anyMatch(p ->
                                            p.type() == AuthenticationMethodType.PROVISIONING);
    }


    private static class StubConnectionProvider implements ServiceConnectionProvider {
        List<ServiceConnection> connections = List.of();
        ServiceConnection       singleConnection;
        ServiceAccessToken      accessToken;

        String                  disconnectedProvider;
        String                  disconnectedActor;
        String                  disconnectedTenant;

        @Override
        public ServiceConnection getConnection(String actorId, String provider, String tenancyId)   {return singleConnection;}

        @Override
        public List<ServiceConnection> listConnections(String actorId, String tenancyId)            {return connections;}

        @Override
        public ServiceAccessToken getAccessToken(String actorId, String provider, String tenancyId) {return accessToken;}

        @Override
        public void disconnect(String actorId, String provider, String tenancyId)                   {disconnectedActor    = actorId;
                                                                                                     disconnectedProvider = provider;
                                                                                                     disconnectedTenant   = tenancyId;
                                                                                                    }

        @Override
        public Set<String> missingScopes(String actorId, String provider, String tenancyId)         {return Set.of();}
    }

    private static class StubConsentHandler implements IncrementalConsentHandler {
        ConsentRequest response;

        @Override
        public ConsentRequest requestAdditionalScopes(String actorId, String provider, String tenancyId, Set<String> missingScopes) {return response;}
    }

    private static class StubAuthenticationRouter implements AuthenticationRouter {
        List<AuthenticationProviderDescriptor> descriptors = List.of();

        @Override
        public ChallengeResponse initiate(AuthenticationContext ctx)                                              {return null;}

        @Override
        public AuthenticationResult verify(String method, String challengeId, java.util.Map<String, Object> data) {return null;}

        @Override
        public Set<String> availableMethods()                                                                     {return Set.of();}

        @Override
        public List<AuthenticationProviderDescriptor> providerDescriptors()                                       {return descriptors;}
    }

    private static class StubProvisioningFlowOrchestrator implements io.casehub.platform.api.authn.ProvisioningFlowOrchestrator {
        @Override
        public io.casehub.platform.api.authn.FlowResponse initiate(io.casehub.platform.api.authn.ProvisioningContext context) {return null;}

        @Override
        public io.casehub.platform.api.authn.FlowResponse advance(String flowId, String actorId, String tenancyId, java.util.Map<String, Object> stepData) {return null;}

        @Override
        public Set<String> availableMethods() {return Set.of("stub-prov");}

        @Override
        public List<AuthenticationProviderDescriptor> providerDescriptors() {
            return List.of(new AuthenticationProviderDescriptor("stub-prov", "Stub Provider",
                                                                AuthenticationMethodType.PROVISIONING, Set.of()));
        }
    }
}
