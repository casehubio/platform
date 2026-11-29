package exp.boundary;

import exp.boundary.Model.*;

import java.util.ArrayList;
import java.util.List;

/** Ten hand-built rules of increasing complexity, plus stretch cases. */
public final class Rules {
    private Rules() {}

    static final Binding C = new Binding("c", "Customer", "customer", null, null);
    static final Binding INV = new Binding("inv", "Invoice", "invoice", "customer", "c");

    static Ref r(String var, String prop) {
        return new Ref(var, prop);
    }

    static Cond status(String var, String v) {
        return new EnumIs(r(var, "status"), v, false);
    }

    public static List<Rule> ten() {
        List<Rule> rules = new ArrayList<>();
        rules.add(new Rule("R01 single comparison",
                List.of(new Binding("inv", "Invoice", "invoice", null, null)),
                new Cmp(r("inv", "total"), Op.GT, 10000)));
        rules.add(new Rule("R02 conjunction of two", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"), new Cmp(r("c", "creditScore"), Op.LT, 600)))));
        rules.add(new Rule("R03 any-of inside all-of", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"),
                        new Any(List.of(new Cmp(r("inv", "total"), Op.GT, 10000),
                                new Exists("Payment", "customer", "c", true, "date", 90L)))))));
        rules.add(new Rule("R04 between", List.of(C, INV),
                new All(List.of(new Between(r("c", "creditScore"), 500, 650),
                        new Cmp(r("inv", "total"), Op.GE, 5000)))));
        rules.add(new Rule("R05 negated group", List.of(C, INV),
                new All(List.of(status("inv", "OVERDUE"),
                        new Not(new Any(List.of(new EnumIs(r("c", "tier"), "GOLD", false),
                                new Cmp(r("c", "creditScore"), Op.GE, 750))))))));
        rules.add(new Rule("R06 two facts of same type",
                List.of(C, new Binding("a", "Invoice", "first invoice", "customer", "c"),
                        new Binding("b", "Invoice", "second invoice", "customer", "c")),
                new All(List.of(status("a", "OVERDUE"), new Cmp(r("a", "total"), Op.GT, 5000),
                        status("b", "OVERDUE"), new Cmp(r("b", "total"), Op.GT, 1000)))));
        rules.add(new Rule("R07 redundant condition", List.of(C, INV),
                new All(List.of(new Cmp(r("inv", "total"), Op.GT, 10000), new Cmp(r("inv", "total"), Op.GT, 5000),
                        status("inv", "OVERDUE")))));
        rules.add(new Rule("R08 interacting thresholds",
                List.of(new Binding("inv", "Invoice", "invoice", null, null)),
                new All(List.of(new Cmp(r("inv", "total"), Op.GT, 100), new Cmp(r("inv", "total"), Op.LT, 200)))));
        rules.add(new Rule("R09 enum-heavy", List.of(C, INV),
                new All(List.of(new Any(List.of(status("inv", "OVERDUE"), status("inv", "DISPUTED"))),
                        new EnumIs(r("c", "tier"), "GOLD", true),
                        new Any(List.of(new EnumIs(r("c", "region"), "EU", false),
                                new EnumIs(r("c", "tier"), "STANDARD", false)))))));
        rules.add(new Rule("R10 time-window-heavy", List.of(C, INV),
                new All(List.of(new Cmp(r("c", "since"), Op.GE, 365), new Cmp(r("inv", "dueDate"), Op.GT, 30),
                        new Cmp(r("inv", "issued"), Op.LE, 180),
                        new Exists("Payment", "customer", "c", false, "date", 365L),
                        new Exists("Payment", "customer", "c", true, "date", 60L)))));
        return rules;
    }

    /** Stretch: property compared to another property instead of a constant. */
    public static List<Rule> stretch() {
        List<Rule> rules = new ArrayList<>();
        rules.add(new Rule("S11 property vs property", List.of(C, INV),
                new All(List.of(new CmpRef(r("inv", "total"), Op.GT, r("c", "creditLimit")),
                        status("inv", "OVERDUE")))));
        rules.add(new Rule("S12 prop vs prop + constants", List.of(C, INV),
                new All(List.of(new CmpRef(r("inv", "total"), Op.GT, r("c", "creditLimit")),
                        new Cmp(r("c", "creditLimit"), Op.GE, 5000), new Cmp(r("inv", "total"), Op.LT, 20000)))));
        return rules;
    }

    /** Combinatorics stress: conjunction of n comparisons on n distinct properties. */
    public static Rule wide(int n) {
        List<Cond> kids = new ArrayList<>();
        for (int i = 0; i < n; i++) kids.add(new Cmp(r("w", "n" + i), Op.GT, 100L * (i + 1)));
        return new Rule("W" + n + " conjunction of " + n, List.of(new Binding("w", "Wide", "record", null, null)),
                new All(kids));
    }
}
