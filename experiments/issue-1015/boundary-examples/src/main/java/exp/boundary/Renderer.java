package exp.boundary;

import exp.boundary.Model.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Tree -> English phrases, fact set -> one line. */
public final class Renderer {
    private Renderer() {}

    static String money(long v) {
        return "$" + String.format("%,d", v);
    }

    static String days(long n) {
        return n + (n == 1 ? " day" : " days");
    }

    static String propLabel(String prop) {
        return prop.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
    }

    static String subject(Rule r, Ref ref) {
        return r.binding(ref.var()).label() + " " + propLabel(ref.prop());
    }

    static String opWord(Op op) {
        return switch (op) {
            case GT -> "over";
            case GE -> "at least";
            case LT -> "under";
            case LE -> "at most";
            case EQ -> "exactly";
            case NE -> "anything other than";
        };
    }

    static String agePhrase(Op op, long n) {
        return switch (op) {
            case GT -> "more than " + days(n) + " ago";
            case GE -> days(n) + " ago or earlier";
            case LT -> "less than " + days(n) + " ago";
            case LE -> days(n) + " ago or more recent";
            case EQ -> "exactly " + days(n) + " ago";
            case NE -> "not exactly " + days(n) + " ago";
        };
    }

    static String val(Kind k, long v) {
        return k == Kind.MONEY ? money(v) : String.valueOf(v);
    }

    public static String phrase(Rule r, Cond c) {
        return switch (c) {
            case All a -> "all of [" + a.kids().stream().map(k -> phrase(r, k)).collect(Collectors.joining("; ")) + "]";
            case Any a -> "any of [" + a.kids().stream().map(k -> phrase(r, k)).collect(Collectors.joining("; ")) + "]";
            case Not n -> "not [" + phrase(r, n.kid()) + "]";
            case Cmp x -> r.kind(x.ref()) == Kind.DATE
                    ? subject(r, x.ref()) + " is " + agePhrase(x.op(), x.value())
                    : subject(r, x.ref()) + " is " + opWord(x.op()) + " " + val(r.kind(x.ref()), x.value());
            case CmpRef x -> subject(r, x.left()) + " is " + opWord(x.op()) + " the " + subject(r, x.right());
            case EnumIs e -> subject(r, e.ref()) + " is " + (e.negated() ? "not " : "") + e.value();
            case Between b -> subject(r, b.ref()) + " is between " + val(r.kind(b.ref()), b.lo()) + " and "
                    + val(r.kind(b.ref()), b.hi()) + " inclusive";
            case Exists e -> "there is " + (e.negated() ? "no" : "a") + " " + e.type().toLowerCase() + " by the "
                    + r.binding(e.linkVar()).label()
                    + (e.windowDays() != null ? " in the last " + days(e.windowDays()) : "");
        };
    }

    static String idLabel(Rule r, String id) {
        int h = id.indexOf('#');
        String var = h < 0 ? id : id.substring(0, h);
        return r.binding(var).label() + (h < 0 ? "" : " " + id.substring(h));
    }

    static void existsTypes(Cond c, Map<String, Exists> out) {
        switch (c) {
            case All a -> a.kids().forEach(k -> existsTypes(k, out));
            case Any a -> a.kids().forEach(k -> existsTypes(k, out));
            case Not n -> existsTypes(n.kid(), out);
            case Exists e -> out.putIfAbsent(e.type(), e);
            default -> { }
        }
    }

    /** One readable line for a fact set. */
    public static String facts(Rule r, List<Fact> facts, LocalDate now) {
        Map<String, Exists> ex = new LinkedHashMap<>();
        existsTypes(r.cond(), ex);
        List<String> parts = new ArrayList<>();
        for (Fact f : facts) {
            if (ex.containsKey(f.type())) continue;
            List<String> ps = new ArrayList<>();
            for (var e : f.props().entrySet()) {
                Kind k = Model.SCHEMA.get(f.type()).get(e.getKey()).kind();
                String pl = propLabel(e.getKey());
                switch (k) {
                    case REF -> { }
                    case ENUM -> ps.add(pl + " " + e.getValue());
                    case MONEY -> ps.add(pl + " " + money((Long) e.getValue()));
                    case NUMBER -> ps.add(pl + " " + e.getValue());
                    case DATE -> ps.add(pl + " " + days(ChronoUnit.DAYS.between((LocalDate) e.getValue(), now)) + " ago");
                }
            }
            parts.add(idLabel(r, f.id()) + (ps.isEmpty() ? "" : " (" + String.join(", ", ps) + ")"));
        }
        for (Exists e : ex.values()) {
            List<String> ps = new ArrayList<>();
            for (Fact f : facts) {
                if (!f.type().equals(e.type())) continue;
                Object d = e.dateProp() == null ? null : f.props().get(e.dateProp());
                ps.add(e.type().toLowerCase() + " by the " + idLabel(r, (String) f.props().get(e.linkProp()))
                        + (d == null ? "" : " " + days(ChronoUnit.DAYS.between((LocalDate) d, now)) + " ago"));
            }
            parts.add(ps.isEmpty() ? "no " + e.type().toLowerCase() + "s at all" : String.join(", ", ps));
        }
        return String.join("; ", parts);
    }
}
