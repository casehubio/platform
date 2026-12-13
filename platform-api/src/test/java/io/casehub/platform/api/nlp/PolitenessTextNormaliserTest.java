package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
// --- DEFERENTIAL: could you possibly ---

    @Test
    void couldYouPossiblyStripped() {
        assertEquals("approve this",
                     normaliser.normalise("could you possibly approve this").canonical());
    }

    @Test
    void couldYouPossiblyDegreeIsDeferential() {
        assertEquals(PolitenesDegree.DEFERENTIAL,
                     normaliser.analyse("could you possibly approve this").degree());
    }

// --- DEFERENTIAL: I'd appreciate if ---

    @Test
    void iAppreciateIfStripped() {
        assertEquals("approve this",
                     normaliser.normalise("I'd appreciate it if you could approve this").canonical());
    }

    @Test
    void iAppreciateIfDegreeIsDeferential() {
        assertEquals(PolitenesDegree.DEFERENTIAL,
                     normaliser.analyse("I'd appreciate it if you could approve this").degree());
    }

// --- DEFERENTIAL: would you mind (gerund preserved) ---

    @Test
    void wouldYouMindGerundStripped() {
        assertEquals("approving this",
                     normaliser.normalise("would you mind approving this").canonical());
    }

    @Test
    void wouldYouMindDegreeIsDeferential() {
        assertEquals(PolitenesDegree.DEFERENTIAL,
                     normaliser.analyse("would you mind approving this").degree());
    }

// --- EXCESSIVE ---

    @Test
    void excessiveMultiLayerStripped() {
        assertEquals("approve this",
                     normaliser.normalise(
                             "it would be terribly nice if you could possibly approve this").canonical());
    }

    @Test
    void excessiveDegreeIsExcessive() {
        assertEquals(PolitenesDegree.EXCESSIVE,
                     normaliser.analyse(
                             "it would be terribly nice if you could possibly approve this").degree());
    }

// --- DEFERENTIAL does NOT false-positive on POLITE prefix ---

    @Test
    void couldYouDoesNotMatchCouldYouPossiblyPattern() {
        assertEquals(PolitenesDegree.POLITE,
                     normaliser.analyse("could you approve this").degree());
    }

// --- Case insensitivity ---

    @Test
    void caseInsensitiveMatchingPolite() {
        assertEquals("approve this",
                     normaliser.normalise("Could You Approve This").canonical());
    }

    @Test
    void caseInsensitiveMatchingExcessive() {
        assertEquals(PolitenesDegree.EXCESSIVE,
                     normaliser.analyse(
                             "IT WOULD BE TERRIBLY NICE IF YOU COULD POSSIBLY APPROVE THIS").degree());
    }

// --- Custom patterns ---

    @Test
    void customPatternHonoured() {
        var custom = new PolitenessTextNormaliser(List.of(
                new PolitenessTextNormaliser.HedgePattern(
                        Pattern.compile("kindly\\s+(?<core>.+)", Pattern.CASE_INSENSITIVE),
                        PolitenesDegree.POLITE)));
        var result = custom.normalise("kindly approve this");
        assertEquals("approve this", result.canonical());
        assertEquals(PolitenesDegree.POLITE, custom.analyse("kindly approve this").degree());
    }

// --- Null input ---

    @Test
    void normaliseNullThrowsNpe() {
        assertThrows(NullPointerException.class, () -> normaliser.normalise(null));
    }

    @Test
    void analyseNullThrowsNpe() {
        assertThrows(NullPointerException.class, () -> normaliser.analyse(null));
    }

// --- Empty input ---

    @Test
    void emptyInputIsDirectWithEmptyCanonical() {
        var result = normaliser.normalise("");
        assertEquals("", result.canonical());
        assertTrue(result.variants().isEmpty());
        assertEquals(PolitenesDegree.DIRECT, normaliser.analyse("").degree());
    }

// --- Already-lowercase variant not empty when hedging stripped ---

    @Test
    void alreadyLowercaseInputVariantIncludesOriginal() {
        var result = normaliser.normalise("please approve this");
        assertFalse(result.variants().isEmpty(),
                    "expected original hedged phrasing in variants");
        assertTrue(result.variants().contains("please approve this"));
    }

// --- withDefaultPatterns() returns singleton ---

    @Test
    void withDefaultPatternsSingleton() {
        assertSame(PolitenessTextNormaliser.withDefaultPatterns(),
                   PolitenessTextNormaliser.withDefaultPatterns());
    }
// --- HedgePattern null contract ---

    @Test
    void hedgePatternNullRegexRejected() {
        assertThrows(NullPointerException.class,
                     () -> new PolitenessTextNormaliser.HedgePattern(null, PolitenesDegree.POLITE));
    }

    @Test
    void hedgePatternNullDegreeRejected() {
        assertThrows(NullPointerException.class,
                     () -> new PolitenessTextNormaliser.HedgePattern(
                             Pattern.compile("test"), null));
    }


}
