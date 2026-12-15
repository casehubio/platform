package io.casehub.platform.api.nlp;

import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.PlatformMutation;
import io.casehub.platform.api.mcp.PlatformQuery;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@McpDomain("variation-corpus")
public interface VariationCorpusApi {

    @PlatformQuery("List all registered variation corpora with stats")
    List<CorpusDescriptor> listCorpora();

    @PlatformQuery("Browse variations in a corpus, optionally filtered by prefix")
    List<VariationEntry> listVariations(String corpus, Optional<String> prefix, Optional<Integer> limit);

    @PlatformQuery("Search for surface forms matching a query")
    List<VariationEntry> searchVariations(String corpus, String query);

    @PlatformMutation("Register a surface form variation for a canonical entry")
    VariationEntry registerVariation(String corpus, String canonical, String surfaceForm);

    @PlatformMutation("Remove a surface form variation from a canonical entry")
    boolean removeVariation(String corpus, String canonical, String surfaceForm);

    @PlatformQuery("Get detailed statistics for a corpus")
    CorpusStats corpusStats(String corpus);

    @PlatformQuery("List active TextNormaliser chain configuration")
    List<TextNormaliserDescriptor> listNormalisers();

    @PlatformQuery("Preview normalisation result for input text")
    NormalisedText normalise(String text);

    @PlatformQuery("Per-variation hit statistics for a canonical entry")
    List<VariationHitStats> hitStats(String corpus, String canonical);

    @PlatformQuery("List variations unused after threshold days")
    List<VariationHitStats> staleVariations(String corpus, int thresholdDays);

    @PlatformQuery("List variations with provenance metadata")
    default List<ManagedVariationEntry> listManagedVariations(
            String corpus, Optional<String> canonical,
            Optional<VariationSource> sourceFilter,
            Optional<Integer> offset, Optional<Integer> limit) {
        return List.of();
    }

    @PlatformQuery("List parameterised templates for a canonical entry")
    default List<TemplateDetail> listTemplates(String corpus, String canonical) {
        return List.of();
    }

    @PlatformMutation("Register a parameterised template")
    default TemplateDetail registerTemplate(String corpus, String canonical,
                                            String pattern, Map<String, String> fieldTypes) {
        return null;
    }

    @PlatformMutation("Remove a parameterised template")
    default boolean removeTemplate(String corpus, String canonical, String pattern) {
        return false;
    }

    @PlatformMutation("Import variations from structured data")
    default BulkImportResult importVariations(String corpus,
                                              List<VariationEntry> entries,
                                              VariationSource source, Optional<Boolean> force) {
        return new BulkImportResult(0, 0, 0, 0, 0, List.of());
    }

    @PlatformQuery("List dead variations with zero hits past threshold")
    default List<VariationDetail> deadVariations(String corpus,
                                                  Optional<Integer> thresholdDays) {
        return List.of();
    }
}
