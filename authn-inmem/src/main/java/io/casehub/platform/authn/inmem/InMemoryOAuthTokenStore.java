package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.OAuthTokenRecord;
import io.casehub.platform.api.authn.OAuthTokenStore;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryOAuthTokenStore implements OAuthTokenStore {

    private final ConcurrentHashMap<String, OAuthTokenRecord> tokens = new ConcurrentHashMap<>();

    @Override
    public void store(OAuthTokenRecord record) {
        tokens.put(key(record.actorId(), record.provider(), record.tenancyId(), record.name()), record);
    }

    @Override
    public Optional<OAuthTokenRecord> findByActorId(String actorId, String provider, String tenancyId) {
        return tokens.values().stream()
                     .filter(r -> r.actorId().equals(actorId) && r.provider().equals(provider)
                                  && r.tenancyId().equals(tenancyId) && r.isDefault())
                     .findFirst();
    }

    @Override
    public List<OAuthTokenRecord> findAllByActorId(String actorId, String tenancyId) {
        return tokens.values().stream()
                     .filter(r -> r.actorId().equals(actorId) && r.tenancyId().equals(tenancyId))
                     .toList();
    }

    @Override
    public void delete(String actorId, String provider, String tenancyId) {
        tokens.entrySet().removeIf(e -> {
            var r = e.getValue();
            return r.actorId().equals(actorId) && r.provider().equals(provider)
                   && r.tenancyId().equals(tenancyId);
        });
    }

    @Override
    public void updateTokens(String actorId, String provider, String tenancyId,
                             String accessToken, String refreshToken, Instant expiresAt) {
        for (var entry : tokens.entrySet()) {
            var r = entry.getValue();
            if (r.actorId().equals(actorId) && r.provider().equals(provider)
                && r.tenancyId().equals(tenancyId) && r.isDefault()) {
                tokens.put(entry.getKey(), new OAuthTokenRecord(r.actorId(), r.tenancyId(), r.provider(),
                                                                accessToken, refreshToken, r.grantedScopes(), expiresAt, r.createdAt(),
                                                                r.name(), r.isDefault(), r.email()));
                break;
            }
        }
    }

    @Override
    public void updateScopes(String actorId, String provider, String tenancyId,
                             Set<String> grantedScopes) {
        for (var entry : tokens.entrySet()) {
            var r = entry.getValue();
            if (r.actorId().equals(actorId) && r.provider().equals(provider)
                && r.tenancyId().equals(tenancyId) && r.isDefault()) {
                tokens.put(entry.getKey(), new OAuthTokenRecord(r.actorId(), r.tenancyId(), r.provider(),
                                                                r.accessToken(), r.refreshToken(), Set.copyOf(grantedScopes),
                                                                r.expiresAt(), r.createdAt(), r.name(), r.isDefault(), r.email()));
                break;
            }
        }
    }

    @Override
    public Optional<OAuthTokenRecord> findByName(String actorId, String provider,
                                                 String tenancyId, String name) {
        return Optional.ofNullable(tokens.get(key(actorId, provider, tenancyId, name)));
    }

    @Override
    public List<OAuthTokenRecord> findAllForProvider(String actorId, String provider,
                                                     String tenancyId) {
        return tokens.values().stream()
                     .filter(r -> r.actorId().equals(actorId) && r.provider().equals(provider)
                                  && r.tenancyId().equals(tenancyId))
                     .toList();
    }

    @Override
    public void deleteByName(String actorId, String provider, String tenancyId, String name) {
        tokens.remove(key(actorId, provider, tenancyId, name));
    }

    @Override
    public void setDefault(String actorId, String provider, String tenancyId, String name) {
        for (var entry : tokens.entrySet()) {
            var r = entry.getValue();
            if (r.actorId().equals(actorId) && r.provider().equals(provider)
                && r.tenancyId().equals(tenancyId)) {
                tokens.put(entry.getKey(), new OAuthTokenRecord(r.actorId(), r.tenancyId(), r.provider(),
                                                                r.accessToken(), r.refreshToken(), r.grantedScopes(),
                                                                r.expiresAt(), r.createdAt(), r.name(), r.name().equals(name), r.email()));
            }
        }
    }

    private static String key(String actorId, String provider, String tenancyId, String name) {
        return actorId + "|" + provider + "|" + tenancyId + "|" + name;
    }

    public int size() {
        return tokens.size();
    }
}
