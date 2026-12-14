package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.CaseFoldingTextNormaliser;
import io.casehub.platform.api.nlp.TextNormaliser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VariationCorpusServiceTest {

    private DefaultVariationCorpusRegistry registry;
    private VariationCorpusService service;
    private InMemoryManagedVariationCorpus corpus;

    @BeforeEach
    void setUp() {
        registry = new DefaultVariationCorpusRegistry();
        corpus = new InMemoryManagedVariationCorpus();
        corpus.register("hello", Set.of("hi", "hey"));
        registry.register("test", corpus);

        List<TextNormaliser> normalisers = List.of(new CaseFoldingTextNormaliser());
        service = new VariationCorpusService(registry, normalisers);
    }

    @Test
    void listCorpora() {
        var result = service.listCorpora();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("test");
        assertThat(result.get(0).size()).isEqualTo(1);
    }

    @Test
    void listVariations() {
        var result = service.listVariations("test", Optional.empty(), Optional.empty());
        assertThat(result).hasSize(1);
        assertThat(result.get(0).canonical()).isEqualTo("hello");
        assertThat(result.get(0).variations()).containsExactlyInAnyOrder("hi", "hey");
    }

    @Test
    void listVariationsWithPrefix() {
        corpus.register("goodbye", Set.of("bye"));
        var result = service.listVariations("test", Optional.of("hel"), Optional.empty());
        assertThat(result).hasSize(1);
        assertThat(result.get(0).canonical()).isEqualTo("hello");
    }

    @Test
    void listVariationsWithLimit() {
        corpus.register("goodbye", Set.of("bye"));
        var result = service.listVariations("test", Optional.empty(), Optional.of(1));
        assertThat(result).hasSize(1);
    }

    @Test
    void searchVariations() {
        var result = service.searchVariations("test", "hey");
        assertThat(result).isNotEmpty();
    }

    @Test
    void registerVariation() {
        var result = service.registerVariation("test", "hello", "howdy");
        assertThat(result.canonical()).isEqualTo("hello");
        assertThat(result.variations()).contains("howdy");
        assertThat(corpus.lookup("howdy")).contains("hello");
    }

    @Test
    void removeVariation() {
        assertThat(service.removeVariation("test", "hello", "hi")).isTrue();
        assertThat(corpus.lookup("hi")).isEmpty();
    }

    @Test
    void corpusStats() {
        var stats = service.corpusStats("test");
        assertThat(stats.name()).isEqualTo("test");
        assertThat(stats.size()).isEqualTo(1);
        assertThat(stats.totalVariationCount()).isEqualTo(2);
    }

    @Test
    void listNormalisers() {
        var result = service.listNormalisers();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).className()).isEqualTo("CaseFoldingTextNormaliser");
    }

    @Test
    void normalise() {
        var result = service.normalise("HELLO World");
        assertThat(result.canonical()).isEqualTo("hello world");
    }

    @Test
    void unknownCorpusThrows() {
        assertThatThrownBy(() -> service.corpusStats("nonexistent"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hitStatsReturnsPerEntryStats() {
        corpus.lookup("hi");
        corpus.lookup("hi");

        var stats = service.hitStats("test", "hello");
        assertThat(stats).isNotEmpty();
        var hiStat = stats.stream().filter(s -> s.surfaceForm().equals("hi")).findFirst().orElseThrow();
        assertThat(hiStat.hitCount()).isEqualTo(2);
        assertThat(hiStat.canonical()).isEqualTo("hello");
    }

    @Test
    void staleVariationsReturnsUnusedEntries() {
        var pastClock = java.time.Clock.fixed(
                java.time.Instant.now().minus(java.time.Duration.ofDays(31)),
                java.time.ZoneOffset.UTC);
        var oldCorpus = new InMemoryManagedVariationCorpus(pastClock);
        oldCorpus.register("hello", Set.of("hi", "hey"));
        registry.register("old", oldCorpus);

        var stale = service.staleVariations("old", 30);
        assertThat(stale).hasSize(3); // "hello" (canonical), "hi", "hey"
    }

    @Test
    void corpusStatsIncludesTotalHits() {
        corpus.lookup("hi");
        corpus.lookup("hey");
        corpus.lookup("hi");

        var stats = service.corpusStats("test");
        assertThat(stats.totalHits()).isEqualTo(3);
    }

    @Test
    void registerVariationUsesManualSource() {
        service.registerVariation("test", "hello", "howdy");
        var stats     = service.hitStats("test", "hello");
        var howdyStat = stats.stream().filter(s -> s.surfaceForm().equals("howdy")).findFirst().orElseThrow();
        assertThat(howdyStat.source()).isEqualTo("MANUAL");
    }
}
