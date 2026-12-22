package io.casehub.platform.authn.social;

import java.util.Objects;

public record StaticClientSecret(String secret) implements ClientSecretStrategy {
    public StaticClientSecret {
        Objects.requireNonNull(secret, "secret");
    }

    @Override
    public String resolve() {
        return secret;
    }
}
