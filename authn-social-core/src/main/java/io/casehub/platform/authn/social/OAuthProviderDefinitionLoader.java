package io.casehub.platform.authn.social;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.IdentityMapping;
import io.casehub.platform.authn.social.ConfigurableOAuthAuthenticationProvider.ProviderDefinition;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class OAuthProviderDefinitionLoader {

    private static final Logger LOG = Logger.getLogger(OAuthProviderDefinitionLoader.class.getName());
    static final String MANIFEST_PATH = "META-INF/casehub/oauth-providers.list";
    static final String DEFINITION_PREFIX = "META-INF/casehub/oauth-providers/";
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private OAuthProviderDefinitionLoader() {}

    public static List<ProviderDescriptor> discoverAll(ClassLoader classLoader) {
        var providerNames = new java.util.LinkedHashSet<String>();
        try {
            Enumeration<URL> manifests = classLoader.getResources(MANIFEST_PATH);
            while (manifests.hasMoreElements()) {
                URL url = manifests.nextElement();
                try (var is = url.openStream()) {
                    String content = new String(is.readAllBytes());
                    for (String line : content.split("\n")) {
                        String trimmed = line.trim();
                        if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                            providerNames.add(trimmed);
                        }
                    }
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Failed to read OAuth provider manifest: " + url, e);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to discover OAuth provider manifests", e);
        }

        var descriptors = new ArrayList<ProviderDescriptor>();
        for (String name : providerNames) {
            String resourcePath = DEFINITION_PREFIX + name + ".json";
            try (var is = classLoader.getResourceAsStream(resourcePath)) {
                if (is != null) {
                    var descriptor = MAPPER.readValue(is, ProviderDescriptor.class);
                    if (descriptor.method() == null) {
                        descriptor = new ProviderDescriptor(name, descriptor.displayName(),
                                descriptor.authorizationEndpoint(), descriptor.tokenEndpoint(),
                                descriptor.identityEndpoint(), descriptor.scopes(),
                                descriptor.identity(), descriptor.requireVerifiedEmail(),
                                descriptor.scopeParameterName(), descriptor.tokenMapping(),
                                descriptor.mock(), descriptor.mockIdentity(),
                                descriptor.category(), descriptor.iconUrl(),
                                descriptor.grantTypes(), descriptor.clientCredentials(),
                                descriptor.clientSecretStrategy(), descriptor.additionalAuthParams());
                    }
                    descriptors.add(descriptor);
                    LOG.fine(() -> "Discovered OAuth provider definition: " + name);
                } else {
                    LOG.warning("OAuth provider listed in manifest but definition not found: " + resourcePath);
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to parse OAuth provider definition: " + resourcePath, e);
            }
        }
        return List.copyOf(descriptors);
    }

    public static ProviderDefinition merge(ProviderDescriptor descriptor,
                                           String clientId, String clientSecret, String redirectUri) {
        return merge(descriptor, clientId, clientSecret, redirectUri, null, null, null, null);
    }

    public static ProviderDefinition merge(ProviderDescriptor descriptor,
                                           String clientId, String clientSecret, String redirectUri,
                                           Set<String> configScopes) {
        return merge(descriptor, clientId, clientSecret, redirectUri, configScopes, null, null, null);
    }

    public static ProviderDefinition merge(ProviderDescriptor descriptor,
                                           String clientId, String clientSecret, String redirectUri,
                                           Set<String> configScopes,
                                           String privateKey, String teamId, String keyId) {
        var id = descriptor.identity();
        var identityMapping = id != null
                              ? new IdentityMapping(id.externalId(), id.email(), id.name(), id.nameFallback(), id.emailFallback(), id.emailVerified(),
                                                    id.emailEndpoint(), id.emailPath())
                              : null;
        var scopes = configScopes != null && !configScopes.isEmpty()
                     ? configScopes
                     : (descriptor.scopes() != null ? descriptor.scopes() : Set.<String>of());
        var scopeParam = descriptor.scopeParameterName() != null
                         ? descriptor.scopeParameterName() : "scope";

        ClientSecretStrategy strategy;
        if (descriptor.clientSecretStrategy() != null
            && "jwt".equals(descriptor.clientSecretStrategy().type())) {
            strategy = JwtClientSecret.buildStrategy(
                    descriptor.clientSecretStrategy(),
                    clientId, privateKey, teamId, keyId);
        } else {
            strategy = new StaticClientSecret(clientSecret);
        }

        return new ProviderDefinition(
                descriptor.method(),
                descriptor.displayName() != null ? descriptor.displayName() : descriptor.method(),
                clientId, strategy, redirectUri,
                descriptor.authorizationEndpoint(),
                descriptor.tokenEndpoint(),
                descriptor.identityEndpoint(),
                scopes,
                identityMapping,
                descriptor.requireVerifiedEmail() != null && descriptor.requireVerifiedEmail(),
                scopeParam,
                descriptor.tokenMapping(),
                descriptor.category(),
                descriptor.iconUrl(),
                descriptor.additionalAuthParams());
    }


    public record ProviderDescriptor(
            String method,
            String displayName,
            String authorizationEndpoint,
            String tokenEndpoint,
            String identityEndpoint,
            Set<String> scopes,
            IdentityDescriptor identity,
            Boolean requireVerifiedEmail,
            String scopeParameterName,
            TokenMapping tokenMapping,
            Boolean mock,
            MockIdentityDescriptor mockIdentity,
            String category,
            String iconUrl,
            Set<String> grantTypes,
            ClientCredentialsDescriptor clientCredentials,
            JwtClientSecret.JwtClientSecretDescriptor clientSecretStrategy,
            Map<String, String> additionalAuthParams
    ) {}

    public record IdentityDescriptor(
            String externalId,
            String email,
            String name,
            String nameFallback,
            String emailFallback,
            String emailVerified,
            String emailEndpoint,
            String emailPath
    ) {}

    public record MockIdentityDescriptor(
            String externalId, String email, String name, Boolean emailVerified
    ) {}

}
