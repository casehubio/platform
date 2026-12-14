package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.Set;

public interface ManagedVariationCorpus extends VariationCorpus {

    boolean remove(String canonical, String surfaceForm);

    boolean removeCanonical(String canonical);

    Set<String> allCanonicals();

    Set<String> search(String query);

    Instant lastUpdated();

    default java.util.Set<String> allTemplates(String canonical)             {return java.util.Set.of();}

    default boolean removeTemplate(String canonical, String templatePattern) {return false;}

}
