package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusApiContractTest {

    private final VariationCorpusApi stub = new VariationCorpusApi() {
        @Override public List<CorpusDescriptor> listCorpora() { return List.of(); }
        @Override public List<VariationEntry> listVariations(String c, Optional<String> p, Optional<Integer> l) { return List.of(); }
        @Override public List<VariationEntry> searchVariations(String c, String q) { return List.of(); }
        @Override public VariationEntry registerVariation(String c, String can, String sf) { return new VariationEntry(can, Set.of(sf)); }
        @Override public boolean removeVariation(String c, String can, String sf) { return false; }
        @Override public CorpusStats corpusStats(String c) { return new CorpusStats(c, 0, 0, 0, null, 0L); }
        @Override public List<TextNormaliserDescriptor> listNormalisers() { return List.of(); }
        @Override public NormalisedText normalise(String t) { return new NormalisedText(t, Set.of()); }
        @Override public List<VariationHitStats> hitStats(String c, String can) { return List.of(); }
        @Override public List<VariationHitStats> staleVariations(String c, int d) { return List.of(); }
    };

    @Test
    void defaultListManagedVariationsReturnsEmpty() {
        assertTrue(stub.listManagedVariations("c", Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty()).isEmpty());
    }

    @Test
    void defaultListTemplatesReturnsEmpty() {
        assertTrue(stub.listTemplates("c", "intent").isEmpty());
    }

    @Test
    void defaultRegisterTemplateReturnsNull() {
        assertNull(stub.registerTemplate("c", "intent", "pattern", Map.of()));
    }

    @Test
    void defaultRemoveTemplateReturnsFalse() {
        assertFalse(stub.removeTemplate("c", "intent", "pattern"));
    }

    @Test
    void defaultImportVariationsReturnsZeroes() {
        var result = stub.importVariations("c", List.of(), VariationSource.IMPORTED, Optional.empty());
        assertEquals(0, result.total());
    }
}
