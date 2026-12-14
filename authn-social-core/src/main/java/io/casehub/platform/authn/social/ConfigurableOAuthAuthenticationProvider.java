package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.IdentityBindingStore;
import io.casehub.platform.api.authn.OAuthTokenStore;
import io.casehub.platform.api.authn.UserResolver;
import io.casehub.platform.api.authn.UserStatusResolver;
import io.casehub.platform.registration.UserProvisioner;

import java.util.Map;
import java.util.Set;

public class ConfigurableOAuthAuthenticationProvider extends AbstractOAuthAuthenticationProvider {

    private final ProviderDefinition definition;
    private final OAuthHttpClient httpClient;

    public ConfigurableOAuthAuthenticationProvider(ProviderDefinition definition,
                                                    OAuthHttpClient httpClient,
                                                    OAuthTokenStore tokenStore,
                                                    IdentityBindingStore bindingStore,
                                                    UserResolver userResolver,
                                                    AuthenticationEventListener eventListener) {
        super(definition, httpClient, tokenStore, bindingStore, userResolver, eventListener);
        this.definition = definition;
        this.httpClient = httpClient;
    }

    public ConfigurableOAuthAuthenticationProvider(ProviderDefinition definition,
                                                    OAuthHttpClient httpClient,
                                                    OAuthTokenStore tokenStore,
                                                    IdentityBindingStore bindingStore,
                                                    UserResolver userResolver,
                                                    AuthenticationEventListener eventListener,
                                                    UserProvisioner userProvisioner,
                                                    UserStatusResolver userStatusResolver) {
        super(definition, httpClient, tokenStore, bindingStore, userResolver, eventListener,
              userProvisioner, userStatusResolver);
        this.definition = definition;
        this.httpClient = httpClient;
    }

    @Override
    public String method() {
        return definition.method();
    }

    @Override
    public AuthenticationProviderDescriptor descriptor() {
        return new AuthenticationProviderDescriptor(
                definition.method(), definition.displayName(),
                AuthenticationMethodType.OAUTH, definition.scopes());
    }

    @Override
    protected String authorizationEndpoint() {
        return definition.authorizationEndpoint();
    }

    @Override
    protected String tokenEndpoint() {
        return definition.tokenEndpoint();
    }

    @Override
    protected OAuthIdentity extractIdentity(OAuthTokenResponse tokens) {
        Map<String, Object> response = httpClient.fetchUserInfo(definition.identityEndpoint(), tokens.accessToken());

        String externalId = resolveField(response, definition.identityMapping().externalId());
        if (externalId == null) {
            throw new OAuthException(definition.displayName() + " identity API missing '"
                    + definition.identityMapping().externalId() + "' field");
        }

        String email = resolveField(response, definition.identityMapping().email());
        String name = resolveField(response, definition.identityMapping().name());
        if (name == null && definition.identityMapping().nameFallback() != null) {
            name = resolveField(response, definition.identityMapping().nameFallback());
        }

        boolean emailVerified = false;
        if (definition.identityMapping().emailVerified() != null) {
            Object verified = resolveRaw(response, definition.identityMapping().emailVerified());
            emailVerified = Boolean.TRUE.equals(verified);
            if (definition.requireVerifiedEmail() && email != null && !emailVerified) {
                throw new OAuthException(definition.displayName() + " email not verified for: " + email);
            }
        }

        return new OAuthIdentity(externalId, email, name, emailVerified);
    }

    @Override
    protected OAuthTokenResponse exchangeToken(String tokenEndpoint, Map<String, String> tokenParams) {
        if (definition.tokenMapping() == null) {
            return super.exchangeToken(tokenEndpoint, tokenParams);
        }
        Map<String, Object> raw          = httpClient.exchangeCodeRaw(tokenEndpoint, tokenParams);
        var                 m            = definition.tokenMapping();
        String              accessToken  = resolveField(raw, m.accessToken() != null ? m.accessToken() : "access_token");
        String              refreshToken = resolveField(raw, m.refreshToken() != null ? m.refreshToken() : "refresh_token");
        String              idToken      = resolveField(raw, m.idToken() != null ? m.idToken() : "id_token");
        String              expiresInStr = resolveField(raw, m.expiresIn() != null ? m.expiresIn() : "expires_in");
        long                expiresIn    = expiresInStr != null ? Long.parseLong(expiresInStr) : 0;
        String              tokenType    = resolveField(raw, m.tokenType() != null ? m.tokenType() : "token_type");
        String              scope        = resolveField(raw, m.scope() != null ? m.scope() : "scope");
        return new OAuthTokenResponse(accessToken, refreshToken, idToken, expiresIn, tokenType, scope);
    }


    static String resolveField(Map<String, Object> data, String path) {
        if (path == null) return null;
        Object value = resolveRaw(data, path);
        return value != null ? String.valueOf(value) : null;
    }

    @SuppressWarnings("unchecked")
    static Object resolveRaw(Map<String, Object> data, String path) {
        if (path == null || data == null) return null;
        String[] segments = path.split("\\.");
        Object current = data;
        for (String segment : segments) {
            if (current instanceof Map<?, ?> map) {
                current = map.get(segment);
            } else {
                return null;
            }
        }
        return current;
    }

    public record IdentityMapping(
            String externalId,
            String email,
            String name,
            String nameFallback,
            String emailVerified
    ) {
        public IdentityMapping(String externalId, String email, String name) {
            this(externalId, email, name, null, null);
        }
    }

    public record ProviderDefinition(
            String method,
            String displayName,
            String clientId,
            String clientSecret,
            String redirectUri,
            String authorizationEndpoint,
            String tokenEndpoint,
            String identityEndpoint,
            Set<String> scopes,
            IdentityMapping identityMapping,
            boolean requireVerifiedEmail,
            String scopeParameterName,
            TokenMapping tokenMapping
    ) implements OAuthConfig {
        public ProviderDefinition(String method, String displayName,
                                  String clientId, String clientSecret, String redirectUri,
                                  String authorizationEndpoint, String tokenEndpoint,
                                  String identityEndpoint, Set<String> scopes,
                                  IdentityMapping identityMapping, boolean requireVerifiedEmail) {
            this(method, displayName, clientId, clientSecret, redirectUri,
                 authorizationEndpoint, tokenEndpoint, identityEndpoint,
                 scopes, identityMapping, requireVerifiedEmail, "scope", null);
        }

        public ProviderDefinition(String method, String displayName,
                                  String clientId, String clientSecret, String redirectUri,
                                  String authorizationEndpoint, String tokenEndpoint,
                                  String identityEndpoint, Set<String> scopes,
                                  IdentityMapping identityMapping, boolean requireVerifiedEmail,
                                  String scopeParameterName) {
            this(method, displayName, clientId, clientSecret, redirectUri,
                 authorizationEndpoint, tokenEndpoint, identityEndpoint,
                 scopes, identityMapping, requireVerifiedEmail, scopeParameterName, null);
        }
    }

}
