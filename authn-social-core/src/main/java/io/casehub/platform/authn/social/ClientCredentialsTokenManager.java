package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ServiceAccessToken;
import io.casehub.platform.api.credentials.AppCredentialProvider;
import io.casehub.platform.api.credentials.CredentialAvailability;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

public class ClientCredentialsTokenManager implements AppCredentialProvider {

    private final ConcurrentHashMap<TenantProviderKey, CompletableFuture<CachedAppToken>> cache =
        new ConcurrentHashMap<>();
    private final OAuthHttpClient httpClient;
    private final ProviderConfigStore configStore;
    private final Map<String, ClientCredentialsDescriptor> clientCredentialsConfigs;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public ClientCredentialsTokenManager(OAuthHttpClient httpClient,
                                          ProviderConfigStore configStore,
                                          List<OAuthProviderDefinitionLoader.ProviderDescriptor> descriptors) {
        this.httpClient = httpClient;
        this.configStore = configStore;
        this.clientCredentialsConfigs = new LinkedHashMap<>();
        for (var descriptor : descriptors) {
            if (descriptor.clientCredentials() != null) {
                clientCredentialsConfigs.put(descriptor.method(), descriptor.clientCredentials());
            }
        }
    }

    @Override
    public Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId) {
        var ccConfig = clientCredentialsConfigs.get(provider);
        if (ccConfig == null) {
            return Optional.empty();
        }

        var key = new TenantProviderKey(tenancyId, provider);
        CompletableFuture<CachedAppToken> future = cache.compute(key, (k, existing) -> {
            if (existing != null && !existing.isDone()) {
                return existing;
            }
            if (existing != null && existing.isDone()
                    && !existing.isCompletedExceptionally()
                    && !existing.join().isExpired()) {
                return existing;
            }
            return CompletableFuture.supplyAsync(() -> acquire(k, ccConfig), executor);
        });

        try {
            var cached = future.join();
            return Optional.of(new ServiceAccessToken(
                cached.accessToken(), cached.expiresAt(), cached.grantedScopes()));
        } catch (CompletionException e) {
            cache.remove(key);
            if (e.getCause() instanceof OAuthException oae) {
                throw oae;
            }
            throw e;
        }
    }

    @Override
    public List<CredentialAvailability> listAvailable(String tenancyId) {
        var result = new ArrayList<CredentialAvailability>();
        for (var entry : clientCredentialsConfigs.entrySet()) {
            if (configStore.get(entry.getKey(), tenancyId).isPresent()) {
                result.add(new CredentialAvailability(
                    entry.getKey(), "client_credentials", "app", false));
            }
        }
        return List.copyOf(result);
    }

    @Override
    public void invalidate(String provider, String tenancyId) {
        cache.remove(new TenantProviderKey(tenancyId, provider));
    }

    private CachedAppToken acquire(TenantProviderKey key, ClientCredentialsDescriptor ccConfig) {
        var credentials = configStore.get(key.provider(), key.tenancyId())
            .orElseThrow(() -> new OAuthException(
                "No credentials configured for provider: " + key.provider()));

        String tokenEndpoint = ccConfig.tokenEndpoint()
            .replace("${tenantId}", credentials.tenantId() != null ? credentials.tenantId() : "common");

        var params = new LinkedHashMap<String, String>();
        params.put("grant_type", "client_credentials");
        params.put("client_id", credentials.clientId());
        params.put("client_secret", credentials.clientSecret());
        params.put("scope", String.join(" ", ccConfig.defaultScopes()));

        OAuthTokenResponse response = httpClient.exchangeCode(tokenEndpoint, params);

        long bufferSeconds = 60 + ThreadLocalRandom.current().nextInt(0, 31);
        Instant expiresAt = response.expiresIn() > 0
            ? Instant.now().plusSeconds(response.expiresIn()).minusSeconds(bufferSeconds)
            : Instant.now().plusSeconds(3600 - bufferSeconds);

        Set<String> scopes = response.scope() != null
            ? Set.of(response.scope().split("\\s+"))
            : ccConfig.defaultScopes();

        return new CachedAppToken(response.accessToken(), expiresAt, scopes);
    }

    record TenantProviderKey(String tenancyId, String provider) {}

    record CachedAppToken(String accessToken, Instant expiresAt, Set<String> grantedScopes) {
        boolean isExpired() {
            return expiresAt != null && Instant.now().isAfter(expiresAt);
        }
    }
}
