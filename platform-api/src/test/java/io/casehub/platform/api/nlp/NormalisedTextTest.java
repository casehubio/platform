package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NormalisedTextTest {

    @Test
    void canonicalAndVariants() {
        var text = new NormalisedText("run", Set.of("running", "ran"));
        assertEquals("run", text.canonical());
        assertEquals(Set.of("running", "ran"), text.variants());
    }

    @Test
    void emptyVariants() {
        var text = new NormalisedText("hello", Set.of());
        assertEquals("hello", text.canonical());
        assertTrue(text.variants().isEmpty());
    }

    @Test
    void variantsAreDefensivelyCopied() {
        var mutable = new HashSet<>(Set.of("a", "b"));
        var text = new NormalisedText("x", mutable);
        mutable.add("c");
        assertEquals(Set.of("a", "b"), text.variants());
    }

    @Test
    void variantsAreUnmodifiable() {
        var text = new NormalisedText("x", Set.of("a"));
        assertThrows(UnsupportedOperationException.class, () -> text.variants().add("b"));
    }

    @Test
    void nullCanonicalRejected() {
        assertThrows(NullPointerException.class, () -> new NormalisedText(null, Set.of()));
    }

    @Test
    void nullVariantsRejected() {
        assertThrows(NullPointerException.class, () -> new NormalisedText("x", null));
    }

    @Test
    void textNormaliserLambda() {
        TextNormaliser identity = text -> new NormalisedText(text, Set.of());
        var result = identity.normalise("Hello World");
        assertEquals("Hello World", result.canonical());
        assertTrue(result.variants().isEmpty());
    }
}
