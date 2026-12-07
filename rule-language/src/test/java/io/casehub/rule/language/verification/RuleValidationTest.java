package io.casehub.rule.language.verification;

import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.EnumValueId;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.RelationId;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.ConditionGroup;
import io.casehub.rule.language.api.tree.ConditionItem;
import io.casehub.rule.language.api.tree.GroupKind;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.Quantity;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleValidationTest {

    static ModelDescriptor billing;

    @BeforeAll
    static void buildModel() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
    }

    static MemberId findMember(String type, String javaName) {
        return billing.propertiesOf(type).stream()
                .filter(p -> p.javaName().equals(javaName)).findFirst().orElseThrow().memberId();
    }

    // ── All group ───────────────────────────────────────────────

    @Nested
    class AllGroup {

        @Test
        void rangeContradiction() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(100), "100", null));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.LT,
                    new Value.Literal(BigDecimal.valueOf(50), "50", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
            assertTrue(result.errors().stream().anyMatch(f -> f.message().contains("contradiction")));
        }

        @Test
        void tautologyWarning() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(50), "50", null));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(30), "30", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertFalse(result.warnings().isEmpty());
            assertTrue(result.warnings().stream().anyMatch(f -> f.message().contains("edundant")));
        }

        @Test
        void validRangePasses() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(50), "50", null));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.LT,
                    new Value.Literal(BigDecimal.valueOf(200), "200", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertTrue(result.warnings().isEmpty());
        }

        @Test
        void enumContradiction() {
            var statusMember = findMember("Invoice", "status");
            var thing = new Thing.Bound(new BindingId(0));
            var paidId = new EnumValueId(statusMember, "PAID");
            var overdueId = new EnumValueId(statusMember, "OVERDUE");
            var clause1 = new Clause.State(thing, statusMember, paidId, false);
            var clause2 = new Clause.State(thing, statusMember, overdueId, false);
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
            assertTrue(result.errors().stream().anyMatch(f -> f.message().contains("contradiction")));
        }

        @Test
        void betweenAndCompareContradiction() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var between = new Clause.Between(
                    new Value.Prop(thing, amountMember),
                    new Value.Literal(BigDecimal.valueOf(10), "10", null),
                    new Value.Literal(BigDecimal.valueOf(50), "50", null));
            var compare = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(100), "100", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(between), new ConditionItem.Line(compare)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void independentPropertiesNoConflict() {
            var amountMember = findMember("Invoice", "total");
            var scoreMember = findMember("Customer", "creditScore");
            var invoiceThing = new Thing.Bound(new BindingId(0));
            var customerThing = new Thing.Bound(new BindingId(1));
            var clause1 = new Clause.Compare(
                    new Value.Prop(invoiceThing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(100), "100", null));
            var clause2 = new Clause.Compare(
                    new Value.Prop(customerThing, scoreMember), Op.LT,
                    new Value.Literal(50, "50", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertTrue(result.warnings().isEmpty());
        }

        @Test
        void literalOnLeftSideWithConverse() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Compare(
                    new Value.Literal(BigDecimal.valueOf(100), "100", null), Op.LT,
                    new Value.Prop(thing, amountMember));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.LT,
                    new Value.Literal(BigDecimal.valueOf(50), "50", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void negatedCompareProducesComplement() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Not(new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(100), "100", null)));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(200), "200", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void eqProducesPointInterval() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var clause1 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.EQ,
                    new Value.Literal(BigDecimal.valueOf(100), "100", null));
            var clause2 = new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.EQ,
                    new Value.Literal(BigDecimal.valueOf(200), "200", null));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(clause1), new ConditionItem.Line(clause2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void negatedStateComplementsEnum() {
            var statusMember = findMember("Invoice", "status");
            var thing = new Thing.Bound(new BindingId(0));
            var overdueId = new EnumValueId(statusMember, "OVERDUE");
            var paidId = new EnumValueId(statusMember, "PAID");
            var notOverdue = new Clause.State(thing, statusMember, overdueId, true);
            var isPaid = new Clause.State(thing, statusMember, paidId, false);
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(notOverdue), new ConditionItem.Line(isPaid)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
        }
    }

    // ── Any group ───────────────────────────────────────────────

    @Nested
    class AnyGroup {

        @Test
        void unreachableBranch() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var contradictory = new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null)))));
            var valid = new ConditionItem.Line(new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(200), "200", null)));
            var group = new ConditionGroup(GroupKind.Any.INSTANCE,
                    List.of(new ConditionItem.Nested(contradictory), valid));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertFalse(result.warnings().isEmpty());
            assertTrue(result.warnings().stream().anyMatch(f -> f.message().contains("unreachable")));
        }

        @Test
        void validDisjunctionPasses() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.Any.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null)))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertTrue(result.warnings().isEmpty());
        }
    }

    // ── None group ──────────────────────────────────────────────

    @Nested
    class NoneGroup {

        @Test
        void domainCoverageContradiction() {
            var statusMember = findMember("Invoice", "status");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.None.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "PAID"), false)),
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "OVERDUE"), false)),
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "PENDING"), false))));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void partialCoveragePasses() {
            var statusMember = findMember("Invoice", "status");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.None.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "PAID"), false)),
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "OVERDUE"), false))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
        }

        @Test
        void numericDomainCoverageContradiction() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.None.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LE,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null)))));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }

        @Test
        void numericDomainCoverageLtGeCombination() {
            var amountMember = findMember("Invoice", "total");
            var thing        = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.None.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GE,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null)))));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed(), "LT + GE at same value covers entire domain");
        }


    }

    // ── ExactlyOne group ────────────────────────────────────────

    @Nested
    class ExactlyOneGroup {

        @Test
        void overlapViolation() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.ExactlyOne.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(30), "30", null)))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertFalse(result.warnings().isEmpty());
            assertTrue(result.warnings().stream().anyMatch(f -> f.message().contains("overlap")));
        }

        @Test
        void mutuallyExclusivePasses() {
            var statusMember = findMember("Invoice", "status");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(GroupKind.ExactlyOne.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "PAID"), false)),
                    new ConditionItem.Line(new Clause.State(thing, statusMember,
                            new EnumValueId(statusMember, "OVERDUE"), false))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertTrue(result.warnings().isEmpty());
        }
    }

    // ── AtLeast group ───────────────────────────────────────────

    @Nested
    class AtLeastGroup {

        @Test
        void insufficientSatisfiable() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var contradictory = new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null)))));
            var valid1 = new ConditionItem.Line(new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.GT,
                    new Value.Literal(BigDecimal.valueOf(200), "200", null)));
            var valid2 = new ConditionItem.Line(new Clause.Compare(
                    new Value.Prop(thing, amountMember), Op.LT,
                    new Value.Literal(BigDecimal.valueOf(10), "10", null)));
            var group = new ConditionGroup(new GroupKind.AtLeast(3),
                    List.of(new ConditionItem.Nested(contradictory), valid1, valid2));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
            assertTrue(result.errors().stream().anyMatch(f -> f.message().contains("AtLeast")));
        }

        @Test
        void sufficientSatisfiablePasses() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var group = new ConditionGroup(new GroupKind.AtLeast(2), List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.EQ,
                            new Value.Literal(BigDecimal.valueOf(75), "75", null)))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
        }
    }

    // ── Nested groups ───────────────────────────────────────────

    @Nested
    class NestedGroups {

        @Test
        void nestedAllInAny() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var innerAll = new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(200), "200", null)))));
            var group = new ConditionGroup(GroupKind.Any.INSTANCE,
                    List.of(new ConditionItem.Nested(innerAll),
                            new ConditionItem.Line(new Clause.Compare(
                                    new Value.Prop(thing, amountMember), Op.LT,
                                    new Value.Literal(BigDecimal.valueOf(50), "50", null)))));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
            assertTrue(result.warnings().isEmpty());
        }

        @Test
        void nestedContradictionPropagatesError() {
            var amountMember = findMember("Invoice", "total");
            var thing = new Thing.Bound(new BindingId(0));
            var contradictoryInner = new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.GT,
                            new Value.Literal(BigDecimal.valueOf(100), "100", null))),
                    new ConditionItem.Line(new Clause.Compare(
                            new Value.Prop(thing, amountMember), Op.LT,
                            new Value.Literal(BigDecimal.valueOf(50), "50", null)))));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Nested(contradictoryInner)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
        }
    }

    // ── Relation assertions ─────────────────────────────────────

    @Nested
    class RelationAssertions {

        @Test
        void contradictorySingleValuedRelation() {
            RelationDescriptor custToInv = billing.relationsOf("Customer").stream()
                    .filter(r -> r.javaName().equals("invoices")
                                 && r.direction() == RelationDescriptor.Direction.FORWARD)
                    .findFirst().orElseThrow();
            RelationId relId = new RelationId(custToInv.memberId().owner(), custToInv.memberId().name());
            var customer1 = new Thing.Named("Alice", new TypeId("billing", "Customer"));
            var customer2 = new Thing.Named("Bob", new TypeId("billing", "Customer"));
            var exists1 = new Clause.Exists(customer1, relId, null, null, Quantity.SOME);
            var exists2 = new Clause.Exists(customer2, relId, null, null, Quantity.SOME);
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(exists1), new ConditionItem.Line(exists2)));
            var result = RuleValidation.validate(group, billing);
            assertFalse(result.passed());
            assertTrue(result.errors().stream().anyMatch(f -> f.message().contains("single-valued")));
        }

        @Test
        void negatedExistsDoesNotContribute() {
            RelationDescriptor custToInv = billing.relationsOf("Customer").stream()
                    .filter(r -> r.javaName().equals("invoices")
                                 && r.direction() == RelationDescriptor.Direction.FORWARD)
                    .findFirst().orElseThrow();
            RelationId relId = new RelationId(custToInv.memberId().owner(), custToInv.memberId().name());
            var customer1 = new Thing.Named("Alice", new TypeId("billing", "Customer"));
            var customer2 = new Thing.Named("Bob", new TypeId("billing", "Customer"));
            var exists1 = new Clause.Exists(customer1, relId, null, null, Quantity.SOME);
            var exists2 = new Clause.Not(new Clause.Exists(customer2, relId, null, null, Quantity.SOME));
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(exists1), new ConditionItem.Line(exists2)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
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
            var group = new ConditionGroup(GroupKind.All.INSTANCE,
                    List.of(new ConditionItem.Line(exists1), new ConditionItem.Line(exists2)));
            var result = RuleValidation.validate(group, billing);
            assertTrue(result.passed());
        }
    }
}
