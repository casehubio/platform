package io.casehub.rule.language.verification;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.Quantity;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstructionRulesTest {

    static ModelDescriptor billing;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
    }

    @Test
    void validComparisonPasses() {
        var totalMember = billing.propertiesOf("Invoice").stream()
                .filter(p -> p.javaName().equals("total")).findFirst().orElseThrow().memberId();
        var tree = new Clause.Compare(
                new Value.Prop(new Thing.Bound(new BindingId(0)), totalMember),
                Op.GT,
                new Value.Literal(10000, "$10,000", null));

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing);
        assertTrue(failures.isEmpty(), "Valid comparison should pass: " + failures);
    }

    @Test
    void selfComparisonFails() {
        var totalMember = billing.propertiesOf("Invoice").stream()
                .filter(p -> p.javaName().equals("total")).findFirst().orElseThrow().memberId();
        var prop = new Value.Prop(new Thing.Bound(new BindingId(0)), totalMember);
        var tree = new Clause.Compare(prop, Op.GT, prop);

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing);
        assertFalse(failures.isEmpty(), "Self-comparison should fail");
        assertTrue(failures.stream().anyMatch(f -> f.message().toLowerCase().contains("self")));
    }

    @Test
    void sameThingSameBindingFails() {
        var tree = new Clause.SameThing(
                new Thing.Bound(new BindingId(0)),
                new Thing.Bound(new BindingId(0)),
                false);

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing);
        assertFalse(failures.isEmpty(), "SameThing with identical bindings should fail");
    }
    // --- Direction checks ---

    @Test
    void existsWithCorrectDirectionPasses() {
        var customerType    = new TypeId("billing", "Customer");
        var invoiceRelation = new RelationId(customerType, "invoices");
        var tree = new Clause.Exists(
                new Thing.Bound(new BindingId(0)),
                invoiceRelation,
                null, null, Quantity.SOME);

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing, customerType);
        assertTrue(failures.isEmpty(), "Correct direction should pass: " + failures);
    }

    @Test
    void existsWithWrongDirectionFails() {
        var customerType    = new TypeId("billing", "Customer");
        var invoiceType     = new TypeId("billing", "Invoice");
        var invoiceRelation = new RelationId(customerType, "invoices");
        var tree = new Clause.Exists(
                new Thing.Bound(new BindingId(0)),
                invoiceRelation,
                null, null, Quantity.SOME);

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing, invoiceType);
        assertFalse(failures.isEmpty(), "Wrong direction should fail");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("direction") || f.message().contains("belongs to")));
    }

    @Test
    void navWithCorrectDirectionPasses() {
        var customerType    = new TypeId("billing", "Customer");
        var invoiceRelation = new RelationId(customerType, "invoices");
        var statusMember = billing.propertiesOf("Invoice").stream()
                                  .filter(p -> p.javaName().equals("status")).findFirst().orElseThrow().memberId();
        var invoiceStatusValue = billing.propertiesOf("Invoice").stream()
                                        .filter(p -> p.javaName().equals("status")).findFirst().orElseThrow();
        var overdueId = new EnumValueId(statusMember, "OVERDUE");
        var tree = new Clause.State(
                new Thing.Nav(new Thing.Bound(new BindingId(0)), invoiceRelation),
                statusMember,
                overdueId,
                false);

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing, customerType);
        assertTrue(failures.isEmpty(), "Nav with correct direction should pass: " + failures);
    }

    @Test
    void compareClauseDoesNotCheckPropertyOwnership() {
        var customerType = new TypeId("billing", "Customer");
        var invoiceType  = new TypeId("billing", "Invoice");
        var customerNameMember = billing.propertiesOf("Customer").stream()
                                        .filter(p -> p.javaName().equals("name")).findFirst().orElseThrow().memberId();
        var tree = new Clause.Compare(
                new Value.Prop(new Thing.Bound(new BindingId(0)), customerNameMember),
                Op.EQ,
                new Value.Literal("test", "test", null));

        // rootType=Invoice but property belongs to Customer
        List<VerificationFailure> failures = ConstructionRules.check(tree, billing, invoiceType);
        // This tests the existing self-comparison check — property ownership
        // is validated by the checker, not construction rules
        // So this should pass (no self-comparison)
        assertTrue(failures.isEmpty());
    }

    @Test
    void backwardCompatCheckWithoutRootType() {
        var totalMember = billing.propertiesOf("Invoice").stream()
                                 .filter(p -> p.javaName().equals("total")).findFirst().orElseThrow().memberId();
        var tree = new Clause.Compare(
                new Value.Prop(new Thing.Bound(new BindingId(0)), totalMember),
                Op.GT,
                new Value.Literal(10000, "$10,000", null));

        List<VerificationFailure> failures = ConstructionRules.check(tree, billing);
        assertTrue(failures.isEmpty(), "Backward-compat check without rootType should pass: " + failures);
    }


    // --- Naming consistency ---

    @Test
    void consistentNameTypesPasses() {
        var customerType = new TypeId("billing", "Customer");
        var clauses = List.<Clause>of(
                new Clause.NameType("Globex", customerType),
                new Clause.NameType("Globex", customerType));

        List<VerificationFailure> failures = ConstructionRules.checkNameConsistency(clauses);
        assertTrue(failures.isEmpty(), "Same name with same type should pass: " + failures);
    }

    @Test
    void conflictingNameTypesFails() {
        var customerType = new TypeId("billing", "Customer");
        var invoiceType  = new TypeId("billing", "Invoice");
        var clauses = List.<Clause>of(
                new Clause.NameType("Globex", customerType),
                new Clause.NameType("Globex", invoiceType));

        List<VerificationFailure> failures = ConstructionRules.checkNameConsistency(clauses);
        assertFalse(failures.isEmpty(), "Same name with different types should fail");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("Conflicting")));
    }

    @Test
    void differentNamesDifferentTypesPasses() {
        var customerType = new TypeId("billing", "Customer");
        var invoiceType  = new TypeId("billing", "Invoice");
        var clauses = List.<Clause>of(
                new Clause.NameType("Globex", customerType),
                new Clause.NameType("INV-001", invoiceType));

        List<VerificationFailure> failures = ConstructionRules.checkNameConsistency(clauses);
        assertTrue(failures.isEmpty(), "Different names with different types should pass: " + failures);
    }
}
