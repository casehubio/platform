package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.BulkImportResult;
import io.casehub.platform.api.nlp.ManagedVariationEntry;
import io.casehub.platform.api.nlp.PendingVariationHandler;
import io.casehub.platform.api.nlp.TemplateDetail;
import io.casehub.platform.api.nlp.VariationEntry;
import io.casehub.platform.api.nlp.VariationSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VariationCorpusServiceManagementTest {

    private DefaultVariationCorpusRegistry registry;
    private VariationCorpusService service;

    @BeforeEach
    void setUp() {
        registry = new DefaultVariationCorpusRegistry();
        PendingVariationHandler handler = v ->
            registry.resolve(v.corpus()).ifPresent(c ->
                c.register(v.canonical(), Set.of(v.surfaceForm()), v.source(), v.origin()));
        service = new VariationCorpusService(registry, List.of(), handler);

        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello", "hi"), VariationSource.CONFIRMED, "user-1");
        corpus.register("farewell", Set.of("bye"), VariationSource.GENERATED, null);
        registry.register("test", corpus);
    }

    @Test
    void listManagedVariationsReturnsMetadata() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(2, entries.size());
        var greet = entries.stream().filter(e -> e.canonical().equals("greet")).findFirst().orElseThrow();
        assertEquals(2, greet.variations().size());
        assertTrue(greet.variations().stream().allMatch(d -> d.source() == VariationSource.CONFIRMED));
    }

    @Test
    void listManagedVariationsFilterByCanonical() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.of("greet"), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(1, entries.size());
        assertEquals("greet", entries.get(0).canonical());
    }

    @Test
    void listManagedVariationsFilterBySource() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.of(VariationSource.GENERATED),
            Optional.empty(), Optional.empty());
        assertEquals(1, entries.size());
        assertEquals("farewell", entries.get(0).canonical());
    }

    @Test
    void listManagedVariationsPagination() {
        List<ManagedVariationEntry> entries = service.listManagedVariations(
            "test", Optional.empty(), Optional.empty(), Optional.of(0), Optional.of(1));
        assertEquals(1, entries.size());
    }

    @Test
    void listTemplatesReturnsDetails() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.registerTemplate("transfer", "Transfer {amount} to {target}",
            Map.of("amount", "MONEY", "target", "NAME"));
        registry.register("tmpl-test", corpus);

        List<TemplateDetail> templates = service.listTemplates("tmpl-test", "transfer");
        assertEquals(1, templates.size());
        assertEquals("Transfer {amount} to {target}", templates.get(0).pattern());
        assertEquals("MONEY", templates.get(0).fieldTypes().get("amount"));
    }

    @Test
    void registerTemplateReturnsDetail() {
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("tmpl-test2", corpus);

        TemplateDetail detail = service.registerTemplate("tmpl-test2", "transfer",
            "Transfer {amount}", Map.of("amount", "MONEY"));
        assertNotNull(detail);
        assertEquals("transfer", detail.canonical());
        assertEquals("Transfer {amount}", detail.pattern());
    }

    @Test
    void removeTemplateDelegate() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.registerTemplate("transfer", "Transfer {amount}", Map.of("amount", "MONEY"));
        registry.register("tmpl-test3", corpus);

        assertTrue(service.removeTemplate("tmpl-test3", "transfer", "Transfer {amount}"));
        assertFalse(service.removeTemplate("tmpl-test3", "transfer", "Transfer {amount}"));
    }

    @Test
    void importVariationsRegistersAll() {
        var corpus = new InMemoryManagedVariationCorpus();
        registry.register("import-test", corpus);

        var entries = List.of(
            new VariationEntry("greet", Set.of("hello", "hi")),
            new VariationEntry("farewell", Set.of("bye")));

        BulkImportResult result = service.importVariations("import-test", entries,
            VariationSource.IMPORTED, Optional.empty());

        assertEquals(3, result.total());
        assertEquals(3, result.registered());
        assertEquals(0, result.pending());
        assertEquals(0, result.duplicates());
    }

    @Test
    void importVariationsSkipsDuplicates() {
        var corpus = new InMemoryManagedVariationCorpus();
        corpus.register("greet", Set.of("hello"));
        registry.register("import-dup-test", corpus);

        var entries = List.of(new VariationEntry("greet", Set.of("hello", "hi")));

        BulkImportResult result = service.importVariations("import-dup-test", entries,
            VariationSource.IMPORTED, Optional.empty());

        assertEquals(2, result.total());
        assertEquals(1, result.registered());
        assertEquals(1, result.duplicates());
    }
}
