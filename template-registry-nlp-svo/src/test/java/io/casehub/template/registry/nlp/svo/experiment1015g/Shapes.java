package io.casehub.template.registry.nlp.svo.experiment1015g;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 8): generates the clause-shape catalogue from the checker itself (the templates the round 4
 * checker registers with schema v2.1, and the event clauses of each model), with one example per shape and model that the
 * stack was seen to accept (L0, with context lines where the shape needs an earlier thing).
 */
final class Shapes {

    static final Map<String, String> ROLE = new LinkedHashMap<>();
    static {
        ROLE.put("property", "a property path of a thing: `a customer's credit score`, `the invoice's total`, `the total of the invoice`, `the number of overdue invoices of the customer`; the shape's binder decides which kinds it takes (numbers / money for comparisons, any for is / is not)");
        ROLE.put("value", "a literal (`$500`, `50`, `\"Gold\"`), a state word of the property (`overdue`), a defined term, or another property / thing of the same type");
        ROLE.put("low", "a number or amount (lower bound)");
        ROLE.put("high", "a number or amount (upper bound)");
        ROLE.put("thing", "a thing: introduced (`a customer`, `an overdue invoice B`, `another order`) or referred to (`the customer`, `customer A`, `the customer of the invoice`)");
        ROLE.put("other-thing", "a second thing, same rules as <thing>");
        ROLE.put("owner", "a thing that owns a relationship (`a customer`, `the customer`)");
        ROLE.put("things", "a related collection by its plural type word, optionally with state words / terms before it (`overdue invoices`, `payments`)");
        ROLE.put("count", "a whole number in digits (`3`)");
        ROLE.put("duration", "`<number> <unit>`: seconds, minutes, hours, days, weeks, months, years");
        ROLE.put("date", "a date or time property path (`the invoice's due date`), or an event (its time)");
        ROLE.put("other-date", "a date or time property path of a thing already in scope");
        ROLE.put("anchor", "an event or date already in scope (`the login failure`)");
        ROLE.put("event", "an event type word with an article (`a purchase`)");
    }

    private static String a(String w) { return (w.matches("^[aeiou].*") ? "an " : "a ") + w; }

    private record Ex(List<String> pre, String item) {}

    /** candidate examples for a template; the first one the checker accepts is printed. */
    private static List<Ex> candidates(String id, G.M m) {
        List<Ex> out = new ArrayList<>();
        List<String[]> num = new ArrayList<>(), en = new ArrayList<>(), dates = new ArrayList<>(), lists = new ArrayList<>();
        for (var e : m.props.entrySet()) {
            if (m.event.get(e.getKey())) continue;
            String w = m.word.get(e.getKey());
            for (var p : e.getValue().entrySet()) {
                String k = p.getValue()[0];
                if (k.equals("NUMBER") || k.equals("MONEY")) num.add(new String[] {w, p.getKey(), k.equals("MONEY") ? "$500" : "50", k.equals("MONEY") ? "$900" : "90"});
                if (k.equals("ENUM")) en.add(new String[] {w, p.getKey(), m.enums.get(p.getValue()[1]).get(0)});
                if (k.equals("DATE")) dates.add(new String[] {w, p.getKey(), e.getKey()});
                if (k.equals("LIST") && m.word.containsKey(p.getValue()[1])) lists.add(new String[] {w, p.getKey(), m.word.get(p.getValue()[1]), p.getValue()[1]});
            }
        }
        List<String> evs = new ArrayList<>();
        for (var e : m.event.entrySet()) if (e.getValue()) evs.add(m.word.get(e.getKey()));
        String cmp = switch (id) { case "GT" -> "is over"; case "LT" -> "is under"; case "GE" -> "is at least"; case "LE" -> "is at most"; case "DROPS" -> "drops below"; case "RISES" -> "rises above"; default -> null; };
        if (cmp != null) for (String[] n : num) out.add(new Ex(List.of(), a(n[0]) + "'s " + n[1] + " " + cmp + " " + n[2]));
        if (id.equals("BETWEEN")) for (String[] n : num) out.add(new Ex(List.of(), a(n[0]) + "'s " + n[1] + " is between " + n[2] + " and " + n[3]));
        if (id.equals("EQ")) for (String[] e : en) { out.add(new Ex(List.of(), a(e[0]) + " is " + e[2])); out.add(new Ex(List.of(), a(e[0]) + "'s " + e[1] + " is " + e[2])); }
        if (id.equals("NE")) for (String[] e : en) out.add(new Ex(List.of(), a(e[0]) + "'s " + e[1] + " is not " + e[2]));
        if (id.equals("BECOMES")) for (String[] e : en) out.add(new Ex(List.of(), a(e[0]) + " becomes " + e[2]));
        for (String[] l : lists) {
            String pl = G.plural(l[2]);
            switch (id) {
                case "HAS" -> out.add(new Ex(List.of(), a(l[0]) + " has " + a(l[2])));
                case "HAS_NO" -> out.add(new Ex(List.of(), a(l[0]) + " has no " + pl));
                case "HAS_NO_OTHER" -> out.add(new Ex(List.of(a(l[0]) + " has " + a(l[2])), "the " + l[0] + " has no other " + pl));
                case "HAS_GE" -> out.add(new Ex(List.of(), a(l[0]) + " has at least 3 " + pl));
                case "HAS_LE" -> out.add(new Ex(List.of(), a(l[0]) + " has at most 3 " + pl));
                case "HAS_EQ" -> out.add(new Ex(List.of(), a(l[0]) + " has exactly 3 " + pl));
                case "HAD_NO" -> { out.add(new Ex(List.of(), a(l[0]) + " has had no " + pl + " in 30 days")); out.add(new Ex(List.of(), a(l[0]) + " has had no " + pl + " in the last 30 days")); }
                case "HAD" -> { out.add(new Ex(List.of(), a(l[0]) + " has had " + a(l[2]) + " in 30 days")); out.add(new Ex(List.of(), a(l[0]) + " has had " + a(l[2]) + " in the last 30 days")); }
                case "HAD_NO_ANCHORED", "HAD_ANCHORED" -> {
                    for (String ev : evs) {
                        String q = id.equals("HAD_NO_ANCHORED") ? " has had no " + pl : " has had " + a(l[2]);
                        out.add(new Ex(List.of(a(ev) + " occurs"), a(l[0]) + q + " in the 30 days before the " + ev));
                        out.add(new Ex(List.of(a(ev) + " occurs"), a(l[0]) + q + " within 30 days of the " + ev));
                    }
                }
                default -> { }
            }
        }
        if (id.equals("EXISTS")) for (String w : m.typeWords.keySet()) out.add(new Ex(List.of(), "there is " + a(w)));
        if (id.equals("NOT_EXISTS")) for (var e : m.typePlurals.entrySet()) if (!m.event.get(e.getValue())) out.add(new Ex(List.of(), "there is no " + e.getKey()));
        String now = switch (id) { case "AGO_GT" -> "is more than 30 days ago"; case "WITHIN_LAST" -> "is within the last 30 days"; case "WITHIN_NEXT" -> "is within the next 30 days"; case "AWAY_GT" -> "is more than 30 days away"; default -> null; };
        if (now != null) for (String[] d : dates) out.add(new Ex(List.of(), a(d[0]) + "'s " + d[1] + " " + now));
        String rel = switch (id) {
            case "BEFORE" -> "is before"; case "AFTER" -> "is after"; case "SAME_DAY" -> "is on the same day as"; case "ON_OR_BEFORE" -> "is on or before"; case "ON_OR_AFTER" -> "is on or after";
            case "WITHIN_OF" -> "is within 3 days of"; case "WITHIN_AFTER" -> "is within 3 days after"; case "WITHIN_BEFORE" -> "is within 3 days before";
            case "GT_AFTER" -> "is more than 3 days after"; case "GT_BEFORE" -> "is more than 3 days before"; default -> null; };
        if (rel != null) {
            for (String[] d1 : dates) for (String[] d2 : dates) if (d1[0].equals(d2[0]) && !d1[1].equals(d2[1])) out.add(new Ex(List.of(), a(d1[0]) + "'s " + d1[1] + " " + rel + " the " + d2[0] + "'s " + d2[1]));
            for (String[] d1 : dates) for (String[] d2 : dates) if (!d1[0].equals(d2[0])) out.add(new Ex(List.of("there is " + a(d2[0])), a(d1[0]) + "'s " + d1[1] + " " + rel + " the " + d2[0] + "'s " + d2[1]));
        }
        if (id.equals("SAME") || id.equals("DIFFERENT")) for (String[] n : num) out.add(new Ex(List.of(), a(n[0]) + " A and " + a(n[0]) + " B have " + (id.equals("SAME") ? "the same " : "different ") + n[1]));
        if (id.startsWith("EVENT_") && !id.equals("EVENT_OCCURS")) out.add(new Ex(List.of(), V.shapes(m).canonical(id)));
        if (id.equals("EVENT_OCCURS")) for (String ev : evs) out.add(new Ex(List.of(), a(ev) + " occurs"));
        return out;
    }

    private static String example(String id, G.M m) {
        for (Ex e : candidates(id, m)) {
            G.R4 r = G.check4(m, H.rule(e.pre(), e.item()));
            if (!r.status().equals("ACCEPTED")) continue;
            return (e.pre().isEmpty() ? "" : "(after `" + String.join("`, `", e.pre()) + "`) ") + "`" + e.item() + "`";
        }
        return "—";
    }

    static String catalogue(List<String> models) {
        StringBuilder sb = new StringBuilder();
        Map<String, G.M> ms = new LinkedHashMap<>();
        for (String n : models) ms.put(n, G.model(n));
        G.M first = ms.values().iterator().next();
        V.Shapes s0 = V.shapes(first);
        sb.append("## Condition shapes (all models)\n\n");
        sb.append("Generated by `Experiment1015gTest#shapes` from the round 4 checker (schema v2.1 on). The condition shapes are registered identically for every model; the examples show that the model's vocabulary can fill them. `—` = no example of the generated kinds was accepted for that model (the model lacks the needed properties).\n\n");
        sb.append("| Shape id | Canonical pattern (rendering target) | Other registered wordings | Critical classes | ");
        for (String n : models) sb.append("Example (").append(n).append(") | ");
        sb.append("\n|---|---|---|---|");
        for (String n : models) sb.append("---|");
        sb.append('\n');
        for (var e : s0.patterns.entrySet()) {
            if (e.getKey().startsWith("EVENT_")) continue;
            List<String> ps = e.getValue();
            List<String> cls = new ArrayList<>();
            for (String p : ps) cls.add(String.valueOf(V.classes(V.norm(p.replaceAll("<[a-z-]+>", " ")).low())));
            sb.append("| ").append(e.getKey()).append(" | `").append(ps.get(0)).append("` | ").append(ps.size() > 1 ? "`" + String.join("`, `", ps.subList(1, ps.size())) + "`" : "").append(" | ")
                    .append(String.join(" / ", new java.util.LinkedHashSet<>(cls))).append(" | ");
            for (G.M m : ms.values()) sb.append(example(e.getKey(), m).replace("|", "\\|")).append(" | ");
            sb.append('\n');
        }
        sb.append("\n## Slots (roles) of the condition shapes\n\n| Role | What fills it |\n|---|---|\n");
        for (var r : ROLE.entrySet()) sb.append("| `<").append(r.getKey()).append(">` | ").append(r.getValue()).append(" |\n");
        sb.append("\n## Event shapes (per model)\n\nEvent clauses are matched in condition position too. `EVENT_<event word>` is the model's fixed clause (no slots); `EVENT_OCCURS` is the general form.\n\n");
        for (G.M m : ms.values()) {
            sb.append("### ").append(m.name).append("\n\n| Shape id | Canonical pattern | Example |\n|---|---|---|\n");
            for (var e : V.shapes(m).patterns.entrySet()) {
                if (!e.getKey().startsWith("EVENT_")) continue;
                sb.append("| ").append(e.getKey()).append(" | `").append(e.getValue().get(0)).append("` | ").append(example(e.getKey(), m)).append(" |\n");
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
