package io.casehub.platform.credentials;

import io.casehub.platform.api.credentials.CredentialResolver;
import io.casehub.platform.api.credentials.LlmCredentialStore;
import io.casehub.platform.api.identity.CurrentPrincipal;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class CredentialFacadeBeans {

    @Produces
    @ApplicationScoped
    public ProviderCredentialFacadeCore providerCredentialFacade(
            LlmCredentialStore credentialStore,
            CredentialResolver credentialResolver,
            CurrentPrincipal principal) {
        return new ProviderCredentialFacadeCore(credentialStore, credentialResolver, principal);
    }
}
