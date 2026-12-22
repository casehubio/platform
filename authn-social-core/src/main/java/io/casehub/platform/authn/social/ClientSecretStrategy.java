package io.casehub.platform.authn.social;

@FunctionalInterface
public interface ClientSecretStrategy {
    String resolve();
}
