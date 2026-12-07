package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NormalisationChainTest {

    @Test
    void emptyChainReturnsInputUnchanged() {
        var chain = new NormalisationChain(List.of());
        var result = chain.normalise("Hello World");
        assertEquals("Hello World", result.canonical());
        assertTrue(result.variants().isEmpty());
    }

    @Test
    void singleStageApplied() {
        TextNormaliser lower = text -> new NormalisedText(text.toLowerCase(), Set.of());
        var chain = new NormalisationChain(List.of(lower));
        var result = chain.normalise("Hello World");
        assertEquals("hello world", result.canonical());
    }

    @Test
    void stagesAppliedInSequence() {
        TextNormaliser lower = text -> new NormalisedText(text.toLowerCase(), Set.of());
        TextNormaliser trim = text -> new NormalisedText(text.trim(), Set.of());
        var chain = new NormalisationChain(List.of(trim, lower));
        var result = chain.normalise("  Hello  ");
        assertEquals("hello", result.canonical());
    }

    @Test
    void variantsAccumulatedFromAllStages() {
        TextNormaliser stage1 = text -> new NormalisedText(text.toLowerCase(), Set.of("VARIANT_A"));
        TextNormaliser stage2 = text -> new NormalisedText(text.replace(" ", "-"), Set.of("VARIANT_B"));
        var chain = new NormalisationChain(List.of(stage1, stage2));
        var result = chain.normalise("Hello World");
        assertEquals("hello-world", result.canonical());
        assertTrue(result.variants().containsAll(Set.of("VARIANT_A", "VARIANT_B")));
    }

    @Test
    void canonicalFedForwardBetweenStages() {
        TextNormaliser append1 = text -> new NormalisedText(text + "_a", Set.of());
        TextNormaliser append2 = text -> new NormalisedText(text + "_b", Set.of());
        var chain = new NormalisationChain(List.of(append1, append2));
        var result = chain.normalise("x");
        assertEquals("x_a_b", result.canonical());
    }

    @Test
    void varargConstructor() {
        TextNormaliser lower = text -> new NormalisedText(text.toLowerCase(), Set.of());
        var chain = new NormalisationChain(lower);
        var result = chain.normalise("HELLO");
        assertEquals("hello", result.canonical());
    }

    @Test
    void implementsTextNormaliser() {
        TextNormaliser chain = new NormalisationChain(List.of());
        assertInstanceOf(TextNormaliser.class, chain);
    }

    @Test
    void duplicateVariantsDeduped() {
        TextNormaliser stage1 = text -> new NormalisedText(text, Set.of("dup"));
        TextNormaliser stage2 = text -> new NormalisedText(text, Set.of("dup"));
        var chain = new NormalisationChain(List.of(stage1, stage2));
        var result = chain.normalise("x");
        assertEquals(Set.of("dup"), result.variants());
    }

    @Test
    void nullStagesListRejected() {
        assertThrows(NullPointerException.class, () -> new NormalisationChain((List<TextNormaliser>) null));
    }
}
