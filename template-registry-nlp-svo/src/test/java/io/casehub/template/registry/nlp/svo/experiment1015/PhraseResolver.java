package io.casehub.template.registry.nlp.svo.experiment1015;

import io.casehub.template.registry.nlp.svo.experiment1015.Lexicon.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015.Lexicon.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015.Lexicon.VType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** THROWAWAY experiment (#1015): slot string -> typed reference. */
final class PhraseResolver {

    record Ref(String canon, VType type, boolean literal) {}

    static final class Unresolved extends RuntimeException {
        Unresolved(String msg) { super(msg, null, false, false); }
    }

    private static final Set<String> ARTICLES = Set.of("the", "a", "an");
    private static final Set<String> UNITS = Set.of("day", "week", "month", "year");
    private final Lexicon lex;

    PhraseResolver(Lexicon lex) { this.lex = lex; }

    /** lower-case, split possessive 's off, glue "$" to the following number. */
    static List<String> norm(String slot) {
        List<String> out = new ArrayList<>();
        if (slot == null) throw new Unresolved("missing slot");
        String pendingDollar = null;
        for (String raw : slot.trim().toLowerCase().split("\\s+")) {
            if (raw.isEmpty()) continue;
            String t = raw.replace('’', '\'');
            if (pendingDollar != null) { t = pendingDollar + t; pendingDollar = null; }
            if (t.equals("$")) { pendingDollar = "$"; continue; }
            if (t.length() > 2 && t.endsWith("'s")) {
                out.add(t.substring(0, t.length() - 2));
                out.add("'s");
            } else {
                out.add(t);
            }
        }
        if (pendingDollar != null) out.add("$");
        if (out.isEmpty()) throw new Unresolved("empty slot");
        return out;
    }

    static List<String> stripArticles(List<String> toks) {
        List<String> out = new ArrayList<>();
        for (String t : toks) if (!ARTICLES.contains(t)) out.add(t);
        return out;
    }

    /** All parses of a navigation phrase (articles already stripped). */
    List<Ref> paths(List<String> toks) {
        Map<String, Ref> out = new LinkedHashMap<>();
        int n = toks.size();
        if (n == 1 && lex.typeWords.containsKey(toks.get(0))) {
            Class<?> c = lex.typeWords.get(toks.get(0));
            out.put(c.getSimpleName(), new Ref(c.getSimpleName(), new VType(Kind.ENTITY, c), false));
        }
        for (int i = 1; i < n; i++) {
            List<String> left = toks.subList(0, i);
            // "T P" juxtaposition and "T's P" possessive
            if (!left.get(left.size() - 1).equals("'s")) {
                List<String> right = toks.subList(i, n);
                if (right.get(0).equals("'s")) right = right.subList(1, right.size());
                if (!right.isEmpty()) {
                    String phrase = String.join(" ", right);
                    for (Ref l : paths(left)) add(out, l, phrase);
                }
            }
            // "P of T"
            if (toks.get(i).equals("of") && i + 1 < n) {
                String phrase = String.join(" ", left);
                for (Ref r : paths(toks.subList(i + 1, n))) add(out, r, phrase);
            }
        }
        if (out.isEmpty()) {
            // bare property with implicit owner; only when nothing else parses (type word beats bare property)
            String phrase = String.join(" ", toks);
            for (Class<?> c : lex.props.keySet()) {
                Prop p = lex.prop(c, phrase);
                if (p != null) {
                    String canon = c.getSimpleName() + "." + p.name();
                    out.put(canon, new Ref(canon, p.type(), false));
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    private void add(Map<String, Ref> out, Ref base, String phrase) {
        if (base.type().kind() != Kind.ENTITY) return;
        Prop p = lex.prop(base.type().cls(), phrase);
        if (p == null) return;
        String canon = base.canon() + "." + p.name();
        out.put(canon, new Ref(canon, p.type(), false));
    }

    Ref path(String slot) {
        List<String> toks = stripArticles(norm(slot));
        if (toks.isEmpty()) throw new Unresolved("only articles: '" + slot + "'");
        List<Ref> ps = paths(toks);
        if (ps.isEmpty()) throw new Unresolved("unknown phrase '" + slot + "'");
        if (ps.size() > 1) throw new Unresolved("ambiguous phrase '" + slot + "' -> " + ps.stream().map(Ref::canon).toList());
        return ps.get(0);
    }

    Ref entity(String slot) {
        Ref r = path(slot);
        if (r.type().kind() != Kind.ENTITY) throw new Unresolved("'" + slot + "' is " + r.type() + ", not an entity");
        return r;
    }

    Ref literal(List<String> toks) {
        if (toks.size() == 1) {
            String t = toks.get(0);
            if (t.matches("\\$(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?"))
                return new Ref("money:" + t.substring(1).replace(",", ""), new VType(Kind.MONEY, null), true);
            if (t.matches("(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?"))
                return new Ref("num:" + t.replace(",", ""), new VType(Kind.NUMBER, null), true);
        }
        if (toks.size() == 2 && toks.get(0).matches("\\d+") && UNITS.contains(Lexicon.singular(toks.get(1))))
            return new Ref("dur:" + toks.get(0) + Lexicon.singular(toks.get(1)), new VType(Kind.DURATION, null), true);
        return null;
    }

    Ref value(String slot) {
        Ref lit = literal(norm(slot));
        return lit != null ? lit : path(slot);
    }

    Ref duration(String slot) {
        Ref lit = literal(norm(slot));
        if (lit == null || lit.type().kind() != Kind.DURATION) throw new Unresolved("'" + slot + "' is not a duration");
        return lit;
    }

    Ref number(String slot) {
        Ref lit = literal(norm(slot));
        if (lit == null || lit.type().kind() != Kind.NUMBER) throw new Unresolved("'" + slot + "' is not a number");
        return lit;
    }

    static Enum<?> enumConst(Class<?> enumCls, String phrase) {
        for (Object o : enumCls.getEnumConstants())
            if (Lexicon.enumPhrase((Enum<?>) o).equals(phrase)) return (Enum<?>) o;
        return null;
    }

    Ref enumValue(String slot, Class<?> enumCls, boolean allowArticles) {
        List<String> toks = norm(slot);
        if (allowArticles) toks = stripArticles(toks);
        Enum<?> e = enumConst(enumCls, String.join(" ", toks));
        if (e == null) throw new Unresolved("'" + slot + "' is not a " + enumCls.getSimpleName());
        return new Ref("enum:" + enumCls.getSimpleName() + "." + e.name(), new VType(Kind.ENUM, enumCls), true);
    }

    /** "an overdue invoice" / "invoices" relative to a subject entity: [article] [enum value] noun. */
    String thing(Class<?> subject, String slot, boolean allowArticle) {
        List<String> toks = norm(slot);
        if (allowArticle && toks.size() > 1 && (toks.get(0).equals("a") || toks.get(0).equals("an")))
            toks = toks.subList(1, toks.size());
        Map<String, String> found = new LinkedHashMap<>();
        for (int j = 0; j < toks.size(); j++) {
            String mod = String.join(" ", toks.subList(0, j));
            String noun = String.join(" ", toks.subList(j, toks.size()));
            List<Prop> byPhrase = new ArrayList<>();
            List<Prop> byType = new ArrayList<>();
            for (Prop p : lex.props.get(subject).values()) {
                Kind k = p.type().kind();
                if (k != Kind.ENTITY && k != Kind.COLLECTION) continue;
                if (p.phrase().equals(noun) || (k == Kind.COLLECTION && Lexicon.singular(p.phrase()).equals(noun)))
                    byPhrase.add(p);
                else if (lex.typeWords.get(noun) == p.type().cls() || lex.typePlurals.get(noun) == p.type().cls())
                    byType.add(p);
            }
            for (Prop p : byPhrase.isEmpty() ? byType : byPhrase) {
                String base = subject.getSimpleName() + "." + p.name();
                if (mod.isEmpty()) { found.put(base, base); continue; }
                for (Prop q : lex.props.get(p.type().cls()).values()) {
                    if (q.type().kind() != Kind.ENUM) continue;
                    Enum<?> e = enumConst(q.type().cls(), mod);
                    if (e != null) { String c = base + "[" + q.name() + "=" + e.name() + "]"; found.put(c, c); }
                }
            }
        }
        if (found.size() != 1)
            throw new Unresolved("'" + slot + "' of " + subject.getSimpleName() + " -> " + found.size() + " readings " + found.keySet());
        return found.keySet().iterator().next();
    }

    /** Event type related to subject (forward collection/entity property, else unique reverse reference) with exactly one date. */
    Class<?> related(Class<?> subject, String slot) {
        String noun = String.join(" ", stripArticles(norm(slot)));
        Class<?> t = lex.typeWords.get(noun);
        if (t == null) throw new Unresolved("'" + slot + "' is not a type");
        long fwd = lex.props.get(subject).values().stream()
                .filter(p -> (p.type().kind() == Kind.ENTITY || p.type().kind() == Kind.COLLECTION) && p.type().cls() == t).count();
        long rev = lex.props.get(t).values().stream()
                .filter(p -> p.type().kind() == Kind.ENTITY && p.type().cls() == subject).count();
        if (fwd == 0 && rev != 1)
            throw new Unresolved(t.getSimpleName() + " not uniquely related to " + subject.getSimpleName() + " (reverse refs: " + rev + ")");
        long dates = lex.props.get(t).values().stream().filter(p -> p.type().kind() == Kind.DATE).count();
        if (dates != 1) throw new Unresolved(t.getSimpleName() + " has " + dates + " date properties, need exactly 1");
        return t;
    }
}
