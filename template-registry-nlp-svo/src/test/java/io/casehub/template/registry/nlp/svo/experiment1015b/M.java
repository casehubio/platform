package io.casehub.template.registry.nlp.svo.experiment1015b;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** THROWAWAY experiment (#1015 round 2): data-driven model descriptor + derived lexicon. */
final class M {

    enum Kind { NUMBER, MONEY, DATE, STRING, ENUM, ENTITY, COLLECTION, DURATION, TERM }

    record VType(Kind kind, String cls) {
        @Override public String toString() { return cls == null ? kind.name() : kind + "<" + cls + ">"; }
    }

    record Prop(String owner, String name, String phrase, VType type) {}

    final Map<String, String> typeWords = new LinkedHashMap<>();   // singular phrase -> type
    final Map<String, String> typePlurals = new LinkedHashMap<>();
    final Map<String, Map<String, Prop>> props = new LinkedHashMap<>(); // owner -> phrase -> prop
    final Map<String, List<String>> enums = new LinkedHashMap<>();
    final Set<String> terms = new LinkedHashSet<>();
    final List<String> dump = new ArrayList<>();
    /** smart = acronym-aware camel split + irregular plural table; naive = round 1 derivation. */
    final boolean smart;
    private final Map<String, List<String>> raw = new LinkedHashMap<>();

    M(boolean smart) { this.smart = smart; }

    M enumType(String name, String... consts) { enums.put(name, List.of(consts)); return this; }

    M entity(String name, String... specs) {
        raw.computeIfAbsent(name, k -> new ArrayList<>()).addAll(List.of(specs));
        return this;
    }

    M term(String... t) { terms.addAll(List.of(t)); return this; }

    M build() {
        for (String c : raw.keySet()) {
            String w = split(c);
            typeWords.put(w, c);
            typePlurals.put(plural(w), c);
            dump.add("type  " + c + " -> '" + w + "' / '" + plural(w) + "'");
        }
        for (var e : raw.entrySet()) {
            Map<String, Prop> m = new LinkedHashMap<>();
            for (String spec : e.getValue()) {
                String[] p = spec.split(":");
                Prop prop = new Prop(e.getKey(), p[0], split(p[0]), vtype(p[1]));
                m.put(prop.phrase(), prop);
                dump.add("prop  " + e.getKey() + "." + p[0] + " -> '" + prop.phrase() + "' : " + prop.type());
            }
            props.put(e.getKey(), m);
        }
        return this;
    }

    private VType vtype(String t) {
        if (t.endsWith("*")) return new VType(Kind.COLLECTION, t.substring(0, t.length() - 1));
        if (enums.containsKey(t)) return new VType(Kind.ENUM, t);
        if (raw.containsKey(t)) return new VType(Kind.ENTITY, t);
        return new VType(Kind.valueOf(t), null);
    }

    String split(String camel) {
        String s = camel;
        if (smart) s = s.replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2");
        return s.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase();
    }

    String plural(String w) {
        if (smart && w.equals("person")) return "people";
        if (smart && (w.endsWith("ch") || w.endsWith("sh"))) return w + "es";
        if (w.endsWith("y") && !w.matches(".*[aeiou]y")) return w.substring(0, w.length() - 1) + "ies";
        if (w.endsWith("s") || w.endsWith("x")) return w + "es";
        return w + "s";
    }

    String singular(String w) {
        if (smart && w.equals("people")) return "person";
        if (smart && (w.endsWith("sses") || w.endsWith("xes") || w.endsWith("ches") || w.endsWith("shes")))
            return w.substring(0, w.length() - 2);
        if (w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("s")) return w.substring(0, w.length() - 1);
        return w;
    }

    static String enumPhrase(String constant) { return constant.toLowerCase().replace('_', ' '); }

    String enumConst(String enumName, String phrase) {
        for (String c : enums.get(enumName)) if (enumPhrase(c).equals(phrase)) return c;
        return null;
    }

    Prop prop(String owner, String phrase) {
        Map<String, Prop> m = props.get(owner);
        return m == null ? null : m.get(phrase);
    }

    /** Every phrase the lexicon knows (for lexicon-first scanning), and every model-derived NAME (for the lint). */
    Map<String, String> names() {
        Map<String, String> out = new LinkedHashMap<>(); // phrase -> where from
        typeWords.forEach((w, c) -> out.putIfAbsent(w, "type " + c));
        props.forEach((o, m) -> m.forEach((ph, p) -> out.putIfAbsent(ph, "prop " + o + "." + p.name())));
        enums.forEach((n, cs) -> cs.forEach(c -> out.putIfAbsent(enumPhrase(c), "enum " + n + "." + c)));
        terms.forEach(t -> out.putIfAbsent(t, "term"));
        return out;
    }

    Set<String> scanPhrases() {
        Set<String> out = new LinkedHashSet<>(names().keySet());
        out.addAll(typePlurals.keySet());
        props.values().forEach(m -> m.values().forEach(p -> {
            if (p.type().kind() == Kind.COLLECTION) out.add(singular(p.phrase()));
        }));
        return out;
    }

    // ---------- models ----------

    /** Round 1 model (incl. its 5 adversarial props) + schema v1 data model (payments, Product, Order) + Account. */
    static M union(boolean smart) { return unionRaw(smart).build(); }

    private static M unionRaw(boolean smart) {
        M m = new M(smart);
        m.enumType("CustomerStatus", "ACTIVE", "SUSPENDED", "CLOSED");
        m.enumType("InvoiceStatus", "PENDING", "OVERDUE", "PAID");
        m.enumType("Team", "COLLECTIONS", "LEGAL", "BACK_OFFICE", "ACCOUNT_MANAGER");
        m.enumType("Recipient", "ACCOUNT_MANAGER", "COMPLIANCE");
        m.entity("Customer", "name:STRING", "creditScore:NUMBER", "status:CustomerStatus", "invoices:Invoice*",
                "payments:Payment*", "lastPaymentDate:DATE", "dateOfBirth:DATE", "daysInArrears:NUMBER");
        m.entity("Invoice", "total:MONEY", "status:InvoiceStatus", "dueDate:DATE", "customer:Customer",
                "amountOverLimit:MONEY", "taxAndFees:MONEY", "billTo:Customer");
        m.entity("Payment", "amount:MONEY", "date:DATE", "customer:Customer");
        m.entity("Product", "name:STRING", "category:STRING", "orders:Order*");
        m.entity("Order", "amount:MONEY", "date:DATE", "customer:Customer", "product:Product");
        m.entity("Account");
        m.term("high-risk", "dormant", "key-account", "key account", "delinquent", "trending");
        return m;
    }

    /** union + 18 awkward properties and 3 awkward types. */
    static M harsh(boolean smart) {
        M m = unionRaw(smart);
        m.entity("Person", "fullName:STRING");
        m.entity("Category", "code:STRING");
        m.entity("Address", "city:STRING");
        m.entity("Customer", "isActive:STRING", "numberOfEmployees:NUMBER", "timeToPay:NUMBER", "ordersInProgress:NUMBER",
                "notBefore:DATE", "termsAndConditionsDate:DATE", "toDoCount:NUMBER", "addresses:Address*", "contacts:Person*");
        m.entity("Invoice", "payAtLeast:MONEY", "amountBetweenTiers:MONEY", "balanceUnderReview:MONEY", "asIsValue:MONEY",
                "vatAmount:MONEY", "dueDateUTC:DATE", "URLPath:STRING", "carriedOver:MONEY", "categories:Category*");
        return m.build();
    }
}
