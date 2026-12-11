package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationResult;
import io.casehub.platform.api.authn.AuthenticationRouter;
import io.casehub.platform.api.authn.ChallengeResponse;
import io.casehub.platform.api.authn.InvalidCredentialException;
import io.casehub.platform.api.authn.JwtSigningKeyResolver;
import io.casehub.platform.api.authn.PublicKeyDescriptor;
import io.casehub.platform.api.authn.RefreshTokenRecord;
import io.casehub.platform.api.authn.RefreshTokenStore;
import io.casehub.platform.api.authn.SessionRecord;
import io.casehub.platform.api.authn.SessionStore;
import io.casehub.platform.api.identity.PrincipalId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionEndpointCoreTest {

    private SessionEndpointCore endpoint;
    private RecordingAuthRouter authRouter;
    private InMemSessionStore sessionStore;
    private InMemRefreshTokenStore refreshTokenStore;

    @BeforeEach
    void setUp() {
        authRouter = new RecordingAuthRouter();
        sessionStore = new InMemSessionStore();
        refreshTokenStore = new InMemRefreshTokenStore();
        var jwtIssuer = new JwtIssuerCore(stubResolver(generateRsaKeyPair()));
        var sessionManager = new SessionManagerCore(
                sessionStore, refreshTokenStore, jwtIssuer, 900, 2592000);
        endpoint = new SessionEndpointCore(authRouter, sessionManager);
    }

    @Test
    void createVerifiesAndReturnsTokenPair() {
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");

        var result = endpoint.create("google", "challenge-123",
                Map.of("code", "auth-code-xyz"));

        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isNotEmpty();
        assertThat(result.refreshToken()).isNotEmpty();
        assertThat(result.expiresInSeconds()).isEqualTo(900);
        assertThat(authRouter.lastVerifyMethod).isEqualTo("google");
        assertThat(authRouter.lastVerifyChallengeId).isEqualTo("challenge-123");
        assertThat(authRouter.lastVerifyData).containsEntry("code", "auth-code-xyz");
    }

    @Test
    void createStoresSessionAndRefreshToken() {
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");

        endpoint.create("google", "challenge-123", Map.of("code", "xyz"));

        assertThat(sessionStore.sessions).hasSize(1);
        var session = sessionStore.sessions.values().iterator().next();
        assertThat(session.actorId()).isEqualTo("human:user-1");
        assertThat(session.tenancyId()).isEqualTo("tenant-1");
        assertThat(refreshTokenStore.tokens).hasSize(1);
    }

    @Test
    void createWithWebauthnMethod() {
        authRouter.verifyResult = authResult("user-2", "tenant-1", "webauthn");

        var result = endpoint.create("webauthn", "ch-webauthn",
                Map.of("assertion", Map.of("id", "cred-1")));

        assertThat(result.accessToken()).isNotEmpty();
        assertThat(authRouter.lastVerifyMethod).isEqualTo("webauthn");
        assertThat(authRouter.lastVerifyChallengeId).isEqualTo("ch-webauthn");
    }

    @Test
    void refreshDelegatesAndReturnsNewTokenPair() {
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");
        var created = endpoint.create("google", "ch-1", Map.of("code", "c"));

        var refreshed = endpoint.refresh(created.refreshToken());

        assertThat(refreshed).isNotNull();
        assertThat(refreshed.accessToken()).isNotEmpty();
        assertThat(refreshed.refreshToken()).isNotEmpty();
        assertThat(refreshed.refreshToken()).isNotEqualTo(created.refreshToken());
        assertThat(refreshed.expiresInSeconds()).isEqualTo(900);
    }

    @Test
    void refreshWithInvalidTokenThrows() {
        assertThatThrownBy(() -> endpoint.refresh("bogus-token"))
                .isInstanceOf(InvalidCredentialException.class);
    }

    @Test
    void revokeDeletesSession() {
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");
        endpoint.create("google", "ch-1", Map.of("code", "c"));
        var sessionId = sessionStore.sessions.keys().nextElement();

        endpoint.revoke(sessionId, "user-1", "tenant-1");

        assertThat(sessionStore.findById(sessionId)).isEmpty();
    }

    @Test
    void revokeAllDeletesAllSessionsAndTokensForActor() {
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");
        endpoint.create("google", "ch-1", Map.of("code", "c1"));
        authRouter.verifyResult = authResult("user-1", "tenant-1", "google");
        endpoint.create("google", "ch-2", Map.of("code", "c2"));

        endpoint.revokeAll("human:user-1", "tenant-1");

        assertThat(sessionStore.sessions).isEmpty();
        assertThat(refreshTokenStore.tokens).isEmpty();
    }

    private static AuthenticationResult authResult(String actorId, String tenancyId, String method) {
        return new AuthenticationResult(PrincipalId.human(actorId), tenancyId, Set.of("user"), method, Map.of());
    }

    private static KeyPair generateRsaKeyPair() {
        try {
            var gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            return gen.generateKeyPair();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static JwtSigningKeyResolver stubResolver(KeyPair keyPair) {
        return new JwtSigningKeyResolver() {
            @Override public KeyPair signingKeyPair(String tenancyId) { return keyPair; }
            @Override public String keyId(String tenancyId) { return "test-key"; }
            @Override public List<PublicKeyDescriptor> publicKeys() { return List.of(); }
        };
    }

    private static class RecordingAuthRouter implements AuthenticationRouter {
        AuthenticationResult verifyResult;
        String lastVerifyMethod;
        String lastVerifyChallengeId;
        Map<String, Object> lastVerifyData;

        @Override
        public ChallengeResponse initiate(AuthenticationContext context) {
            throw new UnsupportedOperationException("Not used in session endpoint tests");
        }

        @Override
        public AuthenticationResult verify(String method, String challengeId, Map<String, Object> data) {
            lastVerifyMethod = method;
            lastVerifyChallengeId = challengeId;
            lastVerifyData = data;
            return verifyResult;
        }

        @Override
        public Set<String> availableMethods() {
            return Set.of("google", "webauthn");
        }
    }

    static class InMemSessionStore implements SessionStore {
        final ConcurrentHashMap<String, SessionRecord> sessions = new ConcurrentHashMap<>();

        @Override public void store(SessionRecord session) { sessions.put(session.sessionId(), session); }
        @Override public Optional<SessionRecord> findById(String sessionId) { return Optional.ofNullable(sessions.get(sessionId)); }
        @Override public void delete(String sessionId) { sessions.remove(sessionId); }
        @Override public void deleteByActorId(String actorId, String tenancyId) {
            sessions.entrySet().removeIf(e ->
                    e.getValue().actorId().equals(actorId) && e.getValue().tenancyId().equals(tenancyId));
        }
    }

    static class InMemRefreshTokenStore implements RefreshTokenStore {
        final ConcurrentHashMap<String, RefreshTokenRecord> tokens = new ConcurrentHashMap<>();

        @Override public void store(RefreshTokenRecord record) { tokens.put(record.token(), record); }
        @Override public Optional<RefreshTokenRecord> findByToken(String token) { return Optional.ofNullable(tokens.get(token)); }
        @Override public void consume(String token) {
            tokens.computeIfPresent(token, (k, r) -> new RefreshTokenRecord(
                    r.token(), r.familyId(), r.actorId(), r.tenancyId(),
                    r.groups(), r.authMethod(), r.createdAt(), r.expiresAt(), true));
        }
        @Override public void revokeFamily(String familyId) { tokens.entrySet().removeIf(e -> e.getValue().familyId().equals(familyId)); }
        @Override public void revokeByActorId(String actorId, String tenancyId) {
            tokens.entrySet().removeIf(e ->
                    e.getValue().actorId().equals(actorId) && e.getValue().tenancyId().equals(tenancyId));
        }
        @Override public int purgeExpired(Instant before) { return 0; }
    }
}
