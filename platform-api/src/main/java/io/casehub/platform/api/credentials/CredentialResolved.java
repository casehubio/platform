package io.casehub.platform.api.credentials;

import java.time.Instant;

public record CredentialResolved(String actorId, String provider,
                                 String credentialType, String tenancyId,
                                 Instant timestamp) {}
