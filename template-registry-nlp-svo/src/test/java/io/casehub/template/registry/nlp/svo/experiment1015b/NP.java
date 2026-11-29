package io.casehub.template.registry.nlp.svo.experiment1015b;

import io.casehub.template.registry.nlp.svo.experiment1015b.M.Kind;
import io.casehub.template.registry.nlp.svo.experiment1015b.M.Prop;
import io.casehub.template.registry.nlp.svo.experiment1015b.M.VType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 2): ONE noun-phrase mechanism.
 *
 *   NP      := literal | named
 *   named   := article? count? modifier* head label? chain?
 *   head    := lexicon word, looked up in a CONTEXT: no context -> type word (else bare property);
 *              entity context -> property of that entity (by phrase, by singular, else by element type)
 *   chain   := ("of" NP) | (NP "'s"? head)          -- both directions, all parses
 *   modifier:= enum value of exactly one enum property of the head's entity type
 *
 * resolve(slot, expected, context) = all parses, filter by expected type, exactly one must remain.
 */
final class NP {

    record Ref(String canon, VType type, boolean literal) {}

    static final class Unresolved extends RuntimeException {
        Unresolved(String msg) { super(msg, null, false, false); }
    }

    private static final Set<String> ARTICLES = Set.of("the", "a", "an");
    private static final Set<String> UNITS = Set.of("minute", "hour", "day", "week", "month", "year");
    private static final Pattern QUOTED = Pattern.compile("^[\"“]\\s*([^\"“”]*?)\\s*[\"”]$");

    final M lex;
    /** capital single letter after a noun is a label ("payment A"), not the article "a". */
    boolean labels;
    /** quoted text is a STRING literal. */
    boolean quoted;
    /** a bare number is accepted where money is expected. */
    boolean coerce;
    int parsesExamined;

    NP(M lex) { this.lex = lex; }

    List<String> norm(String slot) {
        if (slot == null) throw new Unresolved("missing slot");
        List<String> out = new ArrayList<>();
        String pendingDollar = null;
        for (String raw : slot.trim().split("\\s+")) {
            if (raw.isEmpty()) continue;
            String t = raw.replace('’', '\'');
            boolean poss = t.length() > 2 && t.toLowerCase().endsWith("'s");
            String base = poss ? t.substring(0, t.length() - 2) : t;
            if (labels && base.matches("[A-Z]") && !out.isEmpty()) {
                out.add("#" + base);
            } else {
                base = base.toLowerCase();
                if (pendingDollar != null) { base = pendingDollar + base; pendingDollar = null; }
                if (base.equals("$")) { pendingDollar = "$"; continue; }
                out.add(base);
            }
            if (poss) out.add("'s");
        }
        if (pendingDollar != null) out.add("$");
        // tokeniser gives "high -risk" but "key - account": glue hyphens between letters back together
        String glued = String.join(" ", out).replaceAll("(?<=[a-z]) ?- ?(?=[a-z])", "-");
        out = new ArrayList<>(List.of(glued.split(" ")));
        if (out.isEmpty()) throw new Unresolved("empty slot");
        return out;
    }

    static List<String> stripArticles(List<String> toks) {
        List<String> out = new ArrayList<>();
        for (String t : toks) if (!ARTICLES.contains(t)) out.add(t);
        return out;
    }

    // ---------- literals (rule 1: a slot that lexes as a literal is a literal) ----------

    Ref literal(String slot) {
        if (quoted) {
            Matcher m = QUOTED.matcher(slot.trim());
            if (m.matches()) return new Ref("str:" + m.group(1), new VType(Kind.STRING, null), true);
        }
        List<String> toks = norm(slot);
        if (toks.size() == 1) {
            String t = toks.get(0);
            if (t.matches("\\$(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?"))
                return new Ref("money:" + t.substring(1).replace(",", ""), new VType(Kind.MONEY, null), true);
            if (t.matches("(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?"))
                return new Ref("num:" + t.replace(",", ""), new VType(Kind.NUMBER, null), true);
        }
        if (toks.size() == 2 && toks.get(0).matches("\\d+") && UNITS.contains(lex.singular(toks.get(1))))
            return new Ref("dur:" + toks.get(0) + lex.singular(toks.get(1)), new VType(Kind.DURATION, null), true);
        return null;
    }

    // ---------- named phrases without context: navigation paths ----------

    List<Ref> paths(List<String> toks) {
        parsesExamined++;
        Map<String, Ref> out = new LinkedHashMap<>();
        int n = toks.size();
        if (n >= 1 && n <= 2 && lex.typeWords.containsKey(toks.get(0)) && (n == 1 || toks.get(1).startsWith("#"))) {
            String c = lex.typeWords.get(toks.get(0));
            String canon = n == 1 ? c : c + toks.get(1);
            out.put(canon, new Ref(canon, new VType(Kind.ENTITY, c), false));
        }
        for (int i = 1; i < n; i++) {
            List<String> left = toks.subList(0, i);
            if (!left.get(left.size() - 1).equals("'s")) {           // "T P" and "T's P"
                List<String> right = toks.subList(i, n);
                if (right.get(0).equals("'s")) right = right.subList(1, right.size());
                if (!right.isEmpty()) {
                    String phrase = String.join(" ", right);
                    for (Ref l : paths(left)) add(out, l, phrase);
                }
            }
            if (toks.get(i).equals("of") && i + 1 < n) {             // "P of T"
                String phrase = String.join(" ", left);
                for (Ref r : paths(toks.subList(i + 1, n))) add(out, r, phrase);
            }
        }
        if (out.isEmpty()) {                                         // rule 2: bare property only if nothing explicit parses
            String phrase = String.join(" ", toks);
            for (String c : lex.props.keySet()) {
                Prop p = lex.prop(c, phrase);
                if (p != null) out.put(c + "." + p.name(), new Ref(c + "." + p.name(), p.type(), false));
            }
        }
        return new ArrayList<>(out.values());
    }

    private void add(Map<String, Ref> out, Ref base, String phrase) {
        if (base.type().kind() != Kind.ENTITY) return;               // rule 6: no navigation through collections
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

    // ---------- typed value: expected type supplied by the slot ----------

    Ref value(String slot, VType expected) {
        Ref lit = literal(slot);
        if (lit != null) {
            if (coerce && lit.type().kind() == Kind.NUMBER && expected.kind() == Kind.MONEY)
                return new Ref("money:" + lit.canon().substring(4), expected, true);
            return check(lit, expected, slot);
        }
        if (expected.kind() == Kind.ENUM) return enumValue(slot, expected.cls(), false);
        return check(path(slot), expected, slot);
    }

    private Ref check(Ref v, VType expected, String slot) {
        boolean ok = v.type().kind() == expected.kind()
                && (expected.cls() == null || v.type().cls() == null || expected.cls().equals(v.type().cls()));
        if (!ok) throw new Unresolved("type mismatch: expected " + expected + " but '" + slot + "' is " + v.type());
        return v;
    }

    Ref duration(String slot) {
        Ref lit = literal(slot);
        if (lit == null || lit.type().kind() != Kind.DURATION) throw new Unresolved("'" + slot + "' is not a duration");
        return lit;
    }

    Ref number(String slot) {
        Ref lit = literal(slot);
        if (lit == null || lit.type().kind() != Kind.NUMBER) throw new Unresolved("'" + slot + "' is not a number");
        return lit;
    }

    Ref enumValue(String slot, String enumName, boolean allowArticles) {
        List<String> toks = norm(slot);
        if (allowArticles) toks = stripArticles(toks);
        String c = lex.enumConst(enumName, String.join(" ", toks));
        if (c == null) throw new Unresolved("'" + slot + "' is not a " + enumName + " " + lex.enums.get(enumName).stream().map(M::enumPhrase).toList());
        return new Ref("enum:" + enumName + "." + c, new VType(Kind.ENUM, enumName), true);
    }

    String term(String slot) {
        String t = String.join(" ", stripArticles(norm(slot)));
        if (!lex.terms.contains(t)) throw new Unresolved("'" + slot + "' is not a defined term " + lex.terms);
        return "term:" + t;
    }

    // ---------- named phrase WITH entity context: article? modifier* head label? ----------

    String relative(Ref subject, List<String> toks, boolean allowArticle) {
        String cls = subject.type().cls();
        if (allowArticle && toks.size() > 1 && (toks.get(0).equals("a") || toks.get(0).equals("an")))
            toks = toks.subList(1, toks.size());
        String label = "";
        if (toks.size() > 1 && toks.get(toks.size() - 1).startsWith("#")) {
            label = toks.get(toks.size() - 1);
            toks = toks.subList(0, toks.size() - 1);
        }
        Map<String, String> found = new LinkedHashMap<>();
        for (int j = 0; j < toks.size(); j++) {
            parsesExamined++;
            String mod = String.join(" ", toks.subList(0, j));
            String noun = String.join(" ", toks.subList(j, toks.size()));
            List<Prop> byPhrase = new ArrayList<>();
            List<Prop> byType = new ArrayList<>();
            for (Prop p : lex.props.get(cls).values()) {
                Kind k = p.type().kind();
                if (k != Kind.ENTITY && k != Kind.COLLECTION) continue;
                if (p.phrase().equals(noun) || (k == Kind.COLLECTION && lex.singular(p.phrase()).equals(noun)))
                    byPhrase.add(p);
                else if (p.type().cls().equals(lex.typeWords.get(noun)) || p.type().cls().equals(lex.typePlurals.get(noun)))
                    byType.add(p);
            }
            for (Prop p : byPhrase.isEmpty() ? byType : byPhrase) {           // rule 5: property phrase beats element type
                String base = subject.canon() + "." + p.name();
                if (mod.isEmpty()) { found.put(base + label, base + label); continue; }
                for (Prop q : lex.props.get(p.type().cls()).values()) {
                    if (q.type().kind() != Kind.ENUM) continue;
                    String e = lex.enumConst(q.type().cls(), mod);
                    if (e != null) { String c = base + "[" + q.name() + "=" + e + "]" + label; found.put(c, c); }
                }
            }
        }
        if (found.size() != 1)
            throw new Unresolved("'" + String.join(" ", toks) + "' of " + cls + " -> " + found.size() + " readings " + found.keySet());
        return found.keySet().iterator().next();
    }

    // ---------- NOT phrase resolution: relation lookup for windows (second mechanism) ----------

    String related(String subject, String slot) {
        String noun = String.join(" ", stripArticles(norm(slot)));
        String t = lex.typeWords.get(noun);
        if (t == null) throw new Unresolved("'" + slot + "' is not a type");
        long fwd = lex.props.get(subject).values().stream()
                .filter(p -> (p.type().kind() == Kind.ENTITY || p.type().kind() == Kind.COLLECTION) && p.type().cls().equals(t)).count();
        long rev = lex.props.get(t).values().stream()
                .filter(p -> p.type().kind() == Kind.ENTITY && p.type().cls().equals(subject)).count();
        if (fwd == 0 && rev != 1)
            throw new Unresolved(t + " not uniquely related to " + subject + " (reverse refs: " + rev + ")");
        long dates = lex.props.get(t).values().stream().filter(p -> p.type().kind() == Kind.DATE).count();
        if (dates != 1) throw new Unresolved(t + " has " + dates + " date properties, need exactly 1");
        return t;
    }
}
