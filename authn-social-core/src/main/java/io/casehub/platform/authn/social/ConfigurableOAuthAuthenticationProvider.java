package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.AuthenticationMethodType;
import io.casehub.platform.api.authn.AuthenticationProviderDescriptor;
import io.casehub.platform.api.authn.IdentityBindingStore;
import io.casehub.platform.api.authn.OAuthTokenStore;
import io.casehub.platform.api.authn.UserResolver;
import io.casehub.platform.api.authn.UserStatusResolver;
import io.casehub.platform.registration.UserProvisioner;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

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
                AuthenticationMethodType.OAUTH, definition.scopes(),
                null, null, null,
                definition.category(), definition.iconUrl(), null);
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
    protected Map<String, String> additionalAuthorizationParams(io.casehub.platform.api.authn.AuthenticationContext context) {
        return definition.additionalAuthParams() != null ? definition.additionalAuthParams() : Map.of();
    }


    @Override
    protected OAuthIdentity extractIdentity(OAuthTokenResponse tokens) {
        Map<String, Object> response;
        if (definition.identityEndpoint() != null) {
            response = httpClient.fetchUserInfo(definition.identityEndpoint(), tokens.accessToken());
        } else if (tokens.idToken() != null) {
            response = JwtUtils.parsePayload(tokens.idToken());
        } else {
            throw new OAuthException(definition.displayName() + " requires an ID token when no identity endpoint is configured");
        }

        String externalId = resolveField(response, definition.identityMapping().externalId());
        if (externalId == null) {
            throw new OAuthException(definition.displayName() + " identity API missing '"
                                     + definition.identityMapping().externalId() + "' field");
        }

        String email = resolveField(response, definition.identityMapping().email());
        if (email == null && definition.identityMapping().emailFallback() != null) {
            email = resolveField(response, definition.identityMapping().emailFallback());
        }
        if (email == null && definition.identityMapping().emailEndpoint() != null) {
            Object emailResponse = httpClient.fetchRaw(definition.identityMapping().emailEndpoint(), tokens.accessToken());
            email = resolveField(emailResponse, definition.identityMapping().emailPath());
        }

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


    static String resolveField(Object data, String path) {
        if (path == null) {return null;}
        Object value = resolveRaw(data, path);
        return value != null ? String.valueOf(value) : null;
    }

    static Object resolveRaw(Object root, String path) {
        if (path == null || root == null) {return null;}
        String[] segments = path.split("\\.");
        Object   current  = root;
        for (String segment : segments) {
            if (current == null) {return null;}
            var indexMatch = ARRAY_INDEX.matcher(segment);
            if (indexMatch.matches()) {
                String key   = indexMatch.group(1);
                int    index = Integer.parseInt(indexMatch.group(2));
                if (!key.isEmpty()) {
                    if (current instanceof Map<?, ?> map) {
                        current = map.get(key);
                    } else {
                        return null;
                    }
                }
                if (current instanceof List<?> list && index >= 0 && index < list.size()) {
                    current = list.get(index);
                } else {
                    return null;
                }
            } else if (current instanceof Map<?, ?> map) {
                current = map.get(segment);
            } else {
                return null;
            }
        }
        return current;
    }

    private static final Pattern ARRAY_INDEX = Pattern.compile("^(\\w*)\\[(\\d+)]$");


    public record IdentityMapping(
            String externalId,
            String email,
            String name,
            String nameFallback,
            String emailFallback,
            String emailVerified,
            String emailEndpoint,
            String emailPath
    ) {
        public IdentityMapping(String externalId, String email, String name) {
            this(externalId, email, name, null, null, null, null, null);
        }

        public IdentityMapping(String externalId, String email, String name, String nameFallback, String emailVerified) {
            this(externalId, email, name, nameFallback, null, emailVerified, null, null);
        }
    }

    public record ProviderDefinition(
            String method,
            String displayName,
            String clientId,
            ClientSecretStrategy clientSecretStrategy,
            String redirectUri,
            String authorizationEndpoint,
            String tokenEndpoint,
            String identityEndpoint,
            Set<String> scopes,
            IdentityMapping identityMapping,
            boolean requireVerifiedEmail,
            String scopeParameterName,
            TokenMapping tokenMapping,
            String category,
            String iconUrl,
            Map<String, String> additionalAuthParams
    ) implements OAuthConfig {
        @Override
        public String clientSecret() {
            return clientSecretStrategy.resolve();
        }

        public ProviderDefinition(String method, String displayName,
                                  String clientId, String clientSecret, String redirectUri,
                                  String authorizationEndpoint, String tokenEndpoint,
                                  String identityEndpoint, Set<String> scopes,
                                  IdentityMapping identityMapping, boolean requireVerifiedEmail) {
            this(method, displayName, clientId, new StaticClientSecret(clientSecret), redirectUri,
                 authorizationEndpoint, tokenEndpoint, identityEndpoint,
                 scopes, identityMapping, requireVerifiedEmail, "scope", null, null, null, null);
        }

        public ProviderDefinition(String method, String displayName,
                                  String clientId, String clientSecret, String redirectUri,
                                  String authorizationEndpoint, String tokenEndpoint,
                                  String identityEndpoint, Set<String> scopes,
                                  IdentityMapping identityMapping, boolean requireVerifiedEmail,
                                  String scopeParameterName) {
            this(method, displayName, clientId, new StaticClientSecret(clientSecret), redirectUri,
                 authorizationEndpoint, tokenEndpoint, identityEndpoint,
                 scopes, identityMapping, requireVerifiedEmail, scopeParameterName, null, null, null, null);
        }
    }

}
