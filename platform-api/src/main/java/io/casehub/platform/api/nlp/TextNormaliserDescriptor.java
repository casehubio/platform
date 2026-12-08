package io.casehub.platform.api.nlp;

import java.util.Objects;

public record TextNormaliserDescriptor(String name, String className) {

    public TextNormaliserDescriptor {
        Objects.requireNonNull(name);
        Objects.requireNonNull(className);
    }
}
