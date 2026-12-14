package io.casehub.platform.nlp;

import io.casehub.platform.api.nlp.ManagedVariationCorpus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryManagedVariationCorpusTest {

    private InMemoryManagedVariationCorpus corpus;

    @BeforeEach
    void setUp() {
        corpus = new InMemoryManagedVariationCorpus();
    }

    @Test
    void implementsManagedVariationCorpus() {
        assertThat(corpus).isInstanceOf(ManagedVariationCorpus.class);
    }

    @Test
    void registerAndLookup() {
        corpus.register("hello", Set.of("hi", "hey"));
        assertThat(corpus.lookup("hi")).contains("hello");
        assertThat(corpus.lookup("hey")).contains("hello");
        assertThat(corpus.lookup("hello")).contains("hello");
    }

    @Test
    void lookupUnknownReturnsEmpty() {
        assertThat(corpus.lookup("unknown")).isEmpty();
    }

    @Test
    void variationsOf() {
        corpus.register("hello", Set.of("hi", "hey"));
        assertThat(corpus.variationsOf("hello")).containsExactlyInAnyOrder("hi", "hey");
    }

    @Test
    void variationsOfUnknownReturnsEmpty() {
        assertThat(corpus.variationsOf("unknown")).isEmpty();
    }

    @Test
    void size() {
        corpus.register("hello", Set.of("hi"));
        corpus.register("goodbye", Set.of("bye"));
        assertThat(corpus.size()).isEqualTo(2);
    }

    @Test
    void registerMergesVariations() {
        corpus.register("hello", Set.of("hi"));
        corpus.register("hello", Set.of("hey"));
        assertThat(corpus.variationsOf("hello")).containsExactlyInAnyOrder("hi", "hey");
    }

    @Test
    void removeSurfaceForm() {
        corpus.register("hello", Set.of("hi", "hey"));
        assertThat(corpus.remove("hello", "hi")).isTrue();
        assertThat(corpus.lookup("hi")).isEmpty();
        assertThat(corpus.lookup("hey")).contains("hello");
    }

    @Test
    void removeNonexistentReturnsFalse() {
        assertThat(corpus.remove("hello", "hi")).isFalse();
    }

    @Test
    void removeCanonical() {
        corpus.register("hello", Set.of("hi", "hey"));
        assertThat(corpus.removeCanonical("hello")).isTrue();
        assertThat(corpus.lookup("hi")).isEmpty();
        assertThat(corpus.lookup("hello")).isEmpty();
        assertThat(corpus.size()).isEqualTo(0);
    }

    @Test
    void allCanonicals() {
        corpus.register("hello", Set.of("hi"));
        corpus.register("goodbye", Set.of("bye"));
        assertThat(corpus.allCanonicals()).containsExactlyInAnyOrder("hello", "goodbye");
    }

    @Test
    void searchFindsCanonicals() {
        corpus.register("hello world", Set.of("hi"));
        assertThat(corpus.search("hello")).contains("hello world");
    }

    @Test
    void searchFindsSurfaceForms() {
        corpus.register("hello", Set.of("good morning"));
        assertThat(corpus.search("morning")).contains("good morning");
    }

    @Test
    void searchIsCaseInsensitive() {
        corpus.register("Hello", Set.of("HI"));
        assertThat(corpus.search("hello")).contains("Hello");
        assertThat(corpus.search("hi")).contains("HI");
    }

    @Test
    void lastUpdatedNullInitially() {
        assertThat(corpus.lastUpdated()).isNull();
    }

    @Test
    void lastUpdatedAfterRegister() {
        corpus.register("hello", Set.of("hi"));
        assertThat(corpus.lastUpdated()).isNotNull();
    }

    @Test
    void lastUpdatedAfterRemove() {
        corpus.register("hello", Set.of("hi"));
        var afterRegister = corpus.lastUpdated();
        corpus.remove("hello", "hi");
        assertThat(corpus.lastUpdated()).isAfterOrEqualTo(afterRegister);
    }

    @Test
    void registerTemplateAndLookup() {
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));

        var result = corpus.lookupWithTemplates("Transfer £50 from savings to current");
        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch.class);
        var tmatch = (io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch) result.get();
        assertThat(tmatch.canonical()).isEqualTo("transfer-funds");
        assertThat(tmatch.extractedFields()).containsEntry("amount", "£50");
        assertThat(tmatch.extractedFields()).containsEntry("source", "savings");
        assertThat(tmatch.extractedFields()).containsEntry("target", "current");
    }

    @Test
    void literalMatchTakesPrecedenceOverTemplate() {
        corpus.register("transfer-funds", Set.of("Transfer £100 from A to B"));
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));

        var result = corpus.lookupWithTemplates("Transfer £100 from A to B");
        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(io.casehub.platform.api.nlp.VariationLookupResult.LiteralMatch.class);
    }

    @Test
    void templateMatchWhenNoLiteral() {
        corpus.register("transfer-funds", Set.of("Transfer £100 from A to B"));
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));

        var result = corpus.lookupWithTemplates("Transfer £250 from C to D");
        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch.class);
    }

    @Test
    void allTemplatesReturnsRegisteredPatterns() {
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        assertThat(corpus.allTemplates("transfer-funds"))
                .containsExactly("Transfer {amount} from {source} to {target}");
    }

    @Test
    void removeTemplateRemovesIt() {
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));
        assertThat(corpus.removeTemplate("transfer-funds",
                                         "Transfer {amount} from {source} to {target}")).isTrue();
        assertThat(corpus.allTemplates("transfer-funds")).isEmpty();
    }

    @Test
    void prefersMoreSpecificTemplate() {
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} to {target}",
                                java.util.Map.of("amount", "MONEY", "target", "TEXT"));
        corpus.registerTemplate("transfer-funds",
                                "Transfer {amount} from {source} to {target}",
                                java.util.Map.of("amount", "MONEY", "source", "TEXT", "target", "TEXT"));

        var result = corpus.lookupWithTemplates("Transfer £100 from savings to current");
        assertThat(result).isPresent();
        var tmatch = (io.casehub.platform.api.nlp.VariationLookupResult.TemplateMatch) result.get();
        assertThat(tmatch.extractedFields()).hasSize(3);
    }
}
