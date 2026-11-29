package exp.boundary.v2;

import exp.boundary.v2.V2.*;

import java.util.ArrayList;
import java.util.List;

/** The 12 round 1 rules re-expressed in the v2 model, plus reach, scale and lint rules. */
public final class Rules2 {
    private Rules2() {}

    public static long usd(long d) {
        return d * 100;
    }

    public static long days(long d) {
        return d * 24;
    }

    /** Round 1 assumptions made explicit: money in whole dollars (step 100 cents), dates in days (step 24 hours). */
    public static Schema schema() {
        Schema s = new Schema();
        s.put("Customer", "creditScore", Kind.NUMBER, 1);
        s.put("Customer", "creditLimit", Kind.MONEY, 100);
        s.put("Customer", "tier", Kind.ENUM, 1, "STANDARD", "SILVER", "GOLD");
        s.put("Customer", "region", Kind.ENUM, 1, "EU", "US", "APAC");
        s.put("Customer", "since", Kind.DATE, 24);
        s.put("Invoice", "customer", Kind.REF, 1);
        s.put("Invoice", "total", Kind.MONEY, 100);
        s.put("Invoice", "status", Kind.ENUM, 1, "DRAFT", "SENT", "OVERDUE", "DISPUTED", "PAID");
        s.put("Invoice", "dueDate", Kind.DATE, 24);
        s.put("Invoice", "issued", Kind.DATE, 24);
        s.put("Payment", "customer", Kind.REF, 1);
        s.put("Payment", "date", Kind.DATE, 24);
        s.put("Payment", "amount", Kind.MONEY, 100);
        for (int i = 0; i < 20; i++) s.put("Wide", "n" + i, Kind.NUMBER, 1);
        return s;
    }

    static final Binding C = new Binding("c", "Customer", "customer", null, null);
    static final Binding INV = new Binding("inv", "Invoice", "invoice", "customer", "c");
    static final Binding PAY = new Binding("pay", "Payment", "payment", "customer", "c");
    static final Binding INV0 = new Binding("inv", "Invoice", "invoice", null, null);

    static Ref r(String var, String prop) {
        return new Ref(var, prop);
    }

    static Cond cmp(Ref ref, Op op, long c) {
        return new Cmp(ref, op, 1, null, c);
    }

    static Cond rel(Ref left, Op op, long k, Ref right) {
        return new Cmp(left, op, k, right, 0);
    }

    static Cond status(String var, String v) {
        return new EnumIs(r(var, "status"), v, false);
    }

    static Cond pay(boolean negated, long windowDays) {
        return new Exists("Payment", "customer", "c", negated, "date", days(windowDays));
    }

    static Rule rule(String name, List<Binding> bs, Cond c) {
        return new Rule(name, schema(), bs, c);
    }

    public static List<Rule> twelve() {
        List<Rule> rules = new ArrayList<>();
        rules.add(rule("R01 single comparison", List.of(INV0), cmp(r("inv", "total"), Op.GT, usd(10000))));
        rules.add(rule("R02 conjunction of two", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"), cmp(r("c", "creditScore"), Op.LT, 600)))));
        rules.add(rule("R03 any-of inside all-of", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"),
                        new Any(List.of(cmp(r("inv", "total"), Op.GT, usd(10000)), pay(true, 90)))))));
        rules.add(rule("R04 between", List.of(C, INV),
                new All(List.of(new Between(r("c", "creditScore"), 500, 650),
                        cmp(r("inv", "total"), Op.GE, usd(5000))))));
        rules.add(rule("R05 negated group", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"),
                        new Not(new Any(List.of(new EnumIs(r("c", "tier"), "GOLD", false),
                                cmp(r("c", "creditScore"), Op.GE, 750))))))));
        rules.add(rule("R06 two facts of same type",
                List.of(C, new Binding("a", "Invoice", "first invoice", "customer", "c"),
                        new Binding("b", "Invoice", "second invoice", "customer", "c")),
                new All(List.of(status("a", "OVERDUE"), cmp(r("a", "total"), Op.GT, usd(5000)),
                        status("b", "OVERDUE"), cmp(r("b", "total"), Op.GT, usd(1000))))));
        rules.add(rule("R07 redundant condition", List.of(C, INV),
                new All(List.of(cmp(r("inv", "total"), Op.GT, usd(10000)), cmp(r("inv", "total"), Op.GT, usd(5000)),
                        status("inv", "OVERDUE")))));
        rules.add(rule("R08 interacting thresholds", List.of(INV0),
                new All(List.of(cmp(r("inv", "total"), Op.GT, usd(100)), cmp(r("inv", "total"), Op.LT, usd(200))))));
        rules.add(rule("R09 enum-heavy", List.of(C, INV),
                new All(List.of(new Any(List.of(status("inv", "OVERDUE"), status("inv", "DISPUTED"))),
                        new EnumIs(r("c", "tier"), "GOLD", true),
                        new Any(List.of(new EnumIs(r("c", "region"), "EU", false),
                                new EnumIs(r("c", "tier"), "STANDARD", false)))))));
        rules.add(rule("R10 time-window-heavy", List.of(C, INV),
                new All(List.of(cmp(r("c", "since"), Op.GE, days(365)), cmp(r("inv", "dueDate"), Op.GT, days(30)),
                        cmp(r("inv", "issued"), Op.LE, days(180)), pay(false, 365), pay(true, 60)))));
        rules.add(rule("S11 property vs property", List.of(C, INV),
                new All(List.of(rel(r("inv", "total"), Op.GT, 1, r("c", "creditLimit")), status("inv", "OVERDUE")))));
        rules.add(rule("S12 prop vs prop + constants", List.of(C, INV),
                new All(List.of(rel(r("inv", "total"), Op.GT, 1, r("c", "creditLimit")),
                        cmp(r("c", "creditLimit"), Op.GE, usd(5000)), cmp(r("inv", "total"), Op.LT, usd(20000))))));
        return rules;
    }

    static Cond overdueCount(Op op, long n) {
        return new Count("Invoice", "customer", "c", "status", "OVERDUE", op, n);
    }

    static Cond totalSum(Op op, long dollars) {
        return new Sum("Invoice", "customer", "c", "total", op, usd(dollars), false);
    }

    /** Task 5: features round 1 could not reach. */
    public static List<Rule> reach() {
        List<Rule> rules = new ArrayList<>();
        rules.add(rule("A1 count", List.of(C), overdueCount(Op.GE, 3)));
        rules.add(rule("A2 sum", List.of(C), totalSum(Op.GT, 1_000_000)));
        rules.add(rule("A3 arithmetic", List.of(C, INV, PAY), rel(r("inv", "total"), Op.GT, 2, r("pay", "amount"))));
        rules.add(rule("A4 chain of two", List.of(C, INV, PAY),
                new All(List.of(rel(r("inv", "total"), Op.GT, 1, r("c", "creditLimit")),
                        rel(r("c", "creditLimit"), Op.GT, 1, r("pay", "amount"))))));
        rules.add(rule("A5 tight chain + constants", List.of(C, INV),
                new All(List.of(cmp(r("c", "creditLimit"), Op.GE, usd(5000)), cmp(r("inv", "total"), Op.LT, usd(5500)),
                        rel(r("inv", "total"), Op.GT, 1, r("c", "creditLimit"))))));
        rules.add(rule("A6 count + sum + bound invoice", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"), overdueCount(Op.GE, 3), totalSum(Op.GT, 50_000)))));
        rules.add(rule("A7 cyclic chain", List.of(C, INV, PAY),
                new All(List.of(rel(r("inv", "total"), Op.GT, 1, r("c", "creditLimit")),
                        rel(r("c", "creditLimit"), Op.GT, 1, r("pay", "amount")),
                        new Cmp(r("pay", "amount"), Op.GT, 1, r("inv", "total"), -usd(1000))))));
        rules.add(rule("A8 overlapping counts", List.of(C),
                new All(List.of(overdueCount(Op.GE, 3), new Count("Invoice", "customer", "c", null, null, Op.LE, 4)))));
        rules.add(rule("A9 count + per-invoice limit + sum cap", List.of(C, INV),
                new All(List.of(cmp(r("inv", "total"), Op.GT, usd(600)), overdueCount(Op.GE, 3),
                        totalSum(Op.LT, 1000)))));
        return rules;
    }

    static final Binding W = new Binding("w", "Wide", "record", null, null);

    public static Rule wideAll(int n) {
        List<Cond> kids = new ArrayList<>();
        for (int i = 0; i < n; i++) kids.add(cmp(r("w", "n" + i), Op.GT, 100L * (i + 1)));
        return rule("all-of " + n, List.of(W), new All(kids));
    }

    public static Rule wideAny(int n) {
        List<Cond> kids = new ArrayList<>();
        for (int i = 0; i < n; i++) kids.add(cmp(r("w", "n" + i), Op.GT, 100L * (i + 1)));
        return rule("any-of " + n, List.of(W), new Any(kids));
    }

    /** all-of n any-of pairs = 2n leaves. */
    public static Rule widePairs(int n) {
        List<Cond> kids = new ArrayList<>();
        for (int i = 0; i < n; i++)
            kids.add(new Any(List.of(cmp(r("w", "n" + (2 * i)), Op.GT, 100L * (i + 1)),
                    cmp(r("w", "n" + (2 * i + 1)), Op.LT, 50L * (i + 1)))));
        return rule("all-of " + n + " any-of pairs", List.of(W), new All(kids));
    }

    /** Task 6: rules with a known defect. */
    public static List<Rule> lint() {
        List<Rule> rules = new ArrayList<>();
        rules.add(rule("L1 never fires (numeric)", List.of(INV0),
                new All(List.of(cmp(r("inv", "total"), Op.GT, usd(200)), cmp(r("inv", "total"), Op.LT, usd(100))))));
        rules.add(rule("L2 never fires (enum)", List.of(INV0),
                new All(List.of(status("inv", "OVERDUE"), status("inv", "PAID")))));
        rules.add(rule("L3 dead any-of branch (subsumed threshold)", List.of(INV0),
                new Any(List.of(cmp(r("inv", "total"), Op.GT, usd(100)), cmp(r("inv", "total"), Op.GT, usd(50))))));
        rules.add(rule("L4 dead any-of branch (absorbed group)", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"),
                        new Any(List.of(cmp(r("inv", "total"), Op.GT, usd(10000)),
                                new All(List.of(cmp(r("inv", "total"), Op.GT, usd(20000)),
                                        cmp(r("c", "creditScore"), Op.LT, 600)))))))));
        rules.add(rule("L5 never fires (window)", List.of(C), new All(List.of(pay(false, 30), pay(true, 60)))));
        return rules;
    }
}
