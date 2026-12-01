package io.casehub.rule.language;

import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Demonstrates how clause shapes are registered as template patterns
 * in a namespace that the structural matcher can query.
 * <p>
 * Each shape corresponds to a clause kind from schema v2.1 (comparison,
 * state, possession, dates, etc.). The shapes are model-independent:
 * the same shapes work for any data model.
 */
class ClauseShapesTest {

    static ModelDescriptor billing;
    static Lexicon lexicon;

    @BeforeAll
    static void buildBillingShapes() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        lexicon = LexiconBuilder.build(billing);
    }

    @Nested
    class NamespaceStructure {

        @Test
        void namespaceBuildSucceeds() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            assertNotNull(ns);
            assertEquals("rule-conditions", ns.name());
        }

        @Test
        void comparisonShapesAreRegistered() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            assertNotNull(ns.templates().get("GT"), "GT shape should exist");
            assertNotNull(ns.templates().get("LT"), "LT shape should exist");
            assertNotNull(ns.templates().get("GE"), "GE shape should exist");
            assertNotNull(ns.templates().get("LE"), "LE shape should exist");
            assertNotNull(ns.templates().get("EQ"), "EQ shape should exist");
            assertNotNull(ns.templates().get("NE"), "NE shape should exist");
            assertNotNull(ns.templates().get("BETWEEN"), "BETWEEN shape should exist");
        }

        @Test
        void possessionShapesAreRegistered() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            assertNotNull(ns.templates().get("HAS"), "HAS shape should exist");
            assertNotNull(ns.templates().get("HAS_NO"), "HAS_NO shape should exist");
            assertNotNull(ns.templates().get("HAS_GE"), "HAS_GE should exist");
        }

        @Test
        void dateShapesAreRegistered() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            assertNotNull(ns.templates().get("AGO_GT"), "AGO_GT should exist");
            assertNotNull(ns.templates().get("WITHIN_LAST"), "WITHIN_LAST should exist");
            assertNotNull(ns.templates().get("BEFORE"), "BEFORE should exist");
            assertNotNull(ns.templates().get("AFTER"), "AFTER should exist");
        }

        @Test
        void changeShapesAreRegistered() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            assertNotNull(ns.templates().get("BECOMES"), "BECOMES should exist");
            assertNotNull(ns.templates().get("DROPS_BELOW"), "DROPS_BELOW should exist");
            assertNotNull(ns.templates().get("RISES_ABOVE"), "RISES_ABOVE should exist");
        }

        @Test
        void aggregateShapesAreRegistered() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            for (var kind : java.util.List.of("COUNT", "SUM", "HIGHEST", "LOWEST", "AVERAGE")) {
                for (var op : java.util.List.of("GT", "LT", "GE", "LE")) {
                    String key = kind + "_" + op;
                    assertNotNull(ns.templates().get(key), key + " shape should exist");
                    assertTrue(ClauseShapes.SHAPE_KEYS.contains(key), key + " should be in SHAPE_KEYS");
                }
            }
        }

    }

    @Nested
    class PatternStructure {

        @Test
        void comparisonPatternHasPropertyAndValueSlots() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            var gt = ns.templates().get("GT");
            // The GT shape has one pattern: "${property} is over ${value}"
            assertEquals(1, gt.patterns().size());
            var pattern = gt.patterns().get(0);
            assertTrue(pattern.contains("${property}"), "Pattern should have a property slot");
            assertTrue(pattern.contains("${value}"), "Pattern should have a value slot");
            assertTrue(pattern.contains("is over"), "Pattern should contain the canonical comparison");
        }

        @Test
        void possessionPatternHasOwnerAndThingSlots() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            var has = ns.templates().get("HAS");
            var pattern = has.patterns().get(0);
            assertTrue(pattern.contains("${owner}"), "HAS pattern should have an owner slot");
            assertTrue(pattern.contains("${thing}"), "HAS pattern should have a thing slot");
        }

        @Test
        void windowedPossessionHasMultiplePatterns() {
            var ns = ClauseShapes.buildNamespace(billing, lexicon);
            var hadNo = ns.templates().get("HAD_NO");
            // "has had no <things> in <duration>" and "has had no <things> in the last <duration>"
            assertTrue(hadNo.patterns().size() >= 2,
                    "HAD_NO should have at least 2 patterns (with/without 'the last'): "
                    + hadNo.patterns());
        }
    }
}
