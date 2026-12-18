package io.casehub.platform.api.credentials;

import java.util.List;

public interface AgentCredentialResolver {

    CredentialResolutionResult resolve(String provider, String actorId, String tenancyId);

    default CredentialResolutionResult resolve(String provider, String actorId,
                                               String tenancyId, String credentialName) {
        return resolve(provider, actorId, tenancyId);
    }


    List<CredentialAvailability> listAvailable(String actorId, String tenancyId);
}
