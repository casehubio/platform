package io.casehub.platform.credentials;

import io.casehub.platform.api.authn.ServiceConnectionProvider;
import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.api.credentials.AppCredentialProvider;
import io.casehub.platform.api.credentials.CredentialResolved;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class CredentialResolutionBeans {

    @Produces
    @ApplicationScoped
    AgentCredentialResolverCore resolver(ServiceConnectionProvider connectionProvider,
                                         StaticCredentialStore staticStore,
                                         Event<CredentialResolved> auditEvent,
                                         AppCredentialProvider appCredentialProvider) {
        return new AgentCredentialResolverCore(
                connectionProvider, staticStore, auditEvent::fireAsync, appCredentialProvider);
    }
}
