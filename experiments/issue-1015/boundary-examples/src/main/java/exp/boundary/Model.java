package exp.boundary;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Typed condition tree + tiny fact model. Throwaway experiment. */
public final class Model {
    private Model() {}

    public static final LocalDate NOW = LocalDate.of(2026, 6, 1);

    public enum Kind { MONEY, NUMBER, DATE, ENUM, REF }

    public record Prop(Kind kind, List<String> values) {}

    public static final Map<String, Map<String, Prop>> SCHEMA = new LinkedHashMap<>();

    static {
        Map<String, Prop> customer = new LinkedHashMap<>();
        customer.put("creditScore", new Prop(Kind.NUMBER, List.of()));
        customer.put("creditLimit", new Prop(Kind.MONEY, List.of()));
        customer.put("tier", new Prop(Kind.ENUM, List.of("STANDARD", "SILVER", "GOLD")));
        customer.put("region", new Prop(Kind.ENUM, List.of("EU", "US", "APAC")));
        customer.put("since", new Prop(Kind.DATE, List.of()));
        SCHEMA.put("Customer", customer);
        Map<String, Prop> invoice = new LinkedHashMap<>();
        invoice.put("customer", new Prop(Kind.REF, List.of()));
        invoice.put("total", new Prop(Kind.MONEY, List.of()));
        invoice.put("status", new Prop(Kind.ENUM, List.of("DRAFT", "SENT", "OVERDUE", "DISPUTED", "PAID")));
        invoice.put("dueDate", new Prop(Kind.DATE, List.of()));
        invoice.put("issued", new Prop(Kind.DATE, List.of()));
        SCHEMA.put("Invoice", invoice);
        Map<String, Prop> payment = new LinkedHashMap<>();
        payment.put("customer", new Prop(Kind.REF, List.of()));
        payment.put("date", new Prop(Kind.DATE, List.of()));
        SCHEMA.put("Payment", payment);
        Map<String, Prop> wide = new LinkedHashMap<>(); // synthetic, for the combinatorics stress run
        for (int i = 0; i < 12; i++) wide.put("n" + i, new Prop(Kind.NUMBER, List.of()));
        SCHEMA.put("Wide", wide);
    }

    /** Property values: Long (money in whole dollars / numbers), String (enum or ref id), LocalDate. */
    public record Fact(String id, String type, Map<String, Object> props) {}

    public record Ref(String var, String prop) {}

    public enum Op { LT, LE, GT, GE, EQ, NE }

    public sealed interface Cond permits All, Any, Not, Cmp, CmpRef, EnumIs, Between, Exists {}

    public record All(List<Cond> kids) implements Cond {}

    public record Any(List<Cond> kids) implements Cond {}

    public record Not(Cond kid) implements Cond {}

    /** Numeric/money comparison to a constant. On a DATE property the compared quantity is "days ago". */
    public record Cmp(Ref ref, Op op, long value) implements Cond {}

    /** Property compared to another property (stretch case). */
    public record CmpRef(Ref left, Op op, Ref right) implements Cond {}

    public record EnumIs(Ref ref, String value, boolean negated) implements Cond {}

    /** Inclusive on both ends. */
    public record Between(Ref ref, long lo, long hi) implements Cond {}

    /** (Non-)existence of a related fact, optionally with dateProp within the last windowDays (inclusive). */
    public record Exists(String type, String linkProp, String linkVar, boolean negated, String dateProp,
                         Long windowDays) implements Cond {}

    /** A pattern variable. linkProp/linkVar (nullable) join it to an earlier binding: this.linkProp == linkVar.id */
    public record Binding(String var, String type, String label, String linkProp, String linkVar) {}

    public record Rule(String name, List<Binding> bindings, Cond cond) {
        public Binding binding(String var) {
            return bindings.stream().filter(b -> b.var().equals(var)).findFirst().orElseThrow();
        }

        public Kind kind(Ref ref) {
            return SCHEMA.get(binding(ref.var()).type()).get(ref.prop()).kind();
        }
    }
}
