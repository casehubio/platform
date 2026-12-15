package io.casehub.platform.api.nlp;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public interface ManagedVariationCorpus extends VariationCorpus {

    boolean remove(String canonical, String surfaceForm);

    boolean removeCanonical(String canonical);

    Set<String> allCanonicals();

    Set<String> search(String query);

    Instant lastUpdated();

    default void register(String canonical, Set<String> variations, String source) {
        register(canonical, variations);
    }

    default void register(String canonical, Set<String> variations,
                          VariationSource source, String origin) {
        register(canonical, variations);
    }

    default List<VariationHitStats> hitStats(String canonical) {
        return List.of();
    }

    default long totalHits() {
        return 0L;
    }

    default Set<String> allTemplates(String canonical) {
        return Set.of();
    }

    default boolean removeTemplate(String canonical, String templatePattern) {
        return false;
    }

    default List<TemplateDetail> templateDetailsOf(String canonical) {
        return List.of();
    }

    default List<VariationDetail> variationDetailsOf(String canonical) {
        return List.of();
    }
}
