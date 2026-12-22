package io.casehub.platform.authn.social.jpa;

import java.io.Serializable;
import java.util.Objects;

public class ProviderTenantConfigKey implements Serializable {
    public String provider;
    public String tenancyId;

    public ProviderTenantConfigKey() {}

    public ProviderTenantConfigKey(String provider, String tenancyId) {
        this.provider = provider;
        this.tenancyId = tenancyId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProviderTenantConfigKey that)) return false;
        return Objects.equals(provider, that.provider) && Objects.equals(tenancyId, that.tenancyId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, tenancyId);
    }
}
