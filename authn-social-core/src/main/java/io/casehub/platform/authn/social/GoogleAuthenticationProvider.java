package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationContext;
import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.IdentityBindingStore;
import io.casehub.platform.api.authn.OAuthTokenStore;
import io.casehub.platform.api.authn.UserResolver;
import io.casehub.platform.api.authn.UserStatusResolver;
import io.casehub.platform.registration.UserProvisioner;

import java.util.Map;

public class GoogleAuthenticationProvider extends ConfigurableOAuthAuthenticationProvider {

    private final OAuthHttpClient httpClient;
    private final ProviderDefinition definition;

    public GoogleAuthenticationProvider(ProviderDefinition definition,
                                         OAuthHttpClient httpClient,
                                         OAuthTokenStore tokenStore,
                                         IdentityBindingStore bindingStore,
                                         UserResolver userResolver,
                                         AuthenticationEventListener eventListener) {
        super(definition, httpClient, tokenStore, bindingStore, userResolver, eventListener);
        this.httpClient = httpClient;
        this.definition = definition;
    }

    public GoogleAuthenticationProvider(ProviderDefinition definition,
                                         OAuthHttpClient httpClient,
                                         OAuthTokenStore tokenStore,
                                         IdentityBindingStore bindingStore,
                                         UserResolver userResolver,
                                         AuthenticationEventListener eventListener,
                                         UserProvisioner userProvisioner,
                                         UserStatusResolver userStatusResolver) {
        super(definition, httpClient, tokenStore, bindingStore, userResolver, eventListener,
              userProvisioner, userStatusResolver);
        this.httpClient = httpClient;
        this.definition = definition;
    }

    @Override
    protected Map<String, String> additionalAuthorizationParams(AuthenticationContext context) {
        if (context.hints().containsKey("additionalScopes")) {
            return Map.of("access_type", "offline", "prompt", "consent");
        }
        return Map.of();
    }

    @Override
    protected OAuthIdentity extractIdentity(OAuthTokenResponse tokens) {
        if (tokens.idToken() != null) {
            return extractFromIdToken(tokens.idToken());
        }
        return super.extractIdentity(tokens);
    }

    private OAuthIdentity extractFromIdToken(String idToken) {
        Map<String, Object> claims = JwtUtils.parsePayload(idToken);

        String sub = (String) claims.get("sub");
        if (sub == null) {
            throw new OAuthException("Google ID token missing 'sub' claim");
        }

        String email = (String) claims.get("email");
        boolean verified = Boolean.TRUE.equals(claims.get("email_verified"));
        if (email != null && !verified) {
            throw new OAuthException("Google email not verified for: " + email);
        }

        String name = (String) claims.get("name");
        return new OAuthIdentity(sub, email, name, verified);
    }
}
