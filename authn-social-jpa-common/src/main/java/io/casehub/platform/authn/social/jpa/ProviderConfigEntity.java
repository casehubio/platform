package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.ProviderCredentials;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "authn_provider_config")
public class ProviderConfigEntity {

    @Id
    @Column(nullable = false, length = 100)
    public String provider;

    @Column(name = "client_id", nullable = false, columnDefinition = "TEXT")
    public String clientId;

    @Column(name = "client_secret", nullable = false, columnDefinition = "TEXT")
    public String clientSecret;

    @Column(name = "redirect_uri", nullable = false, columnDefinition = "TEXT")
    public String redirectUri;

    public static ProviderConfigEntity from(String provider, ProviderCredentials credentials) {
        var entity = new ProviderConfigEntity();
        entity.provider = provider;
        entity.clientId = credentials.clientId();
        entity.clientSecret = credentials.clientSecret();
        entity.redirectUri = credentials.redirectUri();
        return entity;
    }

    public ProviderCredentials toCredentials() {
        return new ProviderCredentials(clientId, clientSecret, redirectUri);
    }
}
