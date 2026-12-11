package io.casehub.platform.credentials;

import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.authn.ServiceConnection;
import io.casehub.platform.api.authn.ServiceConnectionException;
import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.ServiceConnectionStatus;
import io.casehub.platform.api.authn.StaticCredentialRecord;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.credentials.AgentCredentialResolver;
import io.casehub.platform.api.credentials.CredentialAvailability;
import io.casehub.platform.api.credentials.CredentialResolutionResult;
import io.casehub.platform.api.credentials.CredentialResolved;
import io.casehub.platform.api.credentials.ResolvedCredential;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class AgentCredentialResolverCore implements AgentCredentialResolver {

    private final ServiceConnectionProvider connectionProvider;
    private final StaticCredentialStore staticStore;
    private final Consumer<CredentialResolved> auditEventSink;

    public AgentCredentialResolverCore(ServiceConnectionProvider connectionProvider,
                                       StaticCredentialStore staticStore,
                                       Consumer<CredentialResolved> auditEventSink) {
        this.connectionProvider = connectionProvider;
        this.staticStore = staticStore;
        this.auditEventSink = auditEventSink;
    }

    @Override
    public CredentialResolutionResult resolve(String provider, String actorId,
                                              String tenancyId) {
        if (provider == null || provider.isBlank()) {
            return new CredentialResolutionResult.NotFound(provider);
        }
        try {
            return resolveInternal(provider, actorId, tenancyId);
        } catch (RuntimeException e) {
            return new CredentialResolutionResult.ResolutionFailed(
                    provider, "Unexpected error: " + e.getMessage());
        }
    }

    private CredentialResolutionResult resolveInternal(String provider, String actorId,
                                                       String tenancyId) {
        ServiceConnection connection =
                connectionProvider.getConnection(actorId, provider, tenancyId);
        if (connection.status() != ServiceConnectionStatus.DISCONNECTED) {
            try {
                ServiceAccessToken oauthToken =
                        connectionProvider.getAccessToken(actorId, provider, tenancyId);
                var credential = new ResolvedCredential.OAuthCredential(
                        provider, oauthToken.accessToken(),
                        Optional.ofNullable(oauthToken.expiresAt()),
                        oauthToken.grantedScopes());
                fireAuditEvent(actorId, provider, "oauth", tenancyId);
                return new CredentialResolutionResult.Resolved(credential);
            } catch (ServiceConnectionException e) {
                return new CredentialResolutionResult.ResolutionFailed(
                        provider, "OAuth token refresh failed: " + e.getMessage());
            }
        }

        Optional<StaticCredentialRecord> staticCred =
                staticStore.find(actorId, provider, tenancyId);
        if (staticCred.isPresent()) {
            StaticCredentialRecord record = staticCred.get();
            if (record.isExpired()) {
                return new CredentialResolutionResult.ResolutionFailed(
                        provider, "Static credential expired");
            }
            var credential = new ResolvedCredential.StaticCredential(
                    provider, record.credential(),
                    record.type(), Optional.ofNullable(record.expiresAt()));
            fireAuditEvent(actorId, provider, record.type().name(), tenancyId);
            return new CredentialResolutionResult.Resolved(credential);
        }

        return new CredentialResolutionResult.NotFound(provider);
    }

    @Override
    public List<CredentialAvailability> listAvailable(String actorId, String tenancyId) {
        var providers = new LinkedHashMap<String, CredentialAvailability>();

        try {
            for (ServiceConnection conn : connectionProvider.listConnections(actorId, tenancyId)) {
                if (conn.status() != ServiceConnectionStatus.DISCONNECTED) {
                    providers.put(conn.provider(),
                            new CredentialAvailability(conn.provider(), "oauth"));
                }
            }
        } catch (RuntimeException ignored) {
        }

        try {
            for (StaticCredentialRecord record : staticStore.findAll(actorId, tenancyId)) {
                if (!record.isExpired()) {
                    providers.putIfAbsent(record.provider(),
                            new CredentialAvailability(record.provider(), record.type().name()));
                }
            }
        } catch (RuntimeException ignored) {
        }

        return List.copyOf(providers.values());
    }

    private void fireAuditEvent(String actorId, String provider,
                                 String credentialType, String tenancyId) {
        try {
            auditEventSink.accept(new CredentialResolved(
                    actorId, provider, credentialType, tenancyId, Instant.now()));
        } catch (RuntimeException ignored) {
        }
    }
}
