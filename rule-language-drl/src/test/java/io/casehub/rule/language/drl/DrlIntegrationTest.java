package io.casehub.rule.language.drl;

import io.casehub.rule.language.FiringAnalysis;
import io.casehub.rule.language.ReflectionModelProvider;
import io.casehub.rule.language.api.*;
import io.casehub.rule.language.api.tree.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.Channel;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DrlIntegrationTest {

    static ModelDescriptor descriptor;
    static DroolsTarget target;

    @BeforeAll
    static void setup() {
        descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        target = DroolsTarget.ephemeral("io.casehub.test.rules");
    }

    @Test
    void emitted_drl_builds_in_kie() {
        var rule = DrlPlannerTest.buildEscalateRule();
        var drl = DrlCompiler.compile(rule, target, descriptor);

        var kieServices = KieServices.Factory.get();
        var kfs = kieServices.newKieFileSystem();
        kfs.write("src/main/resources/rules/test.drl", drl);

        var builder = kieServices.newKieBuilder(kfs);
        builder.buildAll();

        var results = builder.getResults();
        var errors = results.getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(),
                "DRL should compile without errors. DRL:\n" + drl + "\nErrors: " + errors);
    }

    @Test
    void simple_rule_builds() {
        var b0 = new BindingId(0);
        var customerType = new TypeId("billing", "Customer");

        var intro = new Introduction(b0, customerType, null,
                new Introduction.Origin.Free(Filter.NONE));

        var rule = new RuleTree("simple test",
                new ConditionGroup(GroupKind.All.INSTANCE, List.of(
                        new ConditionItem.Intro(intro)
                )),
                List.of(new Action(new ActionId("log"),
                        Map.of("target", new ActionArg.ThingRef(new Thing.Bound(b0))))),
                "Rule: simple test");

        var drl = DrlCompiler.compile(rule, target, descriptor);
        assertNotNull(drl);
        assertTrue(drl.contains("rule \"simple test\""));

        var kieServices = KieServices.Factory.get();
        var kfs = kieServices.newKieFileSystem();
        kfs.write("src/main/resources/rules/simple.drl", drl);
        var builder = kieServices.newKieBuilder(kfs);
        builder.buildAll();
        var errors = builder.getResults().getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(),
                "DRL:\n" + drl + "\nErrors: " + errors);
    }
}
