package io.casehub.rule.language.verification;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsistencyCheckTest {

    static ModelDescriptor billing;
    static MemberId statusMember;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        statusMember = billing.propertiesOf("Invoice").stream()
                .filter(p -> p.javaName().equals("status")).findFirst().orElseThrow().memberId();
    }

    @Test
    void singleValuePasses() {
        var overdueId = new EnumValueId(statusMember, "OVERDUE");
        var tree = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, overdueId, false);

        List<VerificationFailure> failures = ConsistencyCheck.check(List.of(tree), billing);
        assertTrue(failures.isEmpty(), "Single value should pass: " + failures);
    }

    @Test
    void contradictoryEnumValuesFails() {
        var overdueId = new EnumValueId(statusMember, "OVERDUE");
        var paidId = new EnumValueId(statusMember, "PAID");

        var tree1 = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, overdueId, false);
        var tree2 = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, paidId, false);

        List<VerificationFailure> failures = ConsistencyCheck.check(List.of(tree1, tree2), billing);
        assertFalse(failures.isEmpty(), "Contradictory enum values should fail");
        assertTrue(failures.stream().anyMatch(f -> f.message().contains("Contradictory")));
    }

    @Test
    void differentThingsPasses() {
        var overdueId = new EnumValueId(statusMember, "OVERDUE");
        var paidId = new EnumValueId(statusMember, "PAID");

        var tree1 = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, overdueId, false);
        var tree2 = new Clause.State(
                new Thing.Bound(new BindingId(1)), statusMember, paidId, false);

        List<VerificationFailure> failures = ConsistencyCheck.check(List.of(tree1, tree2), billing);
        assertTrue(failures.isEmpty(), "Different things with different values should pass: " + failures);
    }

    @Test
    void negatedStateDoesNotContribute() {
        var overdueId = new EnumValueId(statusMember, "OVERDUE");
        var paidId = new EnumValueId(statusMember, "PAID");

        var tree1 = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, overdueId, false);
        var tree2 = new Clause.State(
                new Thing.Bound(new BindingId(0)), statusMember, paidId, true);

        List<VerificationFailure> failures = ConsistencyCheck.check(List.of(tree1, tree2), billing);
        assertTrue(failures.isEmpty(), "Negated state should not contribute: " + failures);
    }

    // ── Relation consistency ─────────────────────────────────────

    @Test
    void contradictorySingleValuedRelationFails() {
        RelationDescriptor custToInv = billing.relationsOf("Customer").stream()
                .filter(r -> r.javaName().equals("invoices")
                             && r.direction() == RelationDescriptor.Direction.FORWARD)
                .findFirst().orElseThrow();
        RelationId relId = new RelationId(custToInv.memberId().owner(), custToInv.memberId().name());

        var customer1 = new Thing.Named("Alice", new TypeId("billing", "Customer"));
        var customer2 = new Thing.Named("Bob", new TypeId("billing", "Customer"));

        var exists1 = new Clause.Exists(customer1, relId, null, null, Quantity.SOME);
        var exists2 = new Clause.Exists(customer2, relId, null, null, Quantity.SOME);

        List<VerificationFailure> failures = ConsistencyCheck.check(
                List.of(exists1, exists2), billing);
        assertFalse(failures.isEmpty(),
                "Two owners claiming same single-valued-inverse relation should fail");
        assertTrue(failures.stream().anyMatch(
                f -> f.message().contains("single-valued")));
    }

    @Test
    void sameOwnerSameRelationPasses() {
        RelationDescriptor custToInv = billing.relationsOf("Customer").stream()
                .filter(r -> r.javaName().equals("invoices")
                             && r.direction() == RelationDescriptor.Direction.FORWARD)
                .findFirst().orElseThrow();
        RelationId relId = new RelationId(custToInv.memberId().owner(), custToInv.memberId().name());

        var customer = new Thing.Named("Alice", new TypeId("billing", "Customer"));
        var exists1 = new Clause.Exists(customer, relId, null, null, Quantity.SOME);
        var exists2 = new Clause.Exists(customer, relId, null, null, Quantity.exactly(3));

        List<VerificationFailure> failures = ConsistencyCheck.check(
                List.of(exists1, exists2), billing);
        assertTrue(failures.isEmpty(),
                "Same owner asserting same relation twice should pass: " + failures);
    }

    @Test
    void negatedExistsDoesNotContributeToRelationConflict() {
        RelationDescriptor custToInv = billing.relationsOf("Customer").stream()
                .filter(r -> r.javaName().equals("invoices")
                             && r.direction() == RelationDescriptor.Direction.FORWARD)
                .findFirst().orElseThrow();
        RelationId relId = new RelationId(custToInv.memberId().owner(), custToInv.memberId().name());

        var customer1 = new Thing.Named("Alice", new TypeId("billing", "Customer"));
        var customer2 = new Thing.Named("Bob", new TypeId("billing", "Customer"));

        var exists1 = new Clause.Exists(customer1, relId, null, null, Quantity.SOME);
        var exists2 = new Clause.Not(
                new Clause.Exists(customer2, relId, null, null, Quantity.SOME));

        List<VerificationFailure> failures = ConsistencyCheck.check(
                List.of(exists1, exists2), billing);
        assertTrue(failures.isEmpty(),
                "Negated Exists should not contribute to relation conflict: " + failures);
    }
}
