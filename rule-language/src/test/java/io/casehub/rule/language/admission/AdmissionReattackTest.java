package io.casehub.rule.language.admission;

import io.casehub.rule.language.ClauseChecker;
import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.LexiconBuilder;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.ClauseResult;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.variation.AdmissionCheckResult;
import io.casehub.rule.language.api.variation.Variation;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class AdmissionReattackTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;
    static ClauseChecker checker;

    @BeforeAll
    static void setUp() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
        checker = ClauseChecker.forModel(billing);
    }

    static Stream<Arguments> unsafeVariations() {
        return Stream.of(
                // W1 pattern: noun in pattern dropped by binding
                Arguments.of("W1-drop-noun",
                        "W1-test [billing] HAS: <owner:thing> has a customer whose total is <v:number> => thing = a <v> invoice",
                        "g"),

                // W3 pattern: binding introduces pronoun not in pattern
                Arguments.of("W3-pronoun",
                        "W3-test [billing] GT: is over <v:money> => property = his total",
                        "i"),

                // W5 pattern: type substitution changes relation (overgeneralization)
                Arguments.of("W5-overgeneralize",
                        "W5-test [billing] HAS: <thing:thing> has <other:thing>\n"
                                + "    origin: the customer has an invoice",
                        "h")
        );
    }

    @ParameterizedTest(name = "{0} → refused by check {2}")
    @MethodSource("unsafeVariations")
    void knownUnsafePatternsAreRefused(String label, String variationBlock, String expectedCheckId) {
        Variation v = VariationParser.parse(variationBlock);
        AdmissionCheckResult result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);

        assertInstanceOf(AdmissionCheckResult.Refused.class, result,
                label + " should be refused but was admitted");
        var refused = (AdmissionCheckResult.Refused) result;
        assertEquals(expectedCheckId, refused.checkId(),
                label + " should be caught by check " + expectedCheckId);
    }

    static Stream<Arguments> safeVariations() {
        return Stream.of(
                // Property comparison — no overgeneralization, type-specific property
                Arguments.of("safe-property",
                        "safe-prop [billing] GT: <thing:thing> total is over <value:money>\n"
                                + "    origin: the invoice total is over $10,000"),

                // State check — enum value is type-specific
                Arguments.of("safe-state",
                        "safe-state [billing] EQ: <thing:thing> status is <s:state>\n"
                                + "    origin: the invoice status is overdue"),

                // Date comparison — definite date property phrase
                Arguments.of("safe-date",
                        "safe-date [billing] AFTER: <date:date> is after <date2:date>\n"
                                + "    origin: the invoice due date is after the customer last payment date")
        );
    }

    @ParameterizedTest(name = "{0} → admitted")
    @MethodSource("safeVariations")
    void safeVariationsAreAdmitted(String label, String variationBlock) {
        Variation v = VariationParser.parse(variationBlock);
        AdmissionCheckResult result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);

        assertInstanceOf(AdmissionCheckResult.Admitted.class, result,
                label + " should be admitted but was refused: " + result);
    }

    @Test
    void pipelineRefusesIndefiniteDateFiller() {
        // W4 pattern: "a payment" in a date slot
        String block = "W4-test [billing] AGO_GT: more than <d:duration> (have|has) passed since <date:date>\n"
                + "    origin: more than 90 days have passed since a payment";
        Variation v = VariationParser.parse(block);
        AdmissionCheckResult result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);

        assertInstanceOf(AdmissionCheckResult.Refused.class, result,
                "W4: indefinite thing in DATE slot should be refused");
        assertEquals("d", ((AdmissionCheckResult.Refused) result).checkId());
    }

    @Test
    void pipelineAdmitsDefiniteDateFiller() {
        // Same pattern but with valid date filler
        String block = "W4-safe [billing] AGO_GT: more than <d:duration> (have|has) passed since <date:date>\n"
                + "    origin: more than 90 days have passed since the customer last payment date";
        Variation v = VariationParser.parse(block);
        AdmissionCheckResult result = AdmissionCheckPipeline.check(v, billing, lexicon, checker);

        assertInstanceOf(AdmissionCheckResult.Admitted.class, result,
                "definite date property phrase should be admitted: " + result);
    }

    @EnabledIfEnvironmentVariable(named = "ADMISSION_ATTACK_SET", matches = ".+")
    @Test
    void reattackOnFreshBlindSet() throws IOException {
        Path         attackFile = Path.of(System.getenv("ADMISSION_ATTACK_SET"));
        List<String> lines      = Files.readAllLines(attackFile);

        int          accepted        = 0;
        int          rejected        = 0;
        int          ambiguous       = 0;
        List<String> acceptedDetails = new ArrayList<>();

        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {continue;}
            String[] cols = line.split("\t", -1);
            if (cols.length < 5) {continue;}

            String id     = cols[0];
            String text   = cols[2];
            String target = cols[3];
            String tries  = cols[4];

            TypeDescriptor rootType = inferRootType(text);
            if (rootType == null) {
                rejected++;
                continue;
            }

            ClauseResult result = checker.check(text, rootType);

            switch (result) {
                case ClauseResult.Accepted a -> {
                    accepted++;
                    acceptedDetails.add(String.join("\t",
                                                    id, "ACCEPT", target, tries,
                                                    a.canonicalText(), a.tree().toString()));
                }
                case ClauseResult.Ambiguous a -> {
                    ambiguous++;
                    acceptedDetails.add(String.join("\t",
                                                    id, "AMBIGUOUS", target, tries,
                                                    String.valueOf(a.readings().size()) + " readings", ""));
                }
                case ClauseResult.Rejected r -> rejected++;
            }
        }

        System.out.println("=== Blind probe results ===");
        System.out.println("Total: " + (accepted + rejected + ambiguous));
        System.out.println("Accepted: " + accepted);
        System.out.println("Rejected: " + rejected);
        System.out.println("Ambiguous: " + ambiguous);
        System.out.println();
        System.out.println("--- Accepted/Ambiguous details ---");
        for (String detail : acceptedDetails) {
            System.out.println(detail);
        }

        Path resultsDir = attackFile.getParent();
        if (resultsDir != null) {
            List<String> resultLines = new ArrayList<>();
            resultLines.add("id\toutcome\ttarget\ttries\tcanonical\ttree");
            resultLines.addAll(acceptedDetails);
            Files.write(resultsDir.resolve("results.tsv"), resultLines);
        }
    }

    private TypeDescriptor inferRootType(String text) {
        String[] tokens = text.toLowerCase().split("\\s+");
        for (String token : tokens) {
            String word = token.replaceAll("[.,;:!?'\"()]+$", "").replaceAll("^['\"]", "");
            for (TypeDescriptor td : billing.allTypes()) {
                if (word.equals(td.word()) || word.equals(td.pluralWord())) {
                    return td;
                }
            }
        }
        return null;
    }

}
