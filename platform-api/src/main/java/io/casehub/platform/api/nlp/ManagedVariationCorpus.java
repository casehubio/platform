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

    default java.util.List<TemplateDetail> templateDetailsOf(String canonical) {
        return java.util.List.of();
    }


    default java.util.List<VariationDetail> variationDetailsOf(String canonical) {
        return java.util.List.of();
    }

    default void register(String canonical, java.util.Set<String> variations,
                          VariationSource source, String origin) {
        register(canonical, variations);
    }


}
