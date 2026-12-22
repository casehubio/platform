package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.ProviderCredentials;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "authn_provider_config_tenant")
@IdClass(ProviderTenantConfigKey.class)
public class ProviderTenantConfigEntity {

    @Id
    @Column(nullable = false, length = 100)
    public String provider;

    @Id
    @Column(name = "tenancy_id", nullable = false, length = 100)
    public String tenancyId;

    @Column(name = "client_id", nullable = false, columnDefinition = "TEXT")
    public String clientId;

    @Column(name = "client_secret", nullable = false, columnDefinition = "TEXT")
    public String clientSecret;

    @Column(name = "redirect_uri", columnDefinition = "TEXT")
    public String redirectUri;

    @Column(name = "tenant_id", columnDefinition = "TEXT")
    public String tenantId;

    public static ProviderTenantConfigEntity from(String provider, String tenancyId,
                                                    ProviderCredentials credentials) {
        var entity = new ProviderTenantConfigEntity();
        entity.provider = provider;
        entity.tenancyId = tenancyId;
        entity.clientId = credentials.clientId();
        entity.clientSecret = credentials.clientSecret();
        entity.redirectUri = credentials.redirectUri();
        entity.tenantId = credentials.tenantId();
        return entity;
    }

    public ProviderCredentials toCredentials() {
        return new ProviderCredentials(clientId, clientSecret, redirectUri, tenantId);
    }
}
