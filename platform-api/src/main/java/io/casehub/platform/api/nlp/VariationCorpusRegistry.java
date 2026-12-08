package io.casehub.platform.api.nlp;

import java.util.Map;
import java.util.Optional;

public interface VariationCorpusRegistry {

    void register(String name, ManagedVariationCorpus corpus);

    Optional<ManagedVariationCorpus> resolve(String name);

    Map<String, ManagedVariationCorpus> discover();

    boolean deregister(String name);
}
