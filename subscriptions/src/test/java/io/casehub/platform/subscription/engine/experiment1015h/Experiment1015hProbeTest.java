package io.casehub.platform.subscription.engine.experiment1015h;

import io.casehub.platform.expression.DefaultExpressionEngineRegistry;
import io.casehub.platform.expression.JQExpressionEngine;
import io.casehub.platform.expression.MvelExpressionEngine;
import io.casehub.platform.subscription.engine.SubscriptionEngine;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static io.casehub.platform.subscription.engine.experiment1015h.Billing.*;

/**
 * THROWAWAY experiment (#1015 round 9): probes single language features of the MVEL and JQ engines over the flat map
 * that SubscriptionEngine.extractProperties builds (called by reflection, unchanged). Run with -Dexp.probe=mvel|jq,
 * -Dexp.root=customer|invoice|order and -Dexp.exprFile=<one expression per line>. Prints one line per expression.
 */
class Experiment1015hProbeTest {

    @Test
    void probe() throws Exception {
        String engine = System.getProperty("exp.probe");
        if (engine == null) return;
        var reg = new DefaultExpressionEngineRegistry(List.of(new MvelExpressionEngine(), new JQExpressionEngine()));
        Customer c = withPayments(withInvoices(withVip(customer(), true),
                List.of(invoice("600", InvoiceStatus.OVERDUE, daysAgo(5)), invoice("50", InvoiceStatus.PAID, daysAgo(40)))),
                List.of(payment("30", daysAgo(3)), payment("70", daysAgo(50))));
        Object root = switch (System.getProperty("exp.root", "customer")) {
            case "invoice" -> invoice("600", InvoiceStatus.OVERDUE, daysAgo(5), c);
            case "order" -> order("99", c, new Product("Acme", "tools"));
            case "customerAL" -> withPayments(withInvoices(c, new java.util.ArrayList<>(c.invoices())), new java.util.ArrayList<>(c.payments()));
            case "customerEmpty" -> customer();
            case "customerOneEmpty" -> withPayments(c, new java.util.ArrayList<>());
            case "customerNull" -> new Customer(TENANT, null, 0, null, false, null, null, null);
            default -> c;
        };
        Map<String, Object> ctx = props(root);
        System.out.println("PROBE context keys: " + ctx.keySet());
        if (engine.equals("bisect")) {
            for (var en : ctx.entrySet()) {
                Map<String, Object> one = new java.util.HashMap<>();
                one.put("creditScore", 1);
                one.put(en.getKey(), en.getValue());
                String r;
                try {
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    var ce = new MvelExpressionEngine().compile("creditScore > 0", (Class<Map<String, Object>>) (Class) Map.class, Boolean.class, Map.of());
                    r = String.valueOf(ce.eval(one));
                } catch (Throwable t) { r = "ERR " + t.getCause(); }
                System.out.println("PROBE bisect " + en.getKey() + " (" + (en.getValue() == null ? "null" : en.getValue().getClass().getName()) + ") => " + r);
            }
            return;
        }
        for (String e : java.nio.file.Files.readAllLines(java.nio.file.Path.of(System.getProperty("exp.exprFile")))) {
            if (e.isBlank() || e.startsWith("#")) continue;
            String r;
            try {
                if (engine.equals("jqjson")) {
                    var ce = reg.compile("jq", e.trim(), com.fasterxml.jackson.databind.JsonNode.class, Boolean.class, Map.of());
                    r = String.valueOf(ce.eval(Experiment1015hTest.JSON.valueToTree(ctx)));
                } else {
                @SuppressWarnings({"unchecked", "rawtypes"})
                var ce = reg.compile(engine, e.trim(), (Class<Map<String, Object>>) (Class) Map.class, Boolean.class, Map.of("$me", "u1"));
                r = String.valueOf(ce.eval(ctx));
                }
            } catch (Throwable t) {
                Throwable x = t;
                StringBuilder sb = new StringBuilder("ERR ");
                while (x != null) { sb.append(x.getClass().getSimpleName()).append(": ").append(String.valueOf(x.getMessage()).lines().limit(3).reduce("", (a, b) -> a + " / " + b)).append(" <- "); x = x.getCause(); }
                r = sb.toString();
            }
            System.out.println("PROBE " + engine + " | " + e.trim() + " => " + r);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> props(Object o) throws Exception {
        Method m = SubscriptionEngine.class.getDeclaredMethod("extractProperties", Object.class);
        m.setAccessible(true);
        return (Map<String, Object>) m.invoke(null, o);
    }
}
