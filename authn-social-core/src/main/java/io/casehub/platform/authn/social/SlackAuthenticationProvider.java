package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.IdentityBindingStore;
import io.casehub.platform.api.authn.OAuthTokenStore;
import io.casehub.platform.api.authn.UserResolver;
import io.casehub.platform.api.authn.UserStatusResolver;
import io.casehub.platform.registration.UserProvisioner;

import java.util.Map;
import java.util.Set;

public class SlackAuthenticationProvider extends AbstractOAuthAuthenticationProvider {

    private static final String      METHOD                 = "slack";
    private static final String      AUTHORIZATION_ENDPOINT = "https://slack.com/oauth/v2/authorize";
    private static final String      TOKEN_ENDPOINT         = "https://slack.com/api/oauth.v2.access";
    private static final String      IDENTITY_ENDPOINT      = "https://slack.com/api/users.identity";
    private static final Set<String> DEFAULT_SCOPES         = Set.of("identity.basic", "identity.email");

    private final OAuthHttpClient httpClient;

    public SlackAuthenticationProvider(SlackConfig config,
                                       OAuthHttpClient httpClient,
                                       OAuthTokenStore tokenStore,
                                       IdentityBindingStore bindingStore,
                                       UserResolver userResolver,
                                       AuthenticationEventListener eventListener) {
        super(config, httpClient, tokenStore, bindingStore, userResolver, eventListener);
        this.httpClient = httpClient;
    }

    public SlackAuthenticationProvider(SlackConfig config,
                                       OAuthHttpClient httpClient,
                                       OAuthTokenStore tokenStore,
                                       IdentityBindingStore bindingStore,
                                       UserResolver userResolver,
                                       AuthenticationEventListener eventListener,
                                       UserProvisioner userProvisioner,
                                       UserStatusResolver userStatusResolver) {
        super(config, httpClient, tokenStore, bindingStore, userResolver, eventListener,
              userProvisioner, userStatusResolver);
        this.httpClient = httpClient;
    }

    @Override
    public String method() {
        return METHOD;
    }

    @Override
    public io.casehub.platform.api.authn.AuthenticationProviderDescriptor descriptor() {
        return new io.casehub.platform.api.authn.AuthenticationProviderDescriptor(
                METHOD, "Slack", io.casehub.platform.api.authn.AuthenticationMethodType.OAUTH, DEFAULT_SCOPES);
    }

    @Override
    protected String authorizationEndpoint() {
        return AUTHORIZATION_ENDPOINT;
    }

    @Override
    protected String tokenEndpoint() {
        return TOKEN_ENDPOINT;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected OAuthIdentity extractIdentity(OAuthTokenResponse tokens) {
        Map<String, Object> response = httpClient.fetchUserInfo(IDENTITY_ENDPOINT, tokens.accessToken());

        Map<String, Object> user = (Map<String, Object>) response.get("user");
        if (user == null) {
            throw new OAuthException("Slack identity API missing 'user' field");
        }

        String externalId = (String) user.get("id");
        if (externalId == null) {
            throw new OAuthException("Slack identity API missing 'user.id' field");
        }

        String email = (String) user.get("email");
        String name  = (String) user.get("name");

        return new OAuthIdentity(externalId, email, name, false);
    }

    public record SlackConfig(
            String clientId,
            String clientSecret,
            String redirectUri
    ) implements OAuthConfig {
        @Override
        public Set<String> scopes() {
            return DEFAULT_SCOPES;
        }
    }
}
