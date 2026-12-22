package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.ProviderConfigStore;
import io.casehub.platform.api.authn.ProviderCredentials;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class JpaProviderConfigStore implements ProviderConfigStore {

    @Inject
    EntityManager em;

    @Override
    public Optional<ProviderCredentials> get(String provider) {
        var entity = em.find(ProviderConfigEntity.class, provider);
        return entity != null ? Optional.of(entity.toCredentials()) : Optional.empty();
    }

    @Override
    @Transactional
    public void store(String provider, ProviderCredentials credentials) {
        em.merge(ProviderConfigEntity.from(provider, credentials));
    }

    @Override
    @Transactional
    public void remove(String provider) {
        em.createQuery("DELETE FROM ProviderConfigEntity WHERE provider = :provider")
                .setParameter("provider", provider)
                .executeUpdate();
    }

    @Override
    public Map<String, ProviderCredentials> all() {
        var result = new LinkedHashMap<String, ProviderCredentials>();
        em.createQuery("FROM ProviderConfigEntity", ProviderConfigEntity.class)
                .getResultList()
                .forEach(e -> result.put(e.provider, e.toCredentials()));
        return Map.copyOf(result);
    }

    @Override
    public boolean isConfigured(String provider) {
        return em.find(ProviderConfigEntity.class, provider) != null;
    }

    @Override
    public Optional<ProviderCredentials> get(String provider, String tenancyId) {
        var tenantEntity = em.find(ProviderTenantConfigEntity.class,
            new ProviderTenantConfigKey(provider, tenancyId));
        if (tenantEntity != null) {
            return Optional.of(tenantEntity.toCredentials());
        }
        return get(provider);
    }

    @Override
    @Transactional
    public void store(String provider, String tenancyId, ProviderCredentials credentials) {
        em.merge(ProviderTenantConfigEntity.from(provider, tenancyId, credentials));
    }
}
