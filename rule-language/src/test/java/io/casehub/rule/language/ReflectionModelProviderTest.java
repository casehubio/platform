package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Demonstrates building a model descriptor from Java classes by reflection.
 * <p>
 * The billing model has three entity types: Customer, Invoice and Payment.
 * Customer has list-typed properties {@code invoices} and {@code payments}
 * that link it to Invoice and Payment respectively. The provider discovers
 * all three types, their properties and their relations from Customer.class alone.
 */
class ReflectionModelProviderTest {

    static ModelDescriptor billing;

    @BeforeAll
    static void buildBillingModelFromCustomerRoot() {
        // Only the root class is passed — the provider follows List<Invoice>,
        // List<Payment> etc. to discover the full model.
        billing = new ReflectionModelProvider().build("billing", Customer.class);
    }

    // ── Type discovery ────────────────────────────────────────────

    @Nested
    class TypeDiscovery {

        @Test
        void discoversAllThreeTypesFromOneRoot() {
            assertNotNull(billing.type("Customer"));
            assertNotNull(billing.type("Invoice"));
            assertNotNull(billing.type("Payment"));
            assertEquals(3, billing.allTypes().size());
        }

        @Test
        void typeWordIsLowerCasedClassName() {
            assertEquals("customer", billing.type("Customer").word());
            assertEquals("invoice", billing.type("Invoice").word());
        }

        @Test
        void pluralWordIsGeneratedAutomatically() {
            assertEquals("customers", billing.type("Customer").pluralWord());
            assertEquals("invoices", billing.type("Invoice").pluralWord());
            assertEquals("payments", billing.type("Payment").pluralWord());
        }

        @Test
        void lookUpTypeByItsWordInsteadOfClassName() {
            TypeDescriptor td = billing.typeByWord("customer");
            assertNotNull(td);
            assertEquals("Customer", td.name());
        }

        @Test
        void javaClassIsRecordedForFilterCompilation() {
            assertEquals(Customer.class.getName(), billing.type("Customer").javaClass());
        }

        @Test
        void unknownTypeReturnsNull() {
            assertNull(billing.type("NonExistent"));
            assertNull(billing.typeByWord("nonexistent"));
        }
    }

    // ── Property discovery ────────────────────────────────────────

    @Nested
    class PropertyDiscovery {

        @Test
        void stringPropertyMapsToTextKind() {
            var name = findProp("Customer", "name");
            assertEquals(ValueKind.TEXT, name.valueKind());
        }

        @Test
        void intPropertyMapsToNumberKind() {
            var score = findProp("Customer", "creditScore");
            assertEquals(ValueKind.NUMBER, score.valueKind());
        }

        @Test
        void bigDecimalPropertyMapsToMoneyKind() {
            var total = findProp("Invoice", "total");
            assertEquals(ValueKind.MONEY, total.valueKind());
        }

        @Test
        void localDatePropertyMapsToDateKind() {
            var dueDate = findProp("Invoice", "dueDate");
            assertEquals(ValueKind.DATE, dueDate.valueKind());
        }

        @Test
        void enumPropertyMapsToEnumKindWithValues() {
            var status = findProp("Invoice", "status");
            assertEquals(ValueKind.ENUM, status.valueKind());
            // Enum constants become lower-cased words
            var words = status.enumValues().stream()
                    .map(EnumValueDescriptor::word).toList();
            assertTrue(words.contains("pending"));
            assertTrue(words.contains("overdue"));
            assertTrue(words.contains("paid"));
        }

        @Test
        void identifierIsSplitIntoWords() {
            // "creditScore" becomes the phrase ["credit", "score"]
            var score = findProp("Customer", "creditScore");
            assertEquals(java.util.List.of("credit", "score"), score.words());
        }

        @Test
        void multiWordIdentifierSplitCorrectly() {
            // "lastPaymentDate" → ["last", "payment", "date"]
            var lpd = findProp("Customer", "lastPaymentDate");
            assertEquals(java.util.List.of("last", "payment", "date"), lpd.words());
        }
    }

    // ── Relation discovery ────────────────────────────────────────

    @Nested
    class RelationDiscovery {

        @Test
        void listPropertyCreatesForwardRelation() {
            // Customer.invoices (List<Invoice>) → forward relation to Invoice
            var rels = billing.relationsOf("Customer");
            var invoiceRel = rels.stream()
                    .filter(r -> r.targetType().equals("Invoice"))
                    .findFirst().orElseThrow(() -> new AssertionError("No relation to Invoice"));
            assertEquals(RelationDescriptor.Direction.FORWARD, invoiceRel.direction());
            assertEquals("invoices", invoiceRel.javaName());
        }

        @Test
        void customerHasRelationsToBothInvoiceAndPayment() {
            var rels = billing.relationsOf("Customer");
            var targets = rels.stream().map(RelationDescriptor::targetType).toList();
            assertTrue(targets.contains("Invoice"), "Should have relation to Invoice");
            assertTrue(targets.contains("Payment"), "Should have relation to Payment");
        }

        @Test
        void listRelationIsNotSingleValued() {
            var rels = billing.relationsOf("Customer");
            var invoiceRel = rels.stream()
                    .filter(r -> r.targetType().equals("Invoice")
                                 && r.direction() == RelationDescriptor.Direction.FORWARD)
                    .findFirst().orElseThrow();
            assertFalse(invoiceRel.singleValued(),
                    "List<Entity> forward relation should not be single-valued");
        }

        @Test
        void inverseOfListRelationIsSingleValued() {
            var rels = billing.relationsOf("Invoice");
            var inverse = rels.stream()
                    .filter(r -> r.direction() == RelationDescriptor.Direction.INVERSE)
                    .findFirst().orElseThrow();
            assertTrue(inverse.singleValued(),
                    "Inverse of List<Entity> forward should be single-valued");
        }
    }

    // ── Helpers ───────────────────────────────────────────────────

    private static PropertyDescriptor findProp(String type, String javaName) {
        return billing.propertiesOf(type).stream()
                .filter(p -> p.javaName().equals(javaName))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Property " + javaName + " not found on " + type));
    }
}
