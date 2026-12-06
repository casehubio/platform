package io.casehub.platform.signing.pkcs11;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.util.Optional;

@ConfigMapping(prefix = "casehub.signing.pkcs11")
public interface Pkcs11SigningConfig {

    Optional<String> libraryPath();

    @WithDefault("0")
    int slot();

    Optional<String> pin();

    Optional<String> certChainPath();

    @WithDefault("PKCS12")
    String certChainType();

    Optional<String> certChainPassword();

    Optional<String> keyAlias();
}
