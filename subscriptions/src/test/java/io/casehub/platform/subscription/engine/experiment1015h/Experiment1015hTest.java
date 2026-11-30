package io.casehub.platform.subscription.engine.experiment1015h;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.casehub.platform.api.expression.ExpressionEvaluator;
import io.casehub.platform.api.expression.JQExpressionEvaluator;
import io.casehub.platform.api.expression.MvelExpressionEvaluator;
import io.casehub.platform.api.notification.NotificationSeverity;
import io.casehub.platform.api.subscription.NotificationTarget;
import io.casehub.platform.api.subscription.NotificationTemplate;
import io.casehub.platform.api.subscription.SubscriptionInput;
import io.casehub.platform.api.subscription.SubscriptionMatched;
import io.casehub.platform.api.subscription.TargetType;
import io.casehub.platform.datasource.memory.InMemoryDataSourceRegistry;
import io.casehub.platform.expression.DefaultExpressionEngineRegistry;
import io.casehub.platform.expression.JQExpressionEngine;
import io.casehub.platform.expression.MvelExpressionEngine;
import io.casehub.platform.subscription.engine.SubscriptionEngine;
import io.casehub.platform.subscription.engine.experiment1015h.TreeCompiler.Target;
import io.casehub.platform.subscription.engine.experiment1015h.TreeCompiler.Unsupported;
import io.casehub.platform.subscription.inmem.InMemorySubscriptionStore;
import jakarta.enterprise.event.Event;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static io.casehub.platform.subscription.engine.experiment1015h.Billing.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * THROWAWAY experiment (#1015 round 9): typed tree of one clause -> subscription filter expression -> real
 * SubscriptionEngine (real DataSource, real expression engines), against fixtures on both sides of every limit.
 *
 * Input: src/test/resources/experiment1015h/trees.tsv (written by template-registry-nlp-svo
 * experiment1015r9expr.Experiment1015r9TreesTest from the round 4 checker). Output: target/experiment1015h/results.tsv (or -Dexp.out) and a printed summary. Asserts nothing.
 * Run: -Dtest=Experiment1015hTest -Dexp.run=round9. Delete target/generated-classes/mvel first: MVEL3 persists a lambda
 * registry there, and a registry poisoned by an earlier process makes every MVEL compile fail (see the write-up).
 *
 * Tracks per clause:
 *  MVEL-sub  MvelExpressionEvaluator filter through SubscriptionEngine.publish (the real consumer path)
 *  JQ-sub    JQExpressionEvaluator filter through SubscriptionEngine.publish
 *  JQ-lang   the same JQ text on the JQ engine over a JsonNode built with the JSR-310 module (language coverage only)
 */
class Experiment1015hTest {

    static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule()).disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    record Case(String label, Object event, boolean expected) {}

    static Case T(String l, Object e) { return new Case(l, e, true); }

    static Case F(String l, Object e) { return new Case(l, e, false); }

    /** expected truth values, written before running. */
    static Map<String, List<Case>> cases() {
        Map<String, List<Case>> m = new LinkedHashMap<>();
        Customer c = customer();
        m.put("c01", List.of(T("601", withScore(c, 601)), F("600", withScore(c, 600))));
        m.put("c02", List.of(T("499", withScore(c, 499)), F("500", withScore(c, 500))));
        m.put("c03", List.of(T("600", withScore(c, 600)), F("599", withScore(c, 599))));
        m.put("c04", List.of(T("600", withScore(c, 600)), F("601", withScore(c, 601))));
        m.put("c05", List.of(T("700", withScore(c, 700)), F("699", withScore(c, 699)), F("701", withScore(c, 701))));
        m.put("c06", List.of(F("700", withScore(c, 700)), T("701", withScore(c, 701))));
        m.put("c07", List.of(T("500.01", rootInvoice("500.01", InvoiceStatus.PENDING, daysAgo(1))), F("500.00", rootInvoice("500.00", InvoiceStatus.PENDING, daysAgo(1)))));
        m.put("c08", List.of(T("100", rootInvoice("100", InvoiceStatus.PENDING, daysAgo(1))), T("500", rootInvoice("500", InvoiceStatus.PENDING, daysAgo(1))),
                F("99.99", rootInvoice("99.99", InvoiceStatus.PENDING, daysAgo(1))), F("500.01", rootInvoice("500.01", InvoiceStatus.PENDING, daysAgo(1)))));
        m.put("c09", List.of(T("500", withScore(c, 500)), T("700", withScore(c, 700)), F("499", withScore(c, 499)), F("701", withScore(c, 701))));
        m.put("c10", List.of(T("Acme", withName(c, "Acme")), F("acme", withName(c, "acme")), F("Acme Ltd", withName(c, "Acme Ltd"))));
        m.put("c11", List.of(F("Acme", withName(c, "Acme")), T("Beta", withName(c, "Beta"))));
        m.put("c12", List.of(T("SUSPENDED", withStatus(c, CustomerStatus.SUSPENDED)), F("ACTIVE", withStatus(c, CustomerStatus.ACTIVE))));
        m.put("c13", List.of(F("SUSPENDED", withStatus(c, CustomerStatus.SUSPENDED)), T("CLOSED", withStatus(c, CustomerStatus.CLOSED))));
        m.put("c14", List.of(T("OVERDUE", rootInvoice("1", InvoiceStatus.OVERDUE, daysAgo(1))), F("PAID", rootInvoice("1", InvoiceStatus.PAID, daysAgo(1)))));
        m.put("c15", List.of(T("CLOSED", withStatus(c, CustomerStatus.CLOSED)), F("ACTIVE", withStatus(c, CustomerStatus.ACTIVE))));
        m.put("c16", List.of(T("vip", withVip(c, true)), F("not vip", withVip(c, false))));
        m.put("c17", List.of(F("vip", withVip(c, true)), T("not vip", withVip(c, false))));
        m.put("c18", List.of(F("SUSPENDED", withStatus(c, CustomerStatus.SUSPENDED)), T("ACTIVE", withStatus(c, CustomerStatus.ACTIVE))));
        m.put("c19", List.of(T("customer SUSPENDED", invoiceOf(withStatus(c, CustomerStatus.SUSPENDED))), F("customer ACTIVE", invoiceOf(c))));
        m.put("c20", List.of(T("customer 499", invoiceOf(withScore(c, 499))), F("customer 500", invoiceOf(withScore(c, 500)))));
        m.put("c21", List.of(T("tools", order("10", c, new Product("Hammer", "tools"))), F("toys", order("10", c, new Product("Ball", "toys")))));
        m.put("c22", List.of());
        m.put("c23", List.of(T("[OVERDUE]", customer(invoice("1", InvoiceStatus.OVERDUE))), F("[PAID,PENDING]", customer(invoice("1", InvoiceStatus.PAID), invoice("1", InvoiceStatus.PENDING))), F("[]", c)));
        m.put("c24", List.of(T("[]", c), F("[PAID]", customer(invoice("1", InvoiceStatus.PAID)))));
        m.put("c25", List.of(T("[PAID]", customer(invoice("1", InvoiceStatus.PAID))), T("[]", c), F("[PAID,OVERDUE]", customer(invoice("1", InvoiceStatus.PAID), invoice("1", InvoiceStatus.OVERDUE)))));
        m.put("c26", List.of(T("3 overdue", customer(od(), od(), od())), F("2 overdue + paid", customer(od(), od(), invoice("1", InvoiceStatus.PAID)))));
        m.put("c27", List.of(T("1 overdue + 2 paid", customer(od(), invoice("1", InvoiceStatus.PAID), invoice("1", InvoiceStatus.PAID))), F("2 overdue", customer(od(), od())), T("none", c)));
        m.put("c28", List.of(T("2 pending", customer(pe(), pe())), F("3 pending", customer(pe(), pe(), pe())), F("pending + overdue", customer(pe(), od()))));
        m.put("c29", List.of(T("[91 ago]", customerPaying(payment("5", daysAgo(91)))), F("[90 ago]", customerPaying(payment("5", daysAgo(90)))), T("[]", c)));
        m.put("c30", List.of(T("[7 ago]", customerPaying(payment("5", daysAgo(7)))), F("[8 ago]", customerPaying(payment("5", daysAgo(8)))), F("[]", c)));
        m.put("c31", List.of(T("91 ago", withLastPayment(c, daysAgo(91))), F("90 ago", withLastPayment(c, daysAgo(90)))));
        m.put("c32", List.of(T("30 ago", due(daysAgo(30))), T("today", due(daysAgo(0))), F("31 ago", due(daysAgo(31))), F("1 ahead", due(daysAhead(1)))));
        m.put("c33", List.of(T("today", due(daysAhead(0))), T("7 ahead", due(daysAhead(7))), F("8 ahead", due(daysAhead(8))), F("1 ago", due(daysAgo(1)))));
        m.put("c34", List.of(T("31 ahead", due(daysAhead(31))), F("30 ahead", due(daysAhead(30)))));
        m.put("c35", List.of(T("due 5 ago, paid 4 ago", dueVsLast(5, 4)), F("equal", dueVsLast(4, 4)), F("due 3 ago, paid 4 ago", dueVsLast(3, 4))));
        m.put("c36", List.of(T("equal", dueVsLast(4, 4)), T("due after", dueVsLast(3, 4)), F("due before", dueVsLast(5, 4))));
        m.put("c37", List.of(T("equal", dueVsLast(4, 4)), F("1 apart", dueVsLast(5, 4))));
        m.put("c38", List.of(T("+7", dueVsLast(3, 10)), T("-7", dueVsLast(17, 10)), F("+8", dueVsLast(2, 10)), T("0", dueVsLast(10, 10))));
        m.put("c39", List.of(T("+31", dueVsLast(9, 40)), F("+30", dueVsLast(10, 40)), F("-31", dueVsLast(71, 40))));
        m.put("c40", List.of(T("latest 99", customerPaying(payment("99", daysAgo(1)), payment("500", daysAgo(10)))), F("latest 100", customerPaying(payment("100", daysAgo(1)), payment("5", daysAgo(10)))), F("[]", c)));
        m.put("c41", List.of(T("[1000.01,5]", customer(inv("1000.01"), inv("5"))), F("[1000,999]", customer(inv("1000"), inv("999"))), F("[]", c)));
        m.put("c42", List.of(T("latest overdue 600", customer(invoice("600", InvoiceStatus.OVERDUE, daysAgo(2)), invoice("100", InvoiceStatus.OVERDUE, daysAgo(10)))),
                F("latest overdue 100", customer(invoice("100", InvoiceStatus.OVERDUE, daysAgo(2)), invoice("600", InvoiceStatus.OVERDUE, daysAgo(10)))),
                F("latest is paid 900; latest overdue 100", customer(invoice("900", InvoiceStatus.PAID, daysAgo(1)), invoice("100", InvoiceStatus.OVERDUE, daysAgo(5))))));
        m.put("c43", List.of(T("3", customer(od(), od(), od())), F("2", customer(od(), od(), pe()))));
        m.put("c44", List.of(T("1000.01", customer(inv("600"), inv("400.01"))), F("1000", customer(inv("600"), inv("400"))), F("[]", c)));
        m.put("c45", List.of(T("500", customer(inv("500"), inv("1"))), F("499.99", customer(inv("499.99"))), F("[]", c)));
        m.put("c46", List.of(T("2 over", customer(inv("1000.01"), inv("2000"))), F("1 over", customer(inv("1000.01"), inv("1000")))));
        m.put("c47", List.of(T("99.99 in window", customerPaying(payment("60", daysAgo(30)), payment("39.99", daysAgo(1)), payment("500", daysAgo(31)))),
                F("100 in window", customerPaying(payment("60", daysAgo(30)), payment("40", daysAgo(1)))), T("[] (sum 0)", c)));
        m.put("c48", List.of(T("avg 200.01", customer(inv("300"), inv("100.02"))), F("avg 200", customer(inv("300"), inv("100"))), F("[]", c)));
        m.put("c49", List.of(T("301 vs 3x100", withPayments(customer(inv("301")), List.of(payment("100", daysAgo(1))))), F("300 vs 3x100", withPayments(customer(inv("300")), List.of(payment("100", daysAgo(1)))))));
        m.put("c50", List.of(T("100.01 > max 100", invoiceOf(customerPaying(payment("100", daysAgo(1)), payment("50", daysAgo(2))), "100.01")),
                F("100 = max 100", invoiceOf(customerPaying(payment("100", daysAgo(1)), payment("50", daysAgo(2))), "100")), F("no payments", invoiceOf(c, "100"))));
        m.put("c51", List.of());
        m.put("c52", List.of());
        m.put("c53", List.of());
        m.put("c54", List.of());
        m.put("c55", List.of(T("Acme / Acme", order("1", withName(c, "Acme"), new Product("Acme", "x"))), F("Acme / Widget", order("1", withName(c, "Acme"), new Product("Widget", "x")))));
        return m;
    }

    static Invoice od() { return invoice("1", InvoiceStatus.OVERDUE); }

    static Invoice pe() { return invoice("1", InvoiceStatus.PENDING); }

    static Invoice inv(String t) { return invoice(t, InvoiceStatus.PENDING); }

    static Invoice invoiceOf(Customer c) { return invoice("1", InvoiceStatus.PENDING, daysAgo(1), c); }

    static Invoice invoiceOf(Customer c, String total) { return invoice(total, InvoiceStatus.PENDING, daysAgo(1), c); }

    static Invoice due(java.time.LocalDate d) { return rootInvoice("1", InvoiceStatus.PENDING, d); }

    static Invoice dueVsLast(int dueDaysAgo, int lastPaymentDaysAgo) { return invoice("1", InvoiceStatus.PENDING, daysAgo(dueDaysAgo), withLastPayment(customer(), daysAgo(lastPaymentDaysAgo))); }

    // ================================================================== the real consumer path

    /** one SubscriptionEngine with one subscription, wired exactly as in production (onStartup), events via publish(). */
    static final class Sub {
        final List<SubscriptionMatched> fired = Collections.synchronizedList(new ArrayList<>());
        final SubscriptionEngine engine;

        @SuppressWarnings("unchecked")
        Sub(ExpressionEvaluator filter, String eventType) throws Exception {
            var registry = new InMemoryDataSourceRegistry(null, null, null);
            var store = new InMemorySubscriptionStore(null, null, null);
            Event<SubscriptionMatched> ev = mock(Event.class);
            when(ev.fireAsync(any(SubscriptionMatched.class))).thenAnswer(inv -> { fired.add(inv.getArgument(0)); return CompletableFuture.completedFuture(inv.getArgument(0)); });
            var exprs = new DefaultExpressionEngineRegistry(List.of(new MvelExpressionEngine(), new JQExpressionEngine()));
            engine = new SubscriptionEngine(registry, store, ev, exprs);
            store.store(new SubscriptionInput("u1", TENANT, "round 9", eventType, List.of(filter), List.of(new NotificationTarget(TargetType.USER, "u1")), false,
                    new NotificationTemplate("x", null, NotificationSeverity.INFO, "x", null, "x", "x", "x", null), true, null));
            Method start = SubscriptionEngine.class.getDeclaredMethod("onStartup", io.quarkus.runtime.StartupEvent.class);
            start.setAccessible(true);
            start.invoke(engine, (Object) null);
        }

        /** "true" / "false" / "ERR <exception>" (an exception escaping publish). */
        String fires(Object event) {
            fired.clear();
            try {
                engine.publish(event);
            } catch (Throwable t) {
                return "ERR " + brief(t);
            }
            return String.valueOf(!fired.isEmpty());
        }
    }

    /** the same expression evaluated directly (to see the exception the engine hides or throws). */
    static String direct(String engine, String expr, Object event) {
        try {
            var reg = new DefaultExpressionEngineRegistry(List.of(new MvelExpressionEngine(), new JQExpressionEngine()));
            @SuppressWarnings({"unchecked", "rawtypes"})
            var ce = reg.compile(engine, expr, (Class<Map<String, Object>>) (Class) Map.class, Boolean.class, Map.of("$me", "u1"));
            return String.valueOf(ce.eval(props(event)));
        } catch (Throwable t) {
            return "ERR " + brief(t);
        }
    }

    static String jqLang(String expr, Object event) {
        try {
            var ce = new JQExpressionEngine().compile(expr, JsonNode.class, Boolean.class);
            return String.valueOf(ce.eval(JSON.valueToTree(props(event))));
        } catch (Throwable t) {
            return "ERR " + brief(t);
        }
    }

    static String brief(Throwable t) {
        StringBuilder sb = new StringBuilder();
        for (Throwable x = t; x != null; x = x.getCause()) {
            if (x instanceof java.lang.reflect.InvocationTargetException) continue;
            String msg = String.valueOf(x.getMessage()).lines().findFirst().orElse("");
            if (msg.length() > 160) msg = msg.substring(0, 160) + "...";
            sb.append(x.getClass().getSimpleName()).append(": ").append(msg).append(" <- ");
        }
        return sb.toString().replace('\t', ' ');
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> props(Object o) throws Exception {
        Method m = SubscriptionEngine.class.getDeclaredMethod("extractProperties", Object.class);
        m.setAccessible(true);
        return (Map<String, Object>) m.invoke(null, o);
    }

    static String eventType(Object e) { return ((io.casehub.platform.api.subscription.SubscribableEvent) e).type(); }

    // ================================================================== run

    @Test
    void run() throws Exception {
        if (System.getProperty("exp.run") == null) return; // throwaway: runs only with -Dexp.run=round9
        List<String> in = Files.readAllLines(Path.of(Objects.requireNonNull(getClass().getResource("/experiment1015h/trees.tsv")).toURI()));
        Map<String, List<Case>> cases = cases();
        List<String> out = new ArrayList<>();
        out.add("id\tkind\tclause\tcompiled\tmvel\tjq\tcases\tmvel-sub ok\tjq-sub ok\tjq-lang ok\tmvel expr\tjq expr\tdetail");
        int[] tot = new int[8];
        for (String l : in) {
            if (l.startsWith("id\t") || l.isBlank()) continue;
            String[] f = l.split("\t", -1);
            String id = f[0], kind = f[1], text = f[2], tree = f[4];
            List<Case> cs = cases.getOrDefault(id, List.of());
            String mv, jq;
            try { mv = TreeCompiler.compile(Target.MVEL, tree); } catch (Unsupported u) { mv = "UNSUPPORTED: " + u.getMessage(); }
            try { jq = TreeCompiler.compile(Target.JQ, tree); } catch (Unsupported u) { jq = "UNSUPPORTED: " + u.getMessage(); }
            boolean compiled = !mv.startsWith("UNSUPPORTED");
            int okM = 0, okJ = 0, okL = 0;
            StringBuilder detail = new StringBuilder();
            if (compiled) {
                Sub sm = new Sub(new MvelExpressionEvaluator(mv), eventType(cs.get(0).event()));
                Sub sj = jq.startsWith("UNSUPPORTED") ? null : new Sub(new JQExpressionEvaluator(jq), eventType(cs.get(0).event()));
                for (Case c : cs) {
                    String rm = sm.fires(c.event());
                    String rj = sj == null ? "n/a" : sj.fires(c.event());
                    String rl = sj == null ? "n/a" : jqLang(jq, c.event());
                    String exp = String.valueOf(c.expected());
                    if (rm.equals(exp)) okM++; else detail.append("MVEL ").append(c.label()).append(": got ").append(rm).append(" want ").append(exp).append(" [direct: ").append(direct("mvel", mv, c.event())).append("]; ");
                    if (rj.equals(exp)) okJ++; else if (detail.indexOf("JQ-sub") < 0) detail.append("JQ-sub first miss ").append(c.label()).append(": ").append(rj).append(" [direct: ").append(direct("jq", jq, c.event())).append("]; ");
                    if (rl.equals(exp)) okL++; else detail.append("JQ-lang ").append(c.label()).append(": got ").append(rl).append(" want ").append(exp).append("; ");
                }
            }
            tot[0]++;
            if (compiled) tot[1]++;
            tot[2] += cs.size();
            tot[3] += okM;
            tot[4] += okJ;
            tot[5] += okL;
            if (compiled && okM == cs.size()) tot[6]++;
            if (compiled && okL == cs.size()) tot[7]++;
            out.add(String.join("\t", id, kind, text, String.valueOf(compiled), mv.startsWith("UNSUPPORTED") ? "no" : "yes", jq.startsWith("UNSUPPORTED") ? "no" : "yes",
                    String.valueOf(cs.size()), String.valueOf(okM), String.valueOf(okJ), String.valueOf(okL), mv.replace('\t', ' '), jq.replace('\t', ' '), detail.toString()));
        }
        String summary = String.format("round 9: clauses %d, compiled %d, cases %d; MVEL-sub correct %d; JQ-sub correct %d; JQ-lang correct %d; clauses all-correct MVEL-sub %d, JQ-lang %d",
                tot[0], tot[1], tot[2], tot[3], tot[4], tot[5], tot[6], tot[7]);
        out.add("# " + summary);
        out.addAll(engineChecks());
        Path p = Path.of(System.getProperty("exp.out", "target/experiment1015h/results.tsv"));
        Files.createDirectories(p.toAbsolutePath().getParent());
        Files.write(p, out);
        System.out.println(summary + " -> " + p.toAbsolutePath());
        for (String o : out) if (o.startsWith("# E")) System.out.println(o);
    }

    // ================================================================== engine behaviour checks (not clause kinds)

    List<String> engineChecks() throws Exception {
        List<String> r = new ArrayList<>();
        // E1: a top-level list from List.of (non-public runtime class)
        Customer immutable = new Customer(TENANT, "Acme", 650, CustomerStatus.ACTIVE, false, List.of(), List.of(), daysAgo(1));
        r.add("# E1 MVEL `invoices.isEmpty()` over List.of(): sub=" + new Sub(new MvelExpressionEvaluator("invoices.isEmpty()"), "billing.customer").fires(immutable)
                + " direct=" + direct("mvel", "invoices.isEmpty()", immutable));
        // E2: a null top-level value not referenced by the expression
        Customer nullName = withName(customer(), null);
        r.add("# E2 MVEL `creditScore > 600` with name == null: sub=" + new Sub(new MvelExpressionEvaluator("creditScore > 600"), "billing.customer").fires(nullName)
                + " direct=" + direct("mvel", "creditScore > 600", nullName));
        // E3: types pinned by the first event: ArrayList first, then List.of
        Sub pin = new Sub(new MvelExpressionEvaluator("invoices.isEmpty()"), "billing.customer");
        r.add("# E3 MVEL type pinning: first ArrayList=" + pin.fires(customer()) + ", then List.of=" + pin.fires(immutable));
        // E4: JQ over an event containing java.time
        r.add("# E4 JQ `.creditScore > 600` (event has LocalDate): sub=" + new Sub(new JQExpressionEvaluator(".creditScore > 600"), "billing.customer").fires(withScore(customer(), 700))
                + " direct=" + direct("jq", ".creditScore > 600", withScore(customer(), 700)));
        // E5: null navigation: invoice whose customer is null, clause c20 (credit score of the customer < 500)
        Invoice orphan = invoice("1", InvoiceStatus.PENDING, daysAgo(1), null);
        r.add("# E5 null related thing (invoice.customer == null) for c20: MVEL-sub=" + new Sub(new MvelExpressionEvaluator("customer.creditScore < 500"), "billing.invoice").fires(orphan)
                + " JQ-lang guarded=" + jqLang("(.customer.creditScore != null) and (.customer.creditScore < 500)", orphan) + " JQ-lang unguarded=" + jqLang(".customer.creditScore < 500", orphan));
        // E6: does a throwing filter stop a second subscription on the same event type?
        r.add("# E6 see detail of E1/E2: an exception in a filter " + (new Sub(new MvelExpressionEvaluator("invoices.isEmpty()"), "billing.customer").fires(immutable).startsWith("ERR") ? "escapes publish()" : "is swallowed (no match)"));
        // E8: a referenced null after the expression compiled on a non-null first event
        Sub late = new Sub(new MvelExpressionEvaluator("customer.creditScore < 500"), "billing.invoice");
        r.add("# E8 MVEL null after compile: first (customer 400)=" + late.fires(invoiceOf(withScore(customer(), 400))) + ", then customer null=" + late.fires(orphan));
        // E9: MVEL3 rewrites == / != with a BigDecimal operand into compareTo, also against null
        r.add("# E9 MVEL `java.math.BigDecimal t = null; return t == null;` => " + direct("mvel", "java.math.BigDecimal t = null; return t == null;", customer())
                + " ; with Objects.isNull => " + direct("mvel", "java.math.BigDecimal t = null; return java.util.Objects.isNull(t);", customer()));
        // E7: $me is bound for MVEL, not for JQ
        r.add("# E7 $me: MVEL=" + direct("mvel", "$me == \"u1\"", customer()) + " JQ=" + direct("jq", "$me == \"u1\"", customer()));
        return r;
    }
}
