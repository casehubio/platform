package io.casehub.platform.credentials;

import io.casehub.platform.api.credentials.CredentialResolved;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.ObservesAsync;
import org.jboss.logging.Logger;

@ApplicationScoped
public class CredentialAccessLogger {

    private static final Logger LOG = Logger.getLogger(CredentialAccessLogger.class);

    void onCredentialResolved(@ObservesAsync CredentialResolved event) {
        LOG.infof("credential-access actor=%s provider=%s type=%s tenant=%s",
                event.actorId(), event.provider(),
                event.credentialType(), event.tenancyId());
    }
}
