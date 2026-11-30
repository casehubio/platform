package io.casehub.template.registry.nlp.svo.experiment1015j;

import io.casehub.template.registry.nlp.svo.experiment1015j.Aliases;
import io.casehub.template.registry.nlp.svo.experiment1015j.B;
import io.casehub.template.registry.nlp.svo.experiment1015j.B.M;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY (#1015 round 10): the classification step of the assembler. Every word of a statement, longest phrase first,
 * is exactly one of MODEL (M), LITERAL (L), CRITICAL (C), GLUE (G) or UNKNOWN (U). MODEL comes from the data model and the
 * alias files only; CRITICAL and GLUE are the closed lists below. A phrase with several meanings (several alias targets, a
 * model word that is also an alias, a model word that is also a CRITICAL word) keeps all of them; each is a separate
 * candidate in assembly.
 */
final class Lx {

    enum K { NOUN, PROP, VALUE, LIT, CMP, NEG, QW, CONN, AGG, SEL, CHG, JUST, TIME, BETWEEN, SAMEP, OCCURS, EVENT, CMPPROP, HASHAD, QUESTION, GLUE, UNK }

    /** a target: NOUN (type, via "Owner.prop" or null); PROP (owner type, model phrase, kind); VALUE (owner, phrase, value, neg); CMPPROP (owner, phrase, op); EVENT (type, clause). */
    record Tgt(String type, String phrase, String value, boolean neg) {}

    /** one meaning of an item. op: the critical meaning; lk / lv: literal kind and normalised text; past: a past or perfect change form. */
    record Atom(K k, char cls, String op, List<Tgt> t, boolean plural, String lk, String lv, boolean postfix, boolean past) {
        Atom withT(List<Tgt> nt) { return new Atom(k, cls, op, nt, plural, lk, lv, postfix, past); }
    }

    /** a classified span of tokens with its meanings. */
    record Item(int from, int to, String surface, List<Atom> alts) {
        char cls() {
            Set<Character> cs = new LinkedHashSet<>();
            for (Atom a : alts) cs.add(a.cls());
            StringBuilder sb = new StringBuilder();
            for (char c : cs) { if (sb.length() > 0) sb.append('|'); sb.append(c); }
            return sb.length() == 1 ? sb.charAt(0) : 'X';
        }
        String clsText() {
            Set<Character> cs = new LinkedHashSet<>();
            for (Atom a : alts) cs.add(a.cls());
            StringBuilder sb = new StringBuilder();
            for (char c : cs) { if (sb.length() > 0) sb.append('|'); sb.append(c); }
            return sb.toString();
        }
    }

    // ------------------------------------------------------------------ closed lists

    /**
     * GLUE. Each member is justified in the implementation report. Articles and `some` mark introduction / reference (the
     * existing a / the rules); the copula, has / have and do-support carry no meaning once the typed pieces are known; `there`
     * only in `there is`; of, 's, with, whose, that, which, who, where, belonging to mark an attachment whose every alternative
     * is generated; its / his / her / their / he / she / it stand for an earlier thing, every fitting one being generated;
     * `also` adds nothing to a conjunction; punctuation separates.
     */
    static final List<String> GLUE = List.of("a", "an", "the", "some", "is", "are", "has", "have", "does", "do", "there", "of", "'s", "with", "whose", "that", "which",
            "who", "where", "belonging to", "its", "his", "her", "their", "he", "she", "it", "also", ",", ".", ";", "!", "|");

    /** CRITICAL: phrase -> kind:op. A closed table; `postfix` ops follow their number (`3 or more`); `past` change forms need `just`. */
    static final Map<String, String> CRIT = new LinkedHashMap<>();

    private static void c(String kindOp, String... phrases) { for (String p : phrases) CRIT.put(p, kindOp); }

    static {
        c("NEG:no", "no");
        c("NEG:not", "not", "n't");
        c("NEG:never", "never");
        c("NEG:without", "without");
        c("NEG:none", "none");
        c("QW:every", "every");
        c("QW:each", "each");
        c("QW:all", "all");
        c("QW:any", "any");
        c("QW:only", "only");
        c("QW:both", "both");
        c("QW:another", "another");
        c("QW:other", "other");
        c("QW:either", "either");
        c("QW:neither", "neither");
        c("QW:oneof", "one of");
        c("CONN:allof", "all of :");
        c("CMP:GT", "over", "above", "more than", "greater than", "higher than", "larger than", "exceeds", "exceed");
        c("CMP:LT", "under", "below", "less than", "fewer than", "lower than", "smaller than");
        c("CMP:GE", "at least", "no less than", "no fewer than", "not less than", "not fewer than", "greater than or equal to", "more than or equal to",
                "equal to or greater than", "equal to or more than", "equals or exceeds", "at least equal to");
        c("CMP:LE", "at most", "no more than", "not more than", "less than or equal to", "equal to or less than");
        c("CMPPOST:GE", "or more", "or greater", "or higher", "or above", "or over");
        c("CMPPOST:LE", "or less", "or fewer", "or below", "or under", "or lower");
        c("CMP:EQ", "equals", "equal to", "the same as", "same as", "exactly");
        c("CMP:NE", "different from", "differs from");
        c("CMP:BEFORE", "before", "earlier than");
        c("CMP:AFTER", "after", "later than");
        c("CMP:ONBEFORE", "on or before", "no later than", "not later than");
        c("CMP:ONAFTER", "on or after", "no earlier than", "not earlier than");
        c("TIME:AGO", "ago", "in the past");
        c("TIME:AWAY", "away", "from now", "in the future");
        c("TIME:LAST", "in the last", "within the last", "in the past");
        c("TIME:NEXT", "in the next", "within the next");
        c("TIME:WITHIN", "within");
        c("TIME:BARE", "last", "next");
        c("BETWEEN:", "between");
        c("SAMEP:SAME", "the same", "same");
        c("SAMEP:DIFF", "different");
        c("CONN:and", "and");
        c("CONN:or", "or");
        c("CONN:but", "but");
        c("CONN:if", "if");
        c("CONN:unless", "unless");
        c("CONN:when", "when");
        c("CONN:whenever", "whenever");
        c("CONN:nor", "nor");
        c("AGG:COUNT", "number of");
        c("AGG:SUM", "sum of", "total");
        c("AGG:AVG", "average");
        c("AGG:MAX", "highest", "largest", "greatest", "maximum");
        c("AGG:MIN", "lowest", "smallest", "minimum");
        c("SEL:LATEST", "most recent", "latest");
        c("SEL:EARLIEST", "earliest");
        c("CHG:TO", "becomes", "become", "changes to", "turns");
        c("CHGP:TO", "became", "changed to", "turned");
        c("CHG:UP", "rises above", "rises over", "goes over", "goes above", "climbs above", "climbs over");
        c("CHGP:UP", "rose above", "risen above", "rose over", "risen over", "gone over", "went over", "gone above", "went above", "climbed above", "climbed over");
        c("CHG:DOWN", "drops below", "drops under", "falls below", "falls under", "dips below", "goes below", "goes under");
        c("CHGP:DOWN", "dropped below", "dropped under", "fell below", "fallen below", "fell under", "fallen under", "dipped below", "gone below", "went below", "gone under", "went under");
        c("JUST:", "just");
        c("HASHAD:", "has had", "have had");
        c("QUESTION:", "?");
    }

    static final Set<String> UNITS = Set.of("second", "seconds", "minute", "minutes", "hour", "hours", "day", "days", "week", "weeks", "month", "months", "year", "years");
    static final List<String> NUMWORDS = List.of("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen",
            "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty");

    // ------------------------------------------------------------------ the per-model lexicon

    private static final Map<String, Lx> CACHE = new HashMap<>();

    static synchronized Lx of(M m, Aliases al) { return of(m, al, false); }

    /** fix: round 11 FIX stage on (the model-independent GENERAL entries below are added). */
    static synchronized Lx of(M m, Aliases al, boolean fix) {
        String key = m.name + "@" + System.identityHashCode(al) + "@" + fix;
        return CACHE.computeIfAbsent(key, k -> new Lx(m, al, fix));
    }

    /**
     * Round 11 FIX, GENERAL entries (model-independent; each is an exact paraphrase, see implementation-report.md):
     * `equal` = `the same` (only reachable where the longer CRITICAL phrase `equal to` does not match: `have equal ages`).
     */
    static final Map<String, String> CRIT_FIX = Map.of("equal", "SAMEP:SAME");

    /** number words above twenty (round 11 FIX): tens and hyphenated compounds (`thirty`, `forty-five`). */
    static final List<String> TENS = List.of("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety");

    static String tensValue(String lw) {
        String[] p = lw.split("-");
        int t = TENS.indexOf(p[0]);
        if (t < 0 || p.length > 2) return null;
        int v = (t + 2) * 10;
        if (p.length == 2) {
            int u = NUMWORDS.indexOf(p[1]);
            if (u < 1 || u > 9) return null;
            v += u;
        }
        return String.valueOf(v);
    }

    final boolean fix;
    final Map<String, String> crit = new LinkedHashMap<>(CRIT);
    final M                       m;
    /** phrase -> model / alias meanings. */
    final Map<String, List<Atom>> model = new LinkedHashMap<>();
    final List<String> aliasProblems = new ArrayList<>();
    int maxLen = 1;

    /** relation property -> {owner, target, kind}. */
    final Map<String, String[]> rel = new LinkedHashMap<>();

    private Lx(M m, Aliases al, boolean fix) {
        this.m = m;
        this.fix = fix;
        if (fix) crit.putAll(CRIT_FIX);
        for (String t : m.props.keySet()) {
            String w = m.word.get(t);
            if (w == null) w = t.toLowerCase();
            add(w, new Atom(K.NOUN, 'M', null, List.of(new Tgt(t, null, null, false)), false, null, null, false, false));
        }
        for (var e : m.typePlurals.entrySet()) add(e.getKey(), new Atom(K.NOUN, 'M', null, List.of(new Tgt(e.getValue(), null, null, false)), true, null, null, false, false));
        for (var te : m.props.entrySet()) {
            String o = te.getKey();
            for (var pe : te.getValue().entrySet()) {
                String ph = pe.getKey(), kind = pe.getValue()[0], cls = pe.getValue()[1];
                addProp(ph, o, ph, kind, cls, 'M');
            }
        }
        for (var e : m.eventClauses.entrySet()) for (String cl : e.getValue()) {
            String p = cl.replaceFirst("^(a|an) ", "");
            add(p, new Atom(K.EVENT, 'M', null, List.of(new Tgt(e.getKey(), cl, null, false)), false, null, null, false, false));
        }
        add("occurs", new Atom(K.OCCURS, 'M', null, List.of(), false, null, null, false, false));
        add("occur", new Atom(K.OCCURS, 'M', null, List.of(), false, null, null, false, false));
        if (al != null) for (Aliases.A a : al.of(m.name)) alias(a);
        for (String p : model.keySet()) maxLen = Math.max(maxLen, p.split(" ").length);
        for (String p : crit.keySet()) maxLen = Math.max(maxLen, p.split(" ").length);
    }

    private void addProp(String phrase, String owner, String ph, String kind, String cls, char c) {
        switch (kind) {
            case "ENTITY" -> {
                rel.put(owner + "." + ph, new String[] {owner, cls, "ENTITY"});
                add(phrase, new Atom(K.NOUN, c, null, List.of(new Tgt(cls, owner + "." + ph, null, false)), false, null, null, false, false));
                add(pluralPhrase(phrase), new Atom(K.NOUN, c, null, List.of(new Tgt(cls, owner + "." + ph, null, false)), true, null, null, false, false));
            }
            case "LIST" -> {
                if (!m.props.containsKey(cls)) return;
                rel.put(owner + "." + ph, new String[] {owner, cls, "LIST"});
                add(phrase, new Atom(K.NOUN, c, null, List.of(new Tgt(cls, owner + "." + ph, null, false)), true, null, null, false, false));
                String sing = B.singular(phrase);
                if (!sing.equals(phrase)) add(sing, new Atom(K.NOUN, c, null, List.of(new Tgt(cls, owner + "." + ph, null, false)), false, null, null, false, false));
            }
            case "BOOL" -> add(phrase, new Atom(K.VALUE, c, null, List.of(new Tgt(owner, ph, "yes", false)), false, null, null, false, false));
            case "ENUM" -> {
                add(phrase, new Atom(K.PROP, c, null, List.of(new Tgt(owner, ph, kind, false)), false, null, null, false, false));
                add(pluralPhrase(phrase), new Atom(K.PROP, c, null, List.of(new Tgt(owner, ph, kind, false)), true, null, null, false, false));
                if (c == 'M') for (String v : m.enums.getOrDefault(cls, List.of()))
                    add(v, new Atom(K.VALUE, 'M', null, List.of(new Tgt(owner, ph, v, false)), false, null, null, false, false));
            }
            default -> {
                add(phrase, new Atom(K.PROP, c, null, List.of(new Tgt(owner, ph, kind, false)), false, null, null, false, false));
                add(pluralPhrase(phrase), new Atom(K.PROP, c, null, List.of(new Tgt(owner, ph, kind, false)), true, null, null, false, false));
            }
        }
    }

    static String pluralPhrase(String p) {
        int i = p.lastIndexOf(' ');
        return i < 0 ? B.plural(p) : p.substring(0, i + 1) + B.plural(p.substring(i + 1));
    }

    /** merge a meaning into a phrase: same kind / number / (noun) target type -> union of targets; otherwise a further meaning. */
    private void add(String phrase, Atom a) {
        List<Atom> l = model.computeIfAbsent(phrase, k -> new ArrayList<>());
        for (int i = 0; i < l.size(); i++) {
            Atom b = l.get(i);
            if (b.k() != a.k() || b.plural() != a.plural() || b.cls() != a.cls()) continue;
            if (a.k() == K.NOUN && !b.t().get(0).type().equals(a.t().get(0).type())) continue;
            if (a.k() == K.EVENT || a.k() == K.OCCURS) return;
            List<Tgt> u = new ArrayList<>(b.t());
            for (Tgt t : a.t()) if (!u.contains(t)) u.add(t);
            l.set(i, b.withT(u));
            return;
        }
        l.add(a);
    }

    private boolean containsCritical(String phrase) {
        String[] w = phrase.split(" ");
        for (int i = 0; i < w.length; i++) for (int j = i + 1; j <= w.length; j++) if (CRIT.containsKey(String.join(" ", java.util.Arrays.copyOfRange(w, i, j)))) return true;
        return false;
    }

    private void alias(Aliases.A a) {
        String k = a.kind();
        if (!List.of("notvalue", "over", "under").contains(k) && containsCritical(a.phrase())) { aliasProblems.add(a.src() + " phrase contains a CRITICAL word: " + a.phrase()); return; }
        String t = a.target();
        if (k.equals("type")) {
            if (!m.props.containsKey(t)) { aliasProblems.add(a.src() + " unknown type " + t); return; }
            add(a.phrase(), new Atom(K.NOUN, 'M', null, List.of(new Tgt(t, null, null, false)), false, null, null, false, false));
            add(pluralPhrase(a.phrase()), new Atom(K.NOUN, 'M', null, List.of(new Tgt(t, null, null, false)), true, null, null, false, false));
            return;
        }
        String tp = t, val = null;
        int eq = t.indexOf('=');
        if (eq >= 0) { tp = t.substring(0, eq).trim(); val = t.substring(eq + 1).trim(); }
        int dot = tp.indexOf('.');
        if (dot < 0) { aliasProblems.add(a.src() + " target needs Type.property: " + t); return; }
        String owner = tp.substring(0, dot).trim(), ph = tp.substring(dot + 1).trim();
        Map<String, String[]> ps = m.props.get(owner);
        if (ps == null || !ps.containsKey(ph)) { aliasProblems.add(a.src() + " unknown property " + tp); return; }
        String kind = ps.get(ph)[0], cls = ps.get(ph)[1];
        switch (k) {
            case "property", "relation" -> {
                if (k.equals("relation") && !kind.equals("ENTITY") && !kind.equals("LIST")) { aliasProblems.add(a.src() + " relation target is not a relation: " + tp); return; }
                addProp(a.phrase(), owner, ph, kind, cls, 'M');
            }
            case "value", "notvalue" -> {
                if (val == null) { aliasProblems.add(a.src() + " value target needs =value"); return; }
                boolean ok = kind.equals("BOOL") ? val.equals("yes") : kind.equals("ENUM") && m.enums.getOrDefault(cls, List.of()).contains(val);
                if (!ok) { aliasProblems.add(a.src() + " " + val + " is not a value of " + tp); return; }
                add(a.phrase(), new Atom(K.VALUE, 'M', null, List.of(new Tgt(owner, ph, val, k.equals("notvalue"))), false, null, null, false, false));
            }
            case "over", "under" -> {
                if (!List.of("NUMBER", "MONEY", "DATE").contains(kind)) { aliasProblems.add(a.src() + " comparison target is not a number, amount or date: " + tp); return; }
                add(a.phrase(), new Atom(K.CMPPROP, 'M', k.equals("over") ? "GT" : "LT", List.of(new Tgt(owner, ph, null, false)), false, null, null, false, false));
            }
            default -> aliasProblems.add(a.src() + " unknown kind " + k);
        }
    }

    // ------------------------------------------------------------------ tokens

    private static final Pattern TOK = Pattern.compile("\"[^\"]*\"|\\$\\d[\\d,]*(?:\\.\\d+)?|\\d[\\d,]*(?:\\.\\d+)?%?|n't|'s|[A-Za-z]+(?:-[A-Za-z]+)*|[^\\sA-Za-z0-9]");

    static List<String> tokens(String s) {
        String x = s.replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"');
        x = x.replaceAll("(?i)\\b([a-z]+)n't\\b", "$1 n't");
        List<String> out = new ArrayList<>();
        Matcher mm = TOK.matcher(x);
        while (mm.find()) {
            String t = mm.group();
            if (t.length() > 1 && t.endsWith(",") && t.matches("^\\$?\\d.*")) { out.add(t.substring(0, t.length() - 1)); out.add(","); }
            else out.add(t);
        }
        return out;
    }

    private static Atom lit(String kind, String v) { return new Atom(K.LIT, 'L', null, List.of(), false, kind, v, false, false); }

    private static Atom crit(String kindOp) {
        String[] ko = kindOp.split(":", -1);
        String kind = ko[0];
        boolean post = kind.equals("CMPPOST"), past = kind.equals("CHGP");
        if (post) kind = "CMP";
        if (past) kind = "CHG";
        return new Atom(K.valueOf(kind), 'C', ko[1].isEmpty() ? null : ko[1], List.of(), false, null, null, post, past);
    }

    private static final Atom GLUEATOM = new Atom(K.GLUE, 'G', null, List.of(), false, null, null, false, false);

    boolean known(String low) { return model.containsKey(low) || crit.containsKey(low) || GLUE.contains(low) || UNITS.contains(low) || NUMWORDS.contains(low); }

    /** classify a statement: longest phrase first over model / alias / critical / glue phrases, literals by form. */
    List<Item> classify(String text) {
        List<String> t = tokens(text);
        List<String> low = new ArrayList<>();
        for (String x : t) low.add(x.toLowerCase());
        List<Item> out = new ArrayList<>();
        int i = 0;
        while (i < t.size()) {
            String w = t.get(i), lw = low.get(i);
            boolean start = i == 0 || List.of(".", ";", "|", "!", "?").contains(t.get(i - 1));
            // literals
            if (w.startsWith("\"") && w.length() >= 2) { out.add(new Item(i, i + 1, w, List.of(lit("text", w)))); i++; continue; }
            String num = null;
            if (w.matches("^\\$\\d.*")) { out.add(new Item(i, i + 1, w, List.of(lit("money", w)))); i++; continue; }
            if (w.matches("^\\d[\\d,]*(\\.\\d+)?%$")) { out.add(new Item(i, i + 1, w, List.of(lit("pct", w)))); i++; continue; }
            if (w.matches("^\\d[\\d,]*(\\.\\d+)?$")) num = w.replace(",", "");
            else if (NUMWORDS.contains(lw) && !lw.equals("one")) num = String.valueOf(NUMWORDS.indexOf(lw));
            else if (fix && tensValue(lw) != null) num = tensValue(lw);
            if (num != null) {
                // FIX (GENERAL): `<N> dollars` is the amount $N
                if (fix && i + 1 < t.size() && (low.get(i + 1).equals("dollars") || low.get(i + 1).equals("dollar"))) {
                    out.add(new Item(i, i + 2, w + " " + t.get(i + 1), List.of(lit("money", "$" + num))));
                    i += 2;
                    continue;
                }
                // FIX (GENERAL): `<N> years old` is an age, not a duration: the number, then the phrase `years old` is looked up as written
                boolean old = fix && i + 2 < t.size() && (low.get(i + 1).equals("years") || low.get(i + 1).equals("year")) && low.get(i + 2).equals("old");
                if (!old && i + 1 < t.size() && UNITS.contains(low.get(i + 1))) {
                    String u = low.get(i + 1);
                    if (!u.endsWith("s") && !num.equals("1")) u = u + "s";
                    out.add(new Item(i, i + 2, w + " " + t.get(i + 1), List.of(lit("dur", num + " " + u))));
                    i += 2;
                    continue;
                }
                out.add(new Item(i, i + 1, w, List.of(lit("num", num))));
                i++;
                continue;
            }
            // `in` + duration: a window counted back from now (`in 60 days` = `in the last 60 days`)
            if (lw.equals("in") && i + 2 < t.size() && (t.get(i + 1).matches("^\\d[\\d,]*$") || NUMWORDS.contains(low.get(i + 1))) && UNITS.contains(low.get(i + 2))) {
                out.add(new Item(i, i + 1, w, List.of(crit("TIME:LAST"))));
                i++;
                continue;
            }
            // labels: one capital letter; sentence-initial "A" before a word is the article
            if (w.length() == 1 && Character.isUpperCase(w.charAt(0))) {
                boolean article = w.equals("A") && start && i + 1 < t.size() && !t.get(i + 1).equals("'s") && !low.get(i + 1).equals("and") && Character.isLetter(t.get(i + 1).charAt(0));
                if (!article) { out.add(new Item(i, i + 1, w, List.of(lit("label", w)))); i++; continue; }
            }
            // names: capitalised, not a known word; only where the model has a naming property
            if (w.length() >= 2 && Character.isUpperCase(w.charAt(0)) && w.substring(1).chars().allMatch(Character::isLowerCase) && !known(lw)) {
                if (!m.naming.isEmpty()) { out.add(new Item(i, i + 1, w, List.of(lit("name", w)))); i++; continue; }
            }
            // FIX (GENERAL): `own` directly after a possessive pronoun adds nothing (`its own total` = `its total`)
            if (fix && lw.equals("own") && i > 0 && List.of("its", "his", "her", "their").contains(low.get(i - 1))) { out.add(new Item(i, i + 1, w, List.of(GLUEATOM))); i++; continue; }
            // FIX (GENERAL): `inclusive` directly after `between <v> and <v>` (between is already inclusive)
            if (fix && lw.equals("inclusive") && out.size() >= 4 && out.get(out.size() - 1).alts().get(0).k() == K.LIT && out.get(out.size() - 3).alts().get(0).k() == K.LIT
                    && out.get(out.size() - 2).surface().equalsIgnoreCase("and") && out.get(out.size() - 4).surface().equalsIgnoreCase("between")) { out.add(new Item(i, i + 1, w, List.of(GLUEATOM))); i++; continue; }
            // phrases, longest first
            boolean done = false;
            for (int len = Math.min(maxLen, t.size() - i); len >= 1 && !done; len--) {
                String p = String.join(" ", low.subList(i, i + len));
                List<Atom> alts = new ArrayList<>();
                if (model.containsKey(p)) alts.addAll(model.get(p));
                if (crit.containsKey(p)) {
                    if (p.equals("in the past") && i + len < t.size() && (t.get(i + len).matches("^\\d.*") || NUMWORDS.contains(low.get(i + len)))) alts.add(crit("TIME:LAST"));
                    else if (p.equals("in the past")) alts.add(crit("TIME:AGO"));
                    else alts.add(crit(crit.get(p)));
                }
                if (GLUE.contains(p)) alts.add(GLUEATOM);
                if (alts.isEmpty()) continue;
                out.add(new Item(i, i + len, String.join(" ", t.subList(i, i + len)), alts));
                i += len;
                done = true;
            }
            if (done) continue;
            out.add(new Item(i, i + 1, w, List.of(new Atom(K.UNK, 'U', null, List.of(), false, null, null, false, false))));
            i++;
        }
        return out;
    }

    static String classes(List<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item it : items) { if (sb.length() > 0) sb.append(' '); sb.append(it.surface().replace(' ', '_')).append('/').append(it.clsText()); }
        return sb.toString();
    }

    static List<String> unknown(List<Item> items) {
        // consecutive UNKNOWN words are reported as one phrase (`add up to`)
        List<String> u = new ArrayList<>();
        int last = -2;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.cls() != 'U') continue;
            String w = it.surface().toLowerCase();
            if (last == i - 1 && !u.isEmpty()) u.set(u.size() - 1, u.get(u.size() - 1) + " " + w);
            else u.add(w);
            last = i;
        }
        return u;
    }
}
