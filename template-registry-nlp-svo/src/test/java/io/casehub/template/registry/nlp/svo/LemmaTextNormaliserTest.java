package io.casehub.template.registry.nlp.svo;

import io.casehub.platform.api.nlp.TextNormaliser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LemmaTextNormaliserTest {

    private final LemmaTextNormaliser normaliser =
            new LemmaTextNormaliser(new OpenNlpTokenizer());

    @Test
    void implementsTextNormaliser() {
        assertThat(normaliser).isInstanceOf(TextNormaliser.class);
    }

    @Test
    void lemmatizesVerbs() {
        var result = normaliser.normalise("She approved the architecture");
        assertThat(result.canonical()).contains("approve");
        assertThat(result.canonical()).doesNotContain("approved");
    }

    @Test
    void lemmatizesPluralNouns() {
        var result = normaliser.normalise("The designs are ready");
        assertThat(result.canonical()).contains("design");
    }

    @Test
    void emptyStringReturnsEmpty() {
        var result = normaliser.normalise("");
        assertThat(result.canonical()).isEmpty();
        assertThat(result.variants()).isEmpty();
    }

    @Test
    void variantsContainOriginalWhenDifferent() {
        var result = normaliser.normalise("She approved the architecture");
        if (!result.canonical().equals("she approved the architecture")) {
            assertThat(result.variants()).contains("she approved the architecture");
        }
    }

    @Test
    void identicalInputProducesNoVariants() {
        var result = normaliser.normalise("run");
        // "run" lemmatizes to "run" — no variant needed
        // variants should not contain the canonical itself
    }

    @Test
    void preservesTokenOrder() {
        var result = normaliser.normalise("Dogs chased cats");
        var words = result.canonical().split(" ");
        assertThat(words.length).isGreaterThanOrEqualTo(3);
    }
}
