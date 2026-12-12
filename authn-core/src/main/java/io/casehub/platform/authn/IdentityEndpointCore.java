package io.casehub.platform.authn;

import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.authn.WebAuthnCredentialStore;
import io.casehub.platform.api.identity.CurrentPrincipal;
import io.casehub.platform.api.identity.UserProfile;
import io.casehub.platform.api.identity.UserProfileData;
import io.casehub.platform.api.identity.UserProfileSource;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.PlatformQuery;

import java.util.List;

@McpDomain("identity")
public class IdentityEndpointCore {

    private final CurrentPrincipal          currentPrincipal;
    private final ServiceConnectionProvider connectionProvider;
    private final WebAuthnCredentialStore   webAuthnStore;
    private final StaticCredentialStore     credentialStore;
    private final UserProfileSource         profileSource;

    public IdentityEndpointCore(CurrentPrincipal currentPrincipal,
                                ServiceConnectionProvider connectionProvider,
                                WebAuthnCredentialStore webAuthnStore,
                                StaticCredentialStore credentialStore,
                                UserProfileSource profileSource) {
        this.currentPrincipal   = currentPrincipal;
        this.connectionProvider = connectionProvider;
        this.webAuthnStore      = webAuthnStore;
        this.credentialStore    = credentialStore;
        this.profileSource      = profileSource;
    }

    @PlatformQuery("Get the current user's identity profile")
    public UserProfile me() {
        var actorId     = currentPrincipal.actorId();
        var tenancyId   = currentPrincipal.tenancyId();
        var groups      = currentPrincipal.groups();
        var userStatus  = currentPrincipal.userStatus().orElse(null);
        var profileData = safeProfileData(actorId, tenancyId);
        var providers   = safeConnectedProviders(actorId, tenancyId);
        int passkeys    = safePasskeyCount(actorId, tenancyId);
        int credentials = safeCredentialCount(actorId, tenancyId);

        return new UserProfile(actorId, tenancyId, groups, userStatus,
                               profileData.map(UserProfileData::displayName).orElse(null),
                               profileData.map(UserProfileData::email).orElse(null),
                               providers, passkeys, credentials);
    }

    private java.util.Optional<UserProfileData> safeProfileData(String actorId, String tenancyId) {
        try {
            return profileSource.lookup(actorId, tenancyId);
        } catch (Exception e) {
            return java.util.Optional.empty();
        }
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
