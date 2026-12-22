package io.casehub.platform.credentials;

import io.casehub.platform.api.authn.CredentialState;
import io.casehub.platform.api.authn.CredentialType;
import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.authn.ServiceConnection;
import io.casehub.platform.api.authn.ServiceConnectionException;
import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.ServiceConnectionStatus;
import io.casehub.platform.api.authn.StaticCredentialRecord;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.credentials.AppCredentialProvider;
import io.casehub.platform.api.credentials.CredentialAvailability;
import io.casehub.platform.api.credentials.CredentialResolutionResult;
import io.casehub.platform.api.credentials.CredentialResolved;
import io.casehub.platform.api.credentials.ResolvedCredential;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentCredentialResolverCoreTest {

    private StubConnectionProvider connectionProvider;
    private StubStaticCredentialStore staticStore;
    private List<CredentialResolved> auditEvents;
    private AgentCredentialResolverCore resolver;

    @BeforeEach
    void setUp() {
        connectionProvider = new StubConnectionProvider();
        staticStore = new StubStaticCredentialStore();
        auditEvents = new ArrayList<>();
        resolver = new AgentCredentialResolverCore(
                connectionProvider, staticStore, auditEvents::add,
                new AppCredentialProvider() {
                    @Override public Optional<ServiceAccessToken> getAppToken(String p, String t) { return Optional.empty(); }
                    @Override public List<CredentialAvailability> listAvailable(String t) { return List.of(); }
                });
    }

    @Test
    void resolve_oauthConnected_returnsOAuthCredential() {
        connectionProvider.addConnection("github", ServiceConnectionStatus.CONNECTED,
                Set.of("repo", "user"));
        connectionProvider.addToken("github", "oauth-token-123",
                Instant.now().plusSeconds(3600), Set.of("repo", "user"));

        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertInstanceOf(ResolvedCredential.OAuthCredential.class, resolved.credential());
        var oauth = (ResolvedCredential.OAuthCredential) resolved.credential();
        assertEquals("github", oauth.provider());
        assertEquals("oauth-token-123", oauth.token());
        assertEquals(Set.of("repo", "user"), oauth.scopes());
        assertEquals(1, auditEvents.size());
        assertEquals("oauth", auditEvents.getFirst().credentialType());
    }

    @Test
    void resolve_disconnectedWithStaticCredential_returnsStaticCredential() {
        staticStore.addCredential("github", "ghp_abc123", CredentialType.PERSONAL_ACCESS_TOKEN);

        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertInstanceOf(ResolvedCredential.StaticCredential.class, resolved.credential());
        var cred = (ResolvedCredential.StaticCredential) resolved.credential();
        assertEquals("ghp_abc123", cred.token());
        assertEquals(CredentialType.PERSONAL_ACCESS_TOKEN, cred.credentialType());
        assertEquals(1, auditEvents.size());
        assertEquals("PERSONAL_ACCESS_TOKEN", auditEvents.getFirst().credentialType());
    }

    @Test
    void resolve_disconnectedNoStatic_returnsNotFound() {
        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
        assertEquals("github", ((CredentialResolutionResult.NotFound) result).provider());
        assertTrue(auditEvents.isEmpty());
    }

    @Test
    void resolve_oauthConnectedButRefreshFails_returnsResolutionFailed() {
        connectionProvider.addConnection("github", ServiceConnectionStatus.CONNECTED,
                Set.of("repo"));

        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.ResolutionFailed.class, result);
        var failed = (CredentialResolutionResult.ResolutionFailed) result;
        assertTrue(failed.reason().contains("OAuth token refresh failed"));
        assertTrue(auditEvents.isEmpty());
    }

    @Test
    void resolve_oauthWinsOverStatic() {
        connectionProvider.addConnection("github", ServiceConnectionStatus.CONNECTED,
                Set.of("repo"));
        connectionProvider.addToken("github", "oauth-token",
                Instant.now().plusSeconds(3600), Set.of("repo"));
        staticStore.addCredential("github", "static-key", CredentialType.API_KEY);

        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertInstanceOf(ResolvedCredential.OAuthCredential.class, resolved.credential());
        assertEquals("oauth-token", resolved.credential().token());
    }

    @Test
    void resolve_staticExpired_returnsResolutionFailed() {
        staticStore.addCredentialWithExpiry("github", "expired-key",
                CredentialType.API_KEY, Instant.now().minusSeconds(3600));

        var result = resolver.resolve("github", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.ResolutionFailed.class, result);
        assertTrue(auditEvents.isEmpty());
    }

    @Test
    void resolve_auditEventNotFiredOnNotFound() {
        resolver.resolve("unknown", "actor1", "tenant1");
        assertTrue(auditEvents.isEmpty());
    }

    @Test
    void resolve_nullProvider_returnsNotFound() {
        var result = resolver.resolve(null, "actor1", "tenant1");
        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
    }

    @Test
    void resolve_blankProvider_returnsNotFound() {
        var result = resolver.resolve("  ", "actor1", "tenant1");
        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
    }


    @Test
    void listAvailable_mergesOAuthAndStatic() {
        connectionProvider.addConnection("github", ServiceConnectionStatus.CONNECTED,
                Set.of("repo"));
        staticStore.addCredential("slack", "xoxb-123", CredentialType.BOT_TOKEN);

        var available = resolver.listAvailable("actor1", "tenant1");

        assertEquals(2, available.size());
        assertEquals("github", available.get(0).provider());
        assertEquals("oauth", available.get(0).credentialType());
        assertEquals("slack", available.get(1).provider());
        assertEquals("BOT_TOKEN", available.get(1).credentialType());
    }

    @Test
    void listAvailable_oauthTakesPrecedenceOverStatic() {
        connectionProvider.addConnection("github", ServiceConnectionStatus.CONNECTED,
                Set.of("repo"));
        staticStore.addCredential("github", "ghp_abc", CredentialType.PERSONAL_ACCESS_TOKEN);

        var available = resolver.listAvailable("actor1", "tenant1");

        assertEquals(1, available.size());
        assertEquals("oauth", available.getFirst().credentialType());
    }

    @Test
    void listAvailable_excludesExpiredStatic() {
        staticStore.addCredentialWithExpiry("slack", "expired",
                CredentialType.BOT_TOKEN, Instant.now().minusSeconds(3600));

        var available = resolver.listAvailable("actor1", "tenant1");

        assertTrue(available.isEmpty());
    }


    @Test
    void resolveByNameReturnsSpecificCredential() {
        staticStore.addNamedCredential("openai", "sk-work", CredentialType.API_KEY, "work", true);
        staticStore.addNamedCredential("openai", "sk-personal", CredentialType.API_KEY, "personal", false);

        var result = resolver.resolve("openai", "actor1", "tenant1", "personal");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        var cred     = (ResolvedCredential.StaticCredential) resolved.credential();
        assertEquals("personal", cred.name());
        assertEquals("sk-personal", cred.token());
    }

    @Test
    void resolveWithoutNameReturnsDefault() {
        staticStore.addNamedCredential("openai", "sk-work", CredentialType.API_KEY, "work", true);
        staticStore.addNamedCredential("openai", "sk-personal", CredentialType.API_KEY, "personal", false);

        var result = resolver.resolve("openai", "actor1", "tenant1");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        var cred     = (ResolvedCredential.StaticCredential) resolved.credential();
        assertEquals("work", cred.name());
        assertEquals("sk-work", cred.token());
    }

    @Test
    void resolveByNameReturnsNotFoundForMissing() {
        staticStore.addNamedCredential("openai", "sk-work", CredentialType.API_KEY, "work", true);

        var result = resolver.resolve("openai", "actor1", "tenant1", "nonexistent");

        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
    }

    @Test
    void resolveByNameWithNullNameFallsBackToDefault() {
        staticStore.addNamedCredential("openai", "sk-work", CredentialType.API_KEY, "work", true);

        var result = resolver.resolve("openai", "actor1", "tenant1", (String) null);

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertEquals("sk-work", resolved.credential().token());
    }

    @Test
    void resolveByNamePrefersOAuthOverStatic() {
        connectionProvider.addNamedConnection("github", "work",
                                              ServiceConnectionStatus.CONNECTED, Set.of("repo"));
        connectionProvider.addNamedToken("github", "work", "oauth-work-token",
                                         Instant.now().plusSeconds(3600), Set.of("repo"));
        staticStore.addNamedCredential("github", "sk-work", CredentialType.API_KEY, "work", false);

        var result = resolver.resolve("github", "actor1", "tenant1", "work");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertInstanceOf(ResolvedCredential.OAuthCredential.class, resolved.credential());
        assertEquals("oauth-work-token", resolved.credential().token());
    }

    @Test
    void resolveByNameFallsToStaticWhenOAuthDisconnected() {
        staticStore.addNamedCredential("openai", "sk-work-key", CredentialType.API_KEY, "work", false);

        var result = resolver.resolve("openai", "actor1", "tenant1", "work");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertInstanceOf(ResolvedCredential.StaticCredential.class, resolved.credential());
        assertEquals("sk-work-key", resolved.credential().token());
    }

    @Test
    void resolveByNameReturnsNotFoundWhenNeitherExists() {
        var result = resolver.resolve("github", "actor1", "tenant1", "nonexistent");

        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
    }


    @Test
    void resolveWithAppNameDelegatesToAppCredentialProvider() {
        var appToken = new ServiceAccessToken("app-token-123", Instant.now().plusSeconds(3600), Set.of("scope1"));
        var appProvider = new AppCredentialProvider() {
            @Override
            public Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId) {
                if ("microsoft".equals(provider) && "tenant1".equals(tenancyId)) {
                    return Optional.of(appToken);
                }
                return Optional.empty();
            }

            @Override
            public List<CredentialAvailability> listAvailable(String tenancyId) {
                return List.of(new CredentialAvailability("microsoft", "client_credentials", "app", false));
            }
        };

        var testResolver = new AgentCredentialResolverCore(connectionProvider, staticStore, e -> {}, appProvider);
        var result       = testResolver.resolve("microsoft", "actor1", "tenant1", "app");

        assertInstanceOf(CredentialResolutionResult.Resolved.class, result);
        var resolved = (CredentialResolutionResult.Resolved) result;
        assertEquals("app-token-123", resolved.credential().token());
    }


    @Test
    void resolveWithAppNameReturnsNotFoundWhenNoAppToken() {
        var result = resolver.resolve("microsoft", "actor1", "tenant1", "app");
        assertInstanceOf(CredentialResolutionResult.NotFound.class, result);
    }


    @Test
    void listAvailableMergesAppCredentials() {
        var appProvider = new AppCredentialProvider() {
            @Override
            public Optional<ServiceAccessToken> getAppToken(String p, String t) {return Optional.empty();}

            @Override
            public List<CredentialAvailability> listAvailable(String tenancyId) {
                return List.of(new CredentialAvailability("microsoft", "client_credentials", "app", false));
            }
        };

        var testResolver = new AgentCredentialResolverCore(connectionProvider, staticStore, e -> {}, appProvider);
        var available    = testResolver.listAvailable("actor1", "tenant1");

        assertTrue(available.stream().anyMatch(a -> "app".equals(a.name()) && "microsoft".equals(a.provider())));
    }

    static class StubConnectionProvider implements ServiceConnectionProvider {
        private final Map<String, ServiceConnection> connections = new LinkedHashMap<>();
        private final Map<String, ServiceAccessToken> tokens = new LinkedHashMap<>();

        void addConnection(String provider, ServiceConnectionStatus status, Set<String> scopes) {
            connections.put(provider, new ServiceConnection(
                    "actor1", provider, "tenant1", status, scopes, Set.of(), Instant.now(),
                    "default", true, null));
        }

        void addToken(String provider, String accessToken, Instant expiresAt, Set<String> scopes) {
            tokens.put(provider, new ServiceAccessToken(accessToken, expiresAt, scopes));
        }

        @Override
        public ServiceConnection getConnection(String actorId, String provider, String tenancyId) {
            return connections.getOrDefault(provider, new ServiceConnection(
                    actorId, provider, tenancyId, ServiceConnectionStatus.DISCONNECTED,
                    Set.of(), Set.of(), null, "default", true, null));
        }

        @Override
        public ServiceAccessToken getAccessToken(String actorId, String provider, String tenancyId) {
            var token = tokens.get(provider);
            if (token == null) {
                throw new ServiceConnectionException("No connection", provider, actorId,
                        Set.of(), Set.of(), Set.of());
            }
            return token;
        }

        @Override
        public List<ServiceConnection> listConnections(String actorId, String tenancyId) {
            return List.copyOf(connections.values());
        }

        @Override
        public Set<String> missingScopes(String actorId, String provider, String tenancyId) {
            return Set.of();
        }

        void addNamedConnection(String provider, String name, ServiceConnectionStatus status, Set<String> scopes) {
            connections.put(provider + ":" + name, new ServiceConnection(
                    "actor1", provider, "tenant1", status, scopes, Set.of(), Instant.now(), name, false, null));
        }

        void addNamedToken(String provider, String name, String accessToken, Instant expiresAt, Set<String> scopes) {
            tokens.put(provider + ":" + name, new ServiceAccessToken(accessToken, expiresAt, scopes));
        }

        @Override
        public ServiceConnection getConnection(String actorId, String provider,
                                               String tenancyId, String connectionName) {
            var key = provider + ":" + connectionName;
            return connections.getOrDefault(key, new ServiceConnection(
                    actorId, provider, tenancyId, ServiceConnectionStatus.DISCONNECTED,
                    Set.of(), Set.of(), null, connectionName, false, null));
        }

        @Override
        public ServiceAccessToken getAccessToken(String actorId, String provider,
                                                 String tenancyId, String connectionName) {
            var token = tokens.get(provider + ":" + connectionName);
            if (token == null) {
                throw new ServiceConnectionException("No connection '" + connectionName + "'",
                                                     provider, actorId, Set.of(), Set.of(), Set.of());
            }
            return token;
        }
    }

    static class StubStaticCredentialStore implements StaticCredentialStore {
        private final Map<String, StaticCredentialRecord> records = new LinkedHashMap<>();

        void addCredential(String provider, String credential, CredentialType type) {
            records.put(provider, new StaticCredentialRecord(
                    "actor1", "tenant1", provider, credential, type,
                    Instant.now(), Instant.now()));
        }

        void addNamedCredential(String provider, String credential, CredentialType type,
                                String name, boolean isDefault) {
            records.put(provider + ":" + name, new StaticCredentialRecord(
                    "actor1", "tenant1", provider, credential, type,
                    Instant.now(), Instant.now(), CredentialState.ACTIVE, null,
                    name, isDefault));
        }

        void addCredentialWithExpiry(String provider, String credential,
                                     CredentialType type, Instant expiresAt) {
            records.put(provider, new StaticCredentialRecord(
                    "actor1", "tenant1", provider, credential, type,
                    Instant.now(), Instant.now(), CredentialState.ACTIVE, expiresAt));
        }

        @Override
        public void store(StaticCredentialRecord record) {
            records.put(record.provider() + ":" + record.name(), record);
        }

        @Override
        public Optional<StaticCredentialRecord> find(String actorId, String provider, String tenancyId) {
            return records.values().stream()
                          .filter(r -> r.provider().equals(provider) && r.isDefault())
                          .findFirst()
                          .or(() -> Optional.ofNullable(records.get(provider)));
        }

        @Override
        public Optional<StaticCredentialRecord> findByName(String actorId, String provider,
                                                           String tenancyId, String name) {
            return Optional.ofNullable(records.get(provider + ":" + name));
        }

        @Override
        public List<StaticCredentialRecord> findAll(String actorId, String tenancyId) {
            return List.copyOf(records.values());
        }

        @Override
        public void delete(String actorId, String provider, String tenancyId) {
            records.entrySet().removeIf(e -> e.getValue().provider().equals(provider));
        }
    }
}
