package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.authn.WebAuthnCredentialStore;
import io.casehub.platform.api.identity.UserProfile;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.PlatformQuery;
import io.casehub.platform.api.mcp.ContextParam;

import java.util.List;
import java.util.Set;

@McpDomain("identity")
public class IdentityEndpointCore {

    private final ServiceConnectionProvider connectionProvider;
    private final WebAuthnCredentialStore webAuthnStore;
    private final StaticCredentialStore credentialStore;

    public IdentityEndpointCore(ServiceConnectionProvider connectionProvider,
                                WebAuthnCredentialStore webAuthnStore,
                                StaticCredentialStore credentialStore) {
        this.connectionProvider = connectionProvider;
        this.webAuthnStore      = webAuthnStore;
        this.credentialStore    = credentialStore;
    }

    @PlatformQuery("Get the current user's identity profile")
    public UserProfile me(@ContextParam("actorId") String actorId,
                          @ContextParam("tenancyId") String tenancyId,
                          @ContextParam("groups") Set<String> groups) {
        var providers = safeConnectedProviders(actorId, tenancyId);
        int passkeys = safePasskeyCount(actorId, tenancyId);
        int credentials = safeCredentialCount(actorId, tenancyId);

        return new UserProfile(actorId, tenancyId, groups, null,
                providers, passkeys, credentials);
    }

    private List<String> safeConnectedProviders(String actorId, String tenancyId) {
        try {
            return connectionProvider.listConnections(actorId, tenancyId).stream()
                    .map(c -> c.provider())
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private int safePasskeyCount(String actorId, String tenancyId) {
        try {
            return webAuthnStore.findByActorId(actorId, tenancyId).size();
        } catch (Exception e) {
            return 0;
        }
    }

    private int safeCredentialCount(String actorId, String tenancyId) {
        try {
            return credentialStore.findAll(actorId, tenancyId).size();
        } catch (Exception e) {
            return 0;
        }
    }
}
