package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.authn.ServiceConnection;
import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.ServiceConnectionStatus;
import io.casehub.platform.api.authn.StaticCredentialRecord;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.authn.WebAuthnCredential;
import io.casehub.platform.api.authn.WebAuthnCredentialStore;
import io.casehub.platform.api.identity.CurrentPrincipal;
import io.casehub.platform.api.identity.UserProfileData;
import io.casehub.platform.api.identity.UserProfileSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityEndpointCoreTest {

    private IdentityEndpointCore   endpoint;
    private StubPrincipal          principal;
    private StubConnectionProvider connectionProvider;
    private StubWebAuthnStore      webAuthnStore;
    private StubCredentialStore    credentialStore;
    private StubUserProfileSource  profileSource;

    @BeforeEach
    void setUp() {
        principal          = new StubPrincipal("human:user-1", "tenant-1", Set.of("admin", "users"));
        connectionProvider = new StubConnectionProvider();
        webAuthnStore      = new StubWebAuthnStore();
        credentialStore    = new StubCredentialStore();
        profileSource      = new StubUserProfileSource();
        endpoint           = new IdentityEndpointCore(principal, connectionProvider, webAuthnStore, credentialStore, profileSource);
    }

    @Test
    void meReturnsCurrentPrincipalData() {
        var profile = endpoint.me();

        assertThat(profile.actorId()).isEqualTo("human:user-1");
        assertThat(profile.tenancyId()).isEqualTo("tenant-1");
        assertThat(profile.groups()).containsExactlyInAnyOrder("admin", "users");
    }

    @Test
    void meReturnsUserStatus() {
        principal.userStatus = "ACTIVE";

        var profile = endpoint.me();

        assertThat(profile.userStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void meReturnsDisplayNameAndEmail() {
        profileSource.data = Optional.of(new UserProfileData("Jane Doe", "jane@example.com"));

        var profile = endpoint.me();

        assertThat(profile.displayName()).isEqualTo("Jane Doe");
        assertThat(profile.email()).isEqualTo("jane@example.com");
    }

    @Test
    void meReturnsNullDisplayNameAndEmailWhenProfileSourceEmpty() {
        var profile = endpoint.me();

        assertThat(profile.displayName()).isNull();
        assertThat(profile.email()).isNull();
    }

    @Test
    void meReturnsConnectedProviders() {
        connectionProvider.connections = List.of(
                connection("google"),
                connection("github"));

        var profile = endpoint.me();

        assertThat(profile.connectedProviders()).containsExactly("google", "github");
    }

    @Test
    void meReturnsPasskeyCount() {
        webAuthnStore.credentials = List.of(
                credential("cred-1"),
                credential("cred-2"));

        var profile = endpoint.me();

        assertThat(profile.passkeyCount()).isEqualTo(2);
    }

    @Test
    void meReturnsStaticCredentialCount() {
        credentialStore.records = List.of(
                staticCredential("slack"),
                staticCredential("jira"));

        var profile = endpoint.me();

        assertThat(profile.staticCredentialCount()).isEqualTo(2);
    }

    @Test
    void meHandlesEmptyEnrichment() {
        var profile = endpoint.me();

        assertThat(profile.connectedProviders()).isEmpty();
        assertThat(profile.passkeyCount()).isZero();
        assertThat(profile.staticCredentialCount()).isZero();
        assertThat(profile.displayName()).isNull();
        assertThat(profile.email()).isNull();
    }

    @Test
    void meHandlesFailingProviders() {
        connectionProvider.shouldThrow = true;
        webAuthnStore.shouldThrow      = true;
        credentialStore.shouldThrow    = true;
        profileSource.shouldThrow      = true;

        var profile = endpoint.me();

        assertThat(profile.actorId()).isEqualTo("human:user-1");
        assertThat(profile.connectedProviders()).isEmpty();
        assertThat(profile.passkeyCount()).isZero();
        assertThat(profile.staticCredentialCount()).isZero();
        assertThat(profile.displayName()).isNull();
        assertThat(profile.email()).isNull();
    }

    private static class StubPrincipal implements CurrentPrincipal {
        private final String      actorId;
        private final String      tenancyId;
        private final Set<String> groups;
        String userStatus;

        StubPrincipal(String actorId, String tenancyId, Set<String> groups) {
            this.actorId   = actorId;
            this.tenancyId = tenancyId;
            this.groups    = groups;
        }

        @Override
        public String actorId()              {return actorId;}

        @Override
        public String tenancyId()            {return tenancyId;}

        @Override
        public Set<String> groups()          {return groups;}

        @Override
        public boolean isCrossTenantAdmin()  {return false;}

        @Override
        public Optional<String> userStatus() {return Optional.ofNullable(userStatus);}
    }

    private static ServiceConnection connection(String provider) {
        return new ServiceConnection("human:user-1", provider, "tenant-1",
                                     ServiceConnectionStatus.CONNECTED, Set.of(), Set.of(), Instant.now(),
                                     "default", true, null);
    }

    private static WebAuthnCredential credential(String id) {
        return new WebAuthnCredential(id, "human:user-1", "tenant-1",
                                      new byte[0], 0, Set.of(), null, "My Passkey",
                                      Instant.now(), null, false);
    }

    private static StaticCredentialRecord staticCredential(String provider) {
        return new StaticCredentialRecord("human:user-1", "tenant-1", provider,
                                          "hash", io.casehub.platform.api.authn.CredentialType.API_KEY,
                                          Instant.now(), null, io.casehub.platform.api.authn.CredentialState.ACTIVE,
                                          null);
    }

    private static class StubConnectionProvider implements ServiceConnectionProvider {
        List<ServiceConnection> connections = List.of();
        boolean                 shouldThrow;

        @Override
        public ServiceConnection getConnection(String actorId, String provider, String tenancyId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ServiceConnection> listConnections(String actorId, String tenancyId) {
            if (shouldThrow) {throw new RuntimeException("unavailable");}
            return connections;
        }

        @Override
        public ServiceAccessToken getAccessToken(String actorId, String provider, String tenancyId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Set<String> missingScopes(String actorId, String provider, String tenancyId) {
            return Set.of();
        }
    }

    private static class StubWebAuthnStore implements WebAuthnCredentialStore {
        List<WebAuthnCredential> credentials = List.of();
        boolean                  shouldThrow;

        @Override
        public void store(WebAuthnCredential credential) {}

        @Override
        public Optional<WebAuthnCredential> findByCredentialId(String credentialId) {
            return Optional.empty();
        }

        @Override
        public List<WebAuthnCredential> findByActorId(String actorId, String tenancyId) {
            if (shouldThrow) {throw new RuntimeException("unavailable");}
            return credentials;
        }

        @Override
        public void updateAfterAuthentication(String credentialId, long newSignCount, Instant lastUsedAt) {}

        @Override
        public void delete(String credentialId) {}
    }

    private static class StubCredentialStore implements StaticCredentialStore {
        List<StaticCredentialRecord> records = List.of();
        boolean                      shouldThrow;

        @Override
        public void store(StaticCredentialRecord record) {}

        @Override
        public Optional<StaticCredentialRecord> find(String actorId, String provider, String tenancyId) {
            return Optional.empty();
        }

        @Override
        public List<StaticCredentialRecord> findAll(String actorId, String tenancyId) {
            if (shouldThrow) {throw new RuntimeException("unavailable");}
            return records;
        }

        @Override
        public void delete(String actorId, String provider, String tenancyId) {}
    }

    private static class StubUserProfileSource implements UserProfileSource {
        Optional<UserProfileData> data = Optional.empty();
        boolean                   shouldThrow;

        @Override
        public Optional<UserProfileData> lookup(String actorId, String tenancyId) {
            if (shouldThrow) {throw new RuntimeException("unavailable");}
            return data;
        }
    }
}
