package io.casehub.platform.authn.social.jpa;

import java.io.Serializable;
import java.util.Objects;

public class OAuthTokenId implements Serializable {

    public String actorId;
    public String provider;
    public String tenancyId;
    public String name;

    public OAuthTokenId() {}

    public OAuthTokenId(String actorId, String provider, String tenancyId) {
        this(actorId, provider, tenancyId, "default");
    }

    public OAuthTokenId(String actorId, String provider, String tenancyId, String name) {
        this.actorId   = actorId;
        this.provider  = provider;
        this.tenancyId = tenancyId;
        this.name      = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {return true;}
        if (!(o instanceof OAuthTokenId that)) {return false;}
        return Objects.equals(actorId, that.actorId)
               && Objects.equals(provider, that.provider)
               && Objects.equals(tenancyId, that.tenancyId)
               && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(actorId, provider, tenancyId, name);
    }
}
