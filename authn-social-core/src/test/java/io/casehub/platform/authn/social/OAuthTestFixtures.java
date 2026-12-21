package io.casehub.platform.authn.social;

import io.casehub.platform.api.authn.AuthenticationEventListener;
import io.casehub.platform.api.authn.IdentityBinding;
import io.casehub.platform.api.authn.IdentityBindingStore;
import io.casehub.platform.api.authn.OAuthTokenRecord;
import io.casehub.platform.api.authn.OAuthTokenStore;
import io.casehub.platform.api.authn.UserResolver;
import io.casehub.platform.api.identity.PrincipalId;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class OAuthTestFixtures {

    static final AuthenticationEventListener NO_OP_LISTENER = new AuthenticationEventListener() {};

    private OAuthTestFixtures() {}

    static String buildIdToken(String sub, String email, String name, boolean emailVerified) {
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes());
        StringBuilder payloadJson = new StringBuilder("{\"sub\":\"").append(sub).append("\"");
        if (email != null) {
            payloadJson.append(",\"email\":\"").append(email).append("\"");
        }
        payloadJson.append(",\"email_verified\":").append(emailVerified);
        if (name != null) {
            payloadJson.append(",\"name\":\"").append(name).append("\"");
        }
        payloadJson.append("}");
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payloadJson.toString().getBytes());
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("fake-signature".getBytes());
        return header + "." + payload + "." + signature;
    }

    static class StubOAuthHttpClient implements OAuthHttpClient {
        OAuthTokenResponse nextTokenResponse;
        Map<String, Object> nextUserInfo;
        String lastTokenEndpoint;
        Map<String, String> lastTokenParams;

        @Override
        public OAuthTokenResponse exchangeCode(String tokenEndpoint, Map<String, String> params) {
            lastTokenEndpoint = tokenEndpoint;
            lastTokenParams = params;
            return nextTokenResponse;
        }

        @Override
        public Map<String, Object> fetchUserInfo(String userInfoEndpoint, String accessToken) {
            if (userInfoByEndpoint != null && userInfoByEndpoint.containsKey(userInfoEndpoint)) {
                return (Map<String, Object>) userInfoByEndpoint.get(userInfoEndpoint);
            }
            return nextUserInfo != null ? nextUserInfo : Map.of();
        }

        Map<String, Object> nextRawResponse;
        Map<String, Object> userInfoByEndpoint;

        @Override
        public Object fetchRaw(String endpoint, String accessToken) {
            if (userInfoByEndpoint != null && userInfoByEndpoint.containsKey(endpoint)) {
                return userInfoByEndpoint.get(endpoint);
            }
            return nextUserInfo != null ? nextUserInfo : Map.of();
        }


        @Override
        public Map<String, Object> exchangeCodeRaw(String tokenEndpoint, Map<String, String> params) {
            lastTokenEndpoint = tokenEndpoint;
            lastTokenParams   = params;
            return nextRawResponse;
        }

    }

    static class StubUserResolver implements UserResolver {
        PrincipalId resolvedPrincipal;

        @Override
        public Optional<PrincipalId> resolveByEmail(String email, String tenancyId) {
            return Optional.ofNullable(resolvedPrincipal);
        }
    }

    static class InMemOAuthTokenStore implements OAuthTokenStore {
        final ConcurrentHashMap<String, OAuthTokenRecord> stored = new ConcurrentHashMap<>();

        @Override
        public void store(OAuthTokenRecord record) {
            stored.put(key(record.actorId(), record.provider(), record.tenancyId(), record.name()), record);
        }

        @Override
        public Optional<OAuthTokenRecord> findByActorId(String actorId, String provider, String tenancyId) {
            return stored.values().stream()
                         .filter(r -> r.actorId().equals(actorId) && r.provider().equals(provider)
                                      && r.tenancyId().equals(tenancyId) && r.isDefault())
                         .findFirst();
        }

        @Override
        public List<OAuthTokenRecord> findAllByActorId(String actorId, String tenancyId) {
            return stored.values().stream()
                    .filter(r -> r.actorId().equals(actorId) && r.tenancyId().equals(tenancyId))
                    .toList();
        }

        @Override
        public void delete(String actorId, String provider, String tenancyId) {
            stored.entrySet().removeIf(e -> {
                var r = e.getValue();
                return r.actorId().equals(actorId) && r.provider().equals(provider)
                       && r.tenancyId().equals(tenancyId);
            });
        }

        @Override
        public void updateTokens(String actorId, String provider, String tenancyId,
                                 String accessToken, String refreshToken, Instant expiresAt) {
            for (var entry : stored.entrySet()) {
                var r = entry.getValue();
                if (r.actorId().equals(actorId) && r.provider().equals(provider)
                    && r.tenancyId().equals(tenancyId) && r.isDefault()) {
                    stored.put(entry.getKey(), new OAuthTokenRecord(actorId, tenancyId, provider,
                                                                    accessToken, refreshToken, r.grantedScopes(), expiresAt, r.createdAt(),
                                                                    r.name(), r.isDefault(), r.email()));
                    break;
                }
            }
        }

        @Override
        public void updateScopes(String actorId, String provider, String tenancyId, Set<String> scopes) {
            for (var entry : stored.entrySet()) {
                var r = entry.getValue();
                if (r.actorId().equals(actorId) && r.provider().equals(provider)
                    && r.tenancyId().equals(tenancyId) && r.isDefault()) {
                    stored.put(entry.getKey(), new OAuthTokenRecord(actorId, tenancyId, provider,
                                                                    r.accessToken(), r.refreshToken(), scopes, r.expiresAt(), r.createdAt(),
                                                                    r.name(), r.isDefault(), r.email()));
                    break;
                }
            }
        }


        @Override
        public Optional<OAuthTokenRecord> findByName(String actorId, String provider,
                                                     String tenancyId, String name) {
            return Optional.ofNullable(stored.get(key(actorId, provider, tenancyId, name)));
        }

        @Override
        public List<OAuthTokenRecord> findAllForProvider(String actorId, String provider,
                                                         String tenancyId) {
            return stored.values().stream()
                         .filter(r -> r.actorId().equals(actorId) && r.provider().equals(provider)
                                      && r.tenancyId().equals(tenancyId))
                         .toList();
        }

        @Override
        public void deleteByName(String actorId, String provider, String tenancyId, String name) {
            stored.remove(key(actorId, provider, tenancyId, name));
        }

        private static String key(String a, String p, String t, String n) {
            return a + ":" + p + ":" + t + ":" + n;
        }
    }

    static class InMemIdentityBindingStore implements IdentityBindingStore {
        final ConcurrentHashMap<String, IdentityBinding> stored = new ConcurrentHashMap<>();

        @Override
        public void bind(IdentityBinding binding) {
            stored.put(binding.provider() + ":" + binding.externalId() + ":" + binding.tenancyId(), binding);
        }

        @Override
        public Optional<IdentityBinding> findByExternalId(String provider, String externalId, String tenancyId) {
            return Optional.ofNullable(stored.get(provider + ":" + externalId + ":" + tenancyId));
        }

        @Override
        public Optional<IdentityBinding> findByActorId(String actorId, String provider, String tenancyId) {
            return stored.values().stream()
                    .filter(b -> b.actorId().equals(actorId) && b.provider().equals(provider)
                            && b.tenancyId().equals(tenancyId))
                    .findFirst();
        }

        @Override
        public void unbind(String provider, String externalId, String tenancyId) {
            stored.remove(provider + ":" + externalId + ":" + tenancyId);
        }
    }
}
