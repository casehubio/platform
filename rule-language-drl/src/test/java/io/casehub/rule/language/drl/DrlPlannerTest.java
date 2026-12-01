package io.casehub.rule.language.drl;

import io.casehub.rule.language.FiringAnalysis;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DrlPlannerTest {

    static final BindingId B0 = new BindingId(0);
    static final BindingId B1 = new BindingId(1);
    static final TypeId CUSTOMER = new TypeId("billing", "Customer");
    static final TypeId INVOICE = new TypeId("billing", "Invoice");
    static final RelationId INVOICES = new RelationId(CUSTOMER, "invoices");
    static final RelationId PAYMENTS = new RelationId(CUSTOMER, "payments");
    static final MemberId TOTAL = new MemberId(INVOICE, "total");
    static final MemberId STATUS = new MemberId(INVOICE, "status");

    static ModelDescriptor descriptor;
    static RuleTree escalateRule;
    static FiringAnalysis.FiringResult firingResult;
    static DroolsTarget ephemeralTarget;

    @BeforeAll
    static void setup() {
        descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        escalateRule = buildEscalateRule();
        firingResult = FiringAnalysis.of(escalateRule);
        ephemeralTarget = DroolsTarget.ephemeral("io.casehub.test.rules");
    }

    @Test
    void escalate_rule_plan() {
        var plan = DrlPlanner.plan(escalateRule, firingResult, ephemeralTarget, descriptor);
        assertEquals(2, plan.patterns().size());
        var customerPattern = plan.patterns().stream()
                .filter(p -> p.bindingId().equals(B0)).findFirst().orElseThrow();
        assertFalse(customerPattern.existential());
        var invoicePattern = plan.patterns().stream()
                .filter(p -> p.bindingId().equals(B1)).findFirst().orElseThrow();
        assertTrue(invoicePattern.existential());
    }

    @Test
    void plan_has_consequences() {
        var plan = DrlPlanner.plan(escalateRule, firingResult, ephemeralTarget, descriptor);
        assertFalse(plan.consequences().isEmpty());
        assertTrue(plan.consequences().get(0).contains("actions"));
    }

    @Test
    void plan_package_from_target() {
        var plan = DrlPlanner.plan(escalateRule, firingResult, ephemeralTarget, descriptor);
        assertEquals("io.casehub.test.rules", plan.packageName());
    }

    @Test
    void drl_emitter_produces_valid_text() {
        var plan = DrlPlanner.plan(escalateRule, firingResult, ephemeralTarget, descriptor);
        var drl = DrlEmitter.emit(plan);
        assertTrue(drl.contains("rule \"escalate large or stale debts\""));
        assertTrue(drl.contains("when"));
        assertTrue(drl.contains("then"));
        assertTrue(drl.contains("end"));
        assertTrue(drl.contains("$b0"));
        assertTrue(drl.contains("exists"));
    }

    @Test
    void drl_compiler_end_to_end() {
        var drl = DrlCompiler.compile(escalateRule, ephemeralTarget, descriptor);
        assertNotNull(drl);
        assertTrue(drl.contains("rule \"escalate large or stale debts\""));
        assertTrue(drl.contains("channels[\"actions\"]"));
    }

    static RuleTree buildEscalateRule() {
        var overdueValue = new EnumValueId(STATUS, "OVERDUE");

        var intro0 = new Introduction(B0, CUSTOMER, null,
                new Introduction.Origin.Free(Filter.NONE));
        var intro1 = new Introduction(B1, INVOICE, null,
                new Introduction.Origin.Related(B0, INVOICES,
                        new Filter(List.of(overdueValue))));

        var anyOfGroup = new ConditionGroup(GroupKind.Any.INSTANCE, List.of(
                new ConditionItem.Line(new Clause.Compare(
                        new Value.Prop(new Thing.Bound(B1), TOTAL),
                        Op.GT,
                        new Value.Literal(new BigDecimal("10000"), "$10,000", "USD"))),
                new ConditionItem.Line(new Clause.Exists(
                        new Thing.Bound(B0), PAYMENTS, Filter.NONE,
                        new Window(Duration.ofDays(90), null, Window.WindowRelation.LAST),
                        Quantity.NONE))
        ));

        return new RuleTree(
                "escalate large or stale debts",
                new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                        new ConditionItem.Intro(intro0),
                        new ConditionItem.Intro(intro1),
                        new ConditionItem.Nested(anyOfGroup)
                )),
                List.of(new Action(new ActionId("escalate-to-collections"),
                        Map.of("target",
                                new ActionArg.ThingRef(new Thing.Bound(B0))))),
                "Rule: escalate large or stale debts\n..."
        );
    }
}
