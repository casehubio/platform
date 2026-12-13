package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class PolitenessTextNormaliserTest {

    private final PolitenessTextNormaliser normaliser =
            PolitenessTextNormaliser.withDefaultPatterns();

    // --- PolitenessResult null contract ---

    @Test
    void politenessResultNullDegreeRejected() {
        assertThrows(NullPointerException.class,
                () -> new PolitenessResult(null, "text"));
    }

    @Test
    void politenessResultNullCanonicalRejected() {
        assertThrows(NullPointerException.class,
                () -> new PolitenessResult(PolitenesDegree.DIRECT, null));
    }

    // --- DIRECT ---

    @Test
    void directInputCanonicalUnchanged() {
        var result = normaliser.normalise("approve this");
        assertEquals("approve this", result.canonical());
    }

    @Test
    void directInputVariantsEmpty() {
        var result = normaliser.normalise("approve this");
        assertTrue(result.variants().isEmpty());
    }

    @Test
    void directDegreeClassified() {
        assertEquals(PolitenesDegree.DIRECT, normaliser.analyse("approve this").degree());
    }

    // --- POLITE: please ---

    @Test
    void pleaseStripped() {
        assertEquals("approve this", normaliser.normalise("please approve this").canonical());
    }

    @Test
    void pleaseDegreeIsPolite() {
        assertEquals(PolitenesDegree.POLITE, normaliser.analyse("please approve this").degree());
    }

    @Test
    void pleaseOriginalInVariants() {
        var result = normaliser.normalise("please approve this");
        assertTrue(result.variants().contains("please approve this"),
                "expected hedged original in variants but got: " + result.variants());
    }

    // --- POLITE: could you ---

    @Test
    void couldYouStripped() {
        assertEquals("approve this", normaliser.normalise("could you approve this").canonical());
    }

    @Test
    void couldYouDegreeIsPolite() {
        assertEquals(PolitenesDegree.POLITE, normaliser.analyse("could you approve this").degree());
    }

    // --- POLITE: would you ---

    @Test
    void wouldYouStripped() {
        assertEquals("approve this", normaliser.normalise("would you approve this").canonical());
    }

    @Test
    void wouldYouDegreeIsPolite() {
        assertEquals(PolitenesDegree.POLITE, normaliser.analyse("would you approve this").degree());
    }

    // --- normalise/analyse consistency ---

    @Test
    void normaliseAndAnalyseCanonicalConsistent() {
        String input = "please approve this";
        assertEquals(normaliser.normalise(input).canonical(),
                     normaliser.analyse(input).canonical());
    }
}
