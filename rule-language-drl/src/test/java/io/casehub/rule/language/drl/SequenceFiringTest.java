package io.casehub.rule.language.drl;

import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.EventSequence;
import io.casehub.rule.language.api.tree.EventSequenceStep;
import io.casehub.rule.language.testmodel.LoginFails;
import io.casehub.rule.language.testmodel.RfidReading;
import io.casehub.rule.language.testmodel.StatusChange;
import io.casehub.rule.language.testmodel.Transfer;
import org.junit.jupiter.api.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieSession;
import org.kie.api.time.SessionPseudoClock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceFiringTest {

    private static final TypeId LOGIN_FAILS_ID = new TypeId("test", "LoginFails");
    private static final TypeId TRANSFER_ID    = new TypeId("test", "Transfer");
    private static final TypeId RFID_ID        = new TypeId("test", "RfidReading");
    private static final TypeId STATUS_ID      = new TypeId("test", "StatusChange");

    private static final Map<TypeId, String> JAVA_TYPES = Map.of(
            LOGIN_FAILS_ID, "io.casehub.rule.language.testmodel.LoginFails",
            TRANSFER_ID,    "io.casehub.rule.language.testmodel.Transfer",
            RFID_ID,        "io.casehub.rule.language.testmodel.RfidReading",
            STATUS_ID,      "io.casehub.rule.language.testmodel.StatusChange"
    );

    private KieSession buildSession(String drl) {
        var kieServices = KieServices.Factory.get();
        var kfs = kieServices.newKieFileSystem();
        kfs.writeKModuleXML(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<kmodule xmlns=\"http://www.drools.org/xsd/kmodule\">" +
                "  <kbase name=\"default\" eventProcessingMode=\"stream\">" +
                "    <ksession name=\"default\" type=\"stateful\" clockType=\"pseudo\"/>" +
                "  </kbase>" +
                "</kmodule>");
        kfs.write("src/main/resources/rules/test.drl", drl);
        var builder = kieServices.newKieBuilder(kfs);
        builder.buildAll();
        var errors = builder.getResults().getMessages(Message.Level.ERROR);
        assertTrue(errors.isEmpty(), "DRL errors: " + errors + "\nDRL:\n" + drl);
        var kieContainer = kieServices.newKieContainer(kieServices.getRepository().getDefaultReleaseId());
        return kieContainer.newKieSession("default");
    }

    private String compileSequenceDrl(String ruleName, EventSequence seq) {
        var patterns = SequenceCompiler.compile(seq, JAVA_TYPES);
        var sb = new StringBuilder();
        sb.append("package io.casehub.test;\n\n");
        sb.append("import io.casehub.rule.language.testmodel.LoginFails;\n");
        sb.append("import io.casehub.rule.language.testmodel.Transfer;\n");
        sb.append("import io.casehub.rule.language.testmodel.RfidReading;\n");
        sb.append("import io.casehub.rule.language.testmodel.StatusChange;\n\n");
        sb.append("global java.util.List fired;\n\n");
        sb.append("rule \"").append(ruleName).append("\"\n");
        sb.append("when\n");
        for (var p : patterns) sb.append(p).append("\n");
        sb.append("then\n");
        sb.append("    fired.add(\"").append(ruleName).append("\");\n");
        sb.append("end\n");
        return sb.toString();
    }

    // ESP-02: simple 2-step sequence fires on second event
    @Test
    void esp02_sequence_fires_on_second_rfid_reading() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(RFID_ID, null),
                new EventSequenceStep.EventStep(RFID_ID, null)
        ), null, null, null);
        var drl = compileSequenceDrl("esp02", seq);
        var session = buildSession(drl);
        var fired = new ArrayList<String>();
        session.setGlobal("fired", fired);
        session.insert(new RfidReading("asset1", 1000L));
        session.fireAllRules();
        assertTrue(fired.isEmpty(), "Should not fire on first event alone");
        session.insert(new RfidReading("asset1", 2000L));
        session.fireAllRules();
        assertFalse(fired.isEmpty(), "Should fire after second RFID reading");
        session.dispose();
    }

    // ESP-06: 2-step sequence within window fires when gap is 5s < 10s window
    @Test
    void esp06_two_events_within_window_fires() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(STATUS_ID, null),
                new EventSequenceStep.EventStep(STATUS_ID, null)
        ), Duration.ofSeconds(10), null, null);
        var drl = compileSequenceDrl("esp06", seq);
        var session = buildSession(drl);
        var fired = new ArrayList<String>();
        session.setGlobal("fired", fired);
        var clock = (SessionPseudoClock) session.getSessionClock();
        session.insert(new StatusChange("ERROR", 0L));
        session.fireAllRules();
        clock.advanceTime(5, TimeUnit.SECONDS);
        session.insert(new StatusChange("ERROR", 5000L));
        session.fireAllRules();
        assertFalse(fired.isEmpty(), "Should fire: second event within 10s of first");
        session.dispose();
    }

    // ESP-06 window constraint: DRL contains after[0ms, 10000ms]
    @Test
    void esp06_window_constraint_in_drl() {
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(STATUS_ID, null),
                new EventSequenceStep.EventStep(STATUS_ID, null)
        ), Duration.ofSeconds(10), null, null);
        var drl = compileSequenceDrl("esp06-window", seq);
        assertTrue(drl.contains("after[0ms, 10000ms]"), "DRL should contain window: " + drl);
        var session = buildSession(drl);
        session.dispose();
    }

    // ESP-08: A followed by B with no further A in between
    @Test
    void esp08_login_then_transfer_fires() {        // With the temporal approximation: LoginFails → Transfer fires
        var seq = new EventSequence(List.of(
                new EventSequenceStep.EventStep(LOGIN_FAILS_ID, null),
                new EventSequenceStep.EventStep(TRANSFER_ID, null)
                                           ), null, LOGIN_FAILS_ID, null);
        var drl     = compileSequenceDrl("esp08", seq);
        var session = buildSession(drl);
        var fired   = new ArrayList<String>();
        session.setGlobal("fired", fired);
        session.insert(new LoginFails("acc1", 1000L));
        session.fireAllRules();
        session.insert(new Transfer("acc1", 2000L));
        session.fireAllRules();
        assertFalse(fired.isEmpty(), "Should fire: login-fails then transfer, absence constraint present");
        // Limitation note: the 'not LoginFails between $seq0 and $seq1' constraint is in the DRL
        // but whether it blocks firing when a second LoginFails intervenes depends on Drools
        // event-expiry policy (approximation limitation documented in spec §5.3).
        assertTrue(drl.contains("not io.casehub.rule.language.testmodel.LoginFails"),
                   "DRL should contain not-pattern for absence: " + drl);
        session.dispose();
    }
}
