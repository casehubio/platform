package io.casehub.template.registry.nlp.svo.experiment1015h;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 9): deterministic pre-pass. Generates candidate texts for one item; H9 evaluates each with
 * the unchanged stack and accepts only if every candidate that parses gives one and the same tree. No model calls; every rule
 * is a closed word list or reads the data model (Lex).
 * <p>
 * Stages (switchable): CTX (same-line back-reference), SPLIT, EQ, REF, CLAUSE, L1FIX. FP is in Fp9. The original text is
 * always a candidate. Two families: the deterministic rewrite (SPLIT/EQ/REF/CTX), and, with CLAUSE, every clause-splitting
 * alternative on top of it.
 */
final class P9 {

    /** group: for name-labelled candidates, the unlabelled text they were made from (the type assignments of one text form a group). */
    record Cand(String text, List<String> tags, String group, String nameKey) {}

    /** the text of an alternative with every proper name replaced by '#': labelled variants and their unlabelled source share it. */
    static String nameKey(Lex lx, Alt a) {
        StringBuilder sb = new StringBuilder();
        for (Line l : a.lines()) {
            List<String> t = Lex.tok(l.text());
            for (int i = 0; i < t.size(); i++) if (lx.isName(t.get(i))) t.set(i, "#");
            sb.append(Lex.join(t)).append(" | ");
        }
        return sb.toString();
    }

    private static final ThreadLocal<Map<String, String>> NAMEKEY = ThreadLocal.withInitial(LinkedHashMap::new);

    private static final ThreadLocal<Map<String, String>> GROUP = ThreadLocal.withInitial(LinkedHashMap::new);

    record Gen(List<Cand> cands, boolean capped, String note) {}

    static final int MAX_CANDS = 256, MAX_LINE_ALTS = 96, MAX_DEPTH = 8;

    /** one outline line with the rewrites that produced it. */
    record Line(String text, List<String> tags) {}

    record Alt(List<Line> lines) {
        List<String> tags() { Set<String> t = new LinkedHashSet<>(); for (Line l : lines) t.addAll(l.tags()); return new ArrayList<>(t); }
    }

    static Gen candidates(R.M m, String item, Set<String> st) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        out.put(item, List.of());
        GROUP.get().clear();
        NAMEKEY.get().clear();
        boolean any = st.contains("CTX") || st.contains("SPLIT") || st.contains("EQ") || st.contains("REF") || st.contains("CLAUSE") || st.contains("L1FIX");
        if (!any) return gen(out, false, null);
        Lex lx = Lex.of(m);
        List<String> itemTags = new ArrayList<>();
        List<String> segs = split(item, st.contains("SPLIT"), itemTags);
        // deterministic family: per line EQ, REF (name-of, for-frame)
        List<Line> det = new ArrayList<>();
        for (String s : segs) {
            List<String> tags = new ArrayList<>(itemTags);
            String x = s;
            if (st.contains("EQ")) x = eq(lx, x, tags);
            List<String> ls = List.of(x);
            if (st.contains("REF")) ls = refLine(lx, x, tags);
            for (String l : ls) det.add(new Line(l, tags));
        }
        boolean capped = false;
        String note = null;
        // family A
        addFinal(lx, st, new Alt(det), out);
        // L1FIX: proper names written as labelled things, every type with a naming property tried (generate-and-test)
        if (st.contains("L1FIX")) {
            for (Alt a : names(lx, new Alt(det))) addFinal(lx, st, a, out);
            if (lx.naming()) NAMEKEY.get().putIfAbsent(item, nameKey(lx, new Alt(det)));
        }
        // family B: clause splitting on top of A
        if (st.contains("CLAUSE")) {
            List<List<Alt>> per = new ArrayList<>();
            List<Line> pre = st.contains("REF") ? pronouns(lx, det) : det;
            for (Line l : pre) {
                List<Alt> alts = new ArrayList<>();
                boolean[] cap = {false};
                expand(lx, st, l, 0, alts, cap);
                if (cap[0] || alts.size() > MAX_LINE_ALTS) { capped = true; note = "line `" + l.text() + "` has more than " + MAX_LINE_ALTS + " clause readings"; break; }
                per.add(alts);
            }
            if (!capped) {
                List<Alt> combos = new ArrayList<>();
                combos.add(new Alt(new ArrayList<>()));
                for (List<Alt> alts : per) {
                    List<Alt> next = new ArrayList<>();
                    for (Alt c : combos) for (Alt a : alts) {
                        List<Line> ls = new ArrayList<>(c.lines());
                        ls.addAll(a.lines());
                        next.add(new Alt(ls));
                    }
                    combos = next;
                    if (combos.size() > MAX_CANDS) { capped = true; note = "more than " + MAX_CANDS + " clause-split combinations"; break; }
                }
                if (!capped) for (Alt a : combos) {
                    addFinal(lx, st, a, out);
                    if (st.contains("L1FIX")) for (Alt b : names(lx, a)) addFinal(lx, st, b, out);
                }
            }
        }
        if (out.size() > MAX_CANDS * 2) { capped = true; note = out.size() + " candidates"; }
        // SPLIT: an item written as sentences / ';' lines / inline 'all of:' is the same conjunction as its outline lines, so the
        // unsplit text is not read a second time (round 8's compound-item expansion of such text is also what did not terminate)
        // Kept when the item has names, pronouns or a state word used as a noun: there the round 6 compound reading binds
        // across sentences in a way separate outline lines do not.
        if (!itemTags.isEmpty() && out.size() > 1 && !crossSentence(lx, item)) out.remove(item);
        return gen(out, capped, note);
    }

    private static boolean crossSentence(Lex lx, String item) {
        List<String> t = Lex.tok(item);
        for (int i = 0; i < t.size(); i++) {
            String w = t.get(i).toLowerCase();
            if (lx.isName(t.get(i)) || List.of("he", "she", "it", "its", "his", "her", "their", "they", "him", "them").contains(w)) return true;
            if (w.equals("the") && i + 1 < t.size() && lx.enumNounType(t, i + 1) != null) return true;
        }
        return false;
    }

    private static Gen gen(Map<String, List<String>> out, boolean capped, String note) {
        List<Cand> cs = new ArrayList<>();
        for (var e : out.entrySet()) cs.add(new Cand(e.getKey(), e.getValue(), GROUP.get().get(e.getKey()), NAMEKEY.get().get(e.getKey())));
        return new Gen(cs, capped, note);
    }

    /** pronoun resolution (REF), EQ again on split lines, then CTX same-line binding; adds the candidate. */
    private static void addFinal(Lex lx, Set<String> st, Alt a, Map<String, List<String>> out) {
        List<Line> ls = a.lines();
        if (st.contains("REF")) ls = pronouns(lx, ls);
        if (st.contains("EQ")) {
            List<Line> e = new ArrayList<>();
            for (Line l : ls) { List<String> tags = new ArrayList<>(l.tags()); String x = eq(lx, l.text(), tags); e.add(new Line(x, tags)); }
            ls = e;
        }
        if (st.contains("CTX")) {
            List<Line> c = new ArrayList<>();
            for (Line l : ls) c.addAll(ctxLine(lx, l));
            ls = c;
        }
        List<String> texts = new ArrayList<>();
        Set<String> tags = new LinkedHashSet<>();
        for (Line l : ls) { if (!l.text().isBlank()) texts.add(l.text()); tags.addAll(l.tags()); }
        if (texts.isEmpty()) return;
        String t = String.join(" | ", texts);
        List<String> prev = out.get(t);
        if (prev == null || prev.size() > tags.size()) out.put(t, new ArrayList<>(tags));
        String grp = null;
        for (Line l : a.lines()) for (String tg : l.tags()) if (tg.startsWith("GROUP=")) grp = tg.substring(6);
        if (grp != null) {
            List<String> clean = new ArrayList<>(tags);
            clean.removeIf(x -> x.startsWith("GROUP="));
            out.put(t, clean);
            GROUP.get().putIfAbsent(t, grp);
        } else if (lx.naming()) NAMEKEY.get().putIfAbsent(t, nameKey(lx, a));
    }

    // ================================================================ SPLIT

    private static final Pattern ALLOF = Pattern.compile("^(?i)all of\\s*:\\s*(.*)$");
    private static final Set<String> ABBREV = Set.of("e.g", "i.e", "etc", "vs", "mr", "mrs", "ms", "dr", "st", "no", "approx", "cf");

    static List<String> split(String item, boolean on, List<String> tags) {
        String s = item.strip();
        if (!on) return H9.lines(s);
        Matcher a = ALLOF.matcher(s);
        if (a.matches()) { s = a.group(1); tags.add("SPLIT:all-of"); }
        List<String> out = new ArrayList<>();
        List<String> pieces = H9.lines(s);
        boolean more = false;
        for (String p : pieces) {
            List<String> ss = sentences(p);
            if (ss.size() > 1) more = true;
            out.addAll(ss);
        }
        if (more) tags.add("SPLIT:sentences");
        return out;
    }

    /** split at ';' and at sentence ends ('.', '!', '?' followed by white space or the end), outside quotes, not after abbreviations. */
    static List<String> sentences(String p) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '"') q = !q;
            boolean end = false;
            if (!q && c == ';') end = true;
            if (!q && (c == '.' || c == '!' || c == '?') && (i + 1 == p.length() || Character.isWhitespace(p.charAt(i + 1)))) {
                Matcher w = Pattern.compile("([A-Za-z.]+)$").matcher(cur);
                end = !(c == '.' && w.find() && ABBREV.contains(w.group(1).toLowerCase()));
            }
            if (end) { if (!cur.toString().isBlank()) out.add(cur.toString().strip()); cur.setLength(0); continue; }
            cur.append(c);
        }
        if (!cur.toString().isBlank()) out.add(cur.toString().strip());
        return out;
    }

    // ================================================================ EQ (closed equivalences)

    private static final String NUM = "\\$?\\d[\\d,]*(?:\\.\\d+)?%?";
    private static final String UNIT = "(?:second|minute|hour|day|week|month|year)s?";

    private record Rule(String tag, Pattern p, Function<Matcher, String> f) {}

    private static Rule rule(String tag, String re, String rep) {
        return new Rule(tag, Pattern.compile(re, Pattern.CASE_INSENSITIVE), mm -> {
            String r = rep;
            for (int g = mm.groupCount(); g >= 1; g--) r = r.replace("$" + g, mm.group(g) == null ? "" : mm.group(g));
            return r;
        });
    }

    private static final List<Rule> EQ_RULES = List.of(
            rule("contraction", "\\b(does|is|are|has|have|do|was|were|did)n't\\b", "$1 not"),
            rule("contraction", "\\bcan't\\b", "cannot"),
            rule("or-more", "(?<![\\w$])(" + NUM + ")\\s+or\\s+(?:more|greater|above|higher|over)\\b", "at least $1"),
            rule("or-less", "(?<![\\w$])(" + NUM + ")\\s+or\\s+(?:less|fewer|below|lower|under)\\b", "at most $1"),
            rule("at-least", "\\b(?:greater|more|higher) than or equal to\\b", "at least"),
            rule("at-least", "\\bequal to or (?:greater|more|higher) than\\b", "at least"),
            rule("at-least", "\\bat least equal to\\b", "at least"),
            rule("at-least", "\\bequals or exceeds\\b", "is at least"),
            rule("at-most", "\\b(?:less|lower|fewer) than or equal to\\b", "at most"),
            rule("at-most", "\\bequal to or (?:less|lower|fewer) than\\b", "at most"),
            rule("at-most", "\\bat most equal to\\b", "at most"),
            rule("at-most", "\\b(?:no|not) more than\\b", "at most"),
            rule("at-least", "\\b(?:no|not) (?:less|fewer) than\\b", "at least"),
            rule("on-or-before", "\\b(?:no|not) later than\\b", "on or before"),
            rule("on-or-after", "\\b(?:no|not) earlier than\\b", "on or after"),
            rule("before-after", "\\bis later than\\b", "is after"),
            rule("before-after", "\\bis earlier than\\b", "is before"),
            rule("away", "\\b(\\d+\\s+" + UNIT + ")\\s+(?:from now|in the future)\\b", "$1 away"),
            rule("ago", "\\b(\\d+\\s+" + UNIT + ")\\s+in the past\\b", "$1 ago"),
            rule("ago-was", "\\bwas (?:more than|over) (\\d+\\s+" + UNIT + ") (ago|away)\\b", "is more than $1 $2"),
            rule("ago-was", "\\bwas within the (last|next) (\\d+\\s+" + UNIT + ")\\b", "is within the $1 $2"),
            rule("ago-over", "\\b(?:is|lies) over (\\d+\\s+" + UNIT + ") (ago|away)\\b", "is more than $1 $2"),
            rule("lies", "\\blies (more than|within)\\b", "is $1"),
            rule("not-same", "\\b(?:is|are) not the same as\\b", "is not"),
            rule("not-same", "\\bis different from\\b", "is not"),
            rule("not-same", "\\bdiffers from\\b", "is not"),
            rule("not-same", "\\bis not equal to\\b", "is not"),
            rule("same", "\\bis the same as\\b", "is"),
            rule("same", "\\bis equal to\\b", "is"),
            rule("change", "\\bhas just (?:gone|risen|climbed|moved) (?:over|above)\\b", "rises above"),
            rule("change", "\\bhas just (?:exceeded|become (?:greater|more|higher) than)\\b", "rises above"),
            rule("change", "\\bhas just (?:fallen|dropped|gone|dipped|moved) (?:below|under)\\b", "drops below"),
            rule("change", "\\bhas just become (?:less|lower) than\\b", "drops below"),
            rule("change", "\\b(?:falls|goes|dips|drops) (?:below|under)\\b", "drops below"),
            rule("change", "\\b(?:goes|climbs|rises|moves) (?:over|above)\\b", "rises above"),
            rule("had-no", "\\bhas no ([a-z]+(?: [a-z]+)?) in (?:the last )?(\\d+\\s+" + UNIT + ")\\b", "has had no $1 in the last $2"),
            rule("cmp", "\\bis (?:above|higher than)\\b", "is over"),
            rule("cmp", "\\bis (?:below|lower than)\\b", "is under"),
            rule("cmp", "(?<!rises |drops |rise |drop |falls |fall |risen |dropped |fallen )\\babove\\b", "over"),
            rule("cmp", "(?<!rises |drops |rise |drop |falls |fall |risen |dropped |fallen )\\bbelow\\b", "under"));

    private static final Map<String, Integer> NUMWORDS = new LinkedHashMap<>();
    static {
        String[] u = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
        for (int i = 0; i < u.length; i++) NUMWORDS.put(u[i], i);
        String[] t = {"twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
        for (int i = 0; i < t.length; i++) NUMWORDS.put(t[i], 20 + 10 * i);
    }

    static String eq(Lex lx, String s, List<String> tags) {
        String x = s;
        for (int round = 0; round < 4; round++) {
            String before = x;
            x = applyRule(x, EQ_RULES.get(0), tags);
            x = applyRule(x, EQ_RULES.get(1), tags);
            x = numWords(x, tags);
            for (int i = 2; i < EQ_RULES.size(); i++) x = applyRule(x, EQ_RULES.get(i), tags);
            x = lexEq(lx, x, tags);
            if (x.equals(before)) break;
        }
        return x;
    }

    private static String applyRule(String x, Rule r, List<String> tags) {
        Matcher mm = r.p().matcher(x);
        StringBuilder sb = new StringBuilder();
        boolean hit = false;
        while (mm.find()) { hit = true; mm.appendReplacement(sb, Matcher.quoteReplacement(r.f().apply(mm))); }
        if (!hit) return x;
        mm.appendTail(sb);
        addTag(tags, "EQ:" + r.tag());
        return sb.toString();
    }

    static void addTag(List<String> tags, String t) { if (!tags.contains(t)) tags.add(t); }

    /** number words -> digits ("three or more", "twenty-five"); "one" is never changed (pronoun, "one of"). */
    private static String numWords(String x, List<String> tags) {
        Matcher mm = Pattern.compile("\\b([A-Za-z]+)(?:-([A-Za-z]+))?\\b").matcher(x);
        StringBuilder sb = new StringBuilder();
        boolean hit = false;
        while (mm.find()) {
            String a = mm.group(1).toLowerCase(), b = mm.group(2) == null ? null : mm.group(2).toLowerCase();
            Integer va = NUMWORDS.get(a);
            String rep = null;
            if (va != null && !a.equals("one") && !a.equals("zero")) {
                if (b == null) rep = String.valueOf(va);
                else if (va >= 20 && NUMWORDS.containsKey(b) && NUMWORDS.get(b) < 10 && NUMWORDS.get(b) > 0) rep = String.valueOf(va + NUMWORDS.get(b));
            }
            if (rep == null) { mm.appendReplacement(sb, Matcher.quoteReplacement(mm.group())); continue; }
            hit = true;
            mm.appendReplacement(sb, rep);
        }
        mm.appendTail(sb);
        if (hit) addTag(tags, "EQ:number-word");
        return sb.toString();
    }

    /** equivalences that need the model: some T, does not have a P of V, has fewer / more than N Xs, X's list is empty, has no / does not have any, has just become / changes to V. */
    private static String lexEq(Lex lx, String x, List<String> tags) {
        List<String> t = Lex.tok(x);
        boolean changed = false;
        for (int i = 0; i < t.size(); i++) {
            String w = t.get(i).toLowerCase();
            // some <mods> T (determiner, not "some of")
            if (w.equals("some") && i + 1 < t.size() && !t.get(i + 1).equalsIgnoreCase("of") && headWithin(lx, t, i + 1, 3)) {
                String art = Lex.article(t.get(i + 1));
                t.set(i, Character.isUpperCase(t.get(i).charAt(0)) ? Character.toUpperCase(art.charAt(0)) + art.substring(1) : art);
                addTag(tags, "EQ:some");
                changed = true;
            }
            // has fewer / more than N <plural relation or type>
            if ((w.equals("has") || w.equals("have")) && i + 4 < t.size() && t.get(i + 2).equalsIgnoreCase("than") && t.get(i + 3).matches("\\d+")
                    && (t.get(i + 1).equalsIgnoreCase("fewer") || t.get(i + 1).equalsIgnoreCase("more")) && pluralHead(lx, t, i + 4)) {
                int n = Integer.parseInt(t.get(i + 3));
                boolean fewer = t.get(i + 1).equalsIgnoreCase("fewer");
                if (!fewer || n >= 1) {
                    t.set(i + 1, "at");
                    t.set(i + 2, fewer ? "most" : "least");
                    t.set(i + 3, String.valueOf(fewer ? n - 1 : n + 1));
                    addTag(tags, fewer ? "EQ:fewer-than" : "EQ:more-than-count");
                    changed = true;
                }
            }
            // has just become / changed to / turned <state word>; changes to <state word>
            if (w.equals("has") && i + 3 < t.size() && t.get(i + 1).equalsIgnoreCase("just")) {
                int v = -1;
                if (t.get(i + 2).equalsIgnoreCase("become") || t.get(i + 2).equalsIgnoreCase("turned")) v = i + 3;
                else if (t.get(i + 2).equalsIgnoreCase("changed") && i + 4 < t.size() && t.get(i + 3).equalsIgnoreCase("to")) v = i + 4;
                if (v > 0 && v < t.size() && lx.enumVals.containsKey(t.get(v).toLowerCase())) {
                    List<String> nt = new ArrayList<>(t.subList(0, i));
                    nt.add("becomes");
                    nt.addAll(t.subList(v, t.size()));
                    t = nt;
                    addTag(tags, "EQ:has-just");
                    changed = true;
                }
            }
            if (w.equals("changes") && i + 2 < t.size() && t.get(i + 1).equalsIgnoreCase("to") && lx.enumVals.containsKey(t.get(i + 2).toLowerCase())) {
                t.set(i, "becomes");
                t.remove(i + 1);
                addTag(tags, "EQ:changes-to");
                changed = true;
            }
            // does not have / own / hold any <plural Xs>  ->  has no <Xs>
            if ((w.equals("does") || w.equals("do")) && i + 4 < t.size() && t.get(i + 1).equalsIgnoreCase("not") && List.of("have", "own", "hold").contains(t.get(i + 2).toLowerCase())
                    && t.get(i + 3).equalsIgnoreCase("any") && pluralHead(lx, t, i + 4)) {
                List<String> nt = new ArrayList<>(t.subList(0, i));
                nt.add(w.equals("does") ? "has" : "have");
                nt.add("no");
                nt.addAll(t.subList(i + 4, t.size()));
                t = nt;
                addTag(tags, "EQ:not-any");
                changed = true;
            }
        }
        String y = changed ? Lex.join(t) : x;
        // "<the|a> T is a/an <state words> T" -> "<the|a> T is <state words>" ("the customer is a gold customer")
        List<String> u = Lex.tok(y);
        int isAt = u.indexOf("is");
        if (isAt >= 2 && isAt + 3 < u.size() && List.of("a", "an").contains(u.get(isAt + 1).toLowerCase())) {
            String[] t1 = lx.typeAt(u, isAt - 1);
            String[] t2 = lx.typeAt(u, u.size() - 1);
            boolean states = true;
            for (int k = isAt + 2; k < u.size() - 1; k++) if (!lx.enumVals.containsKey(u.get(k).toLowerCase())) states = false;
            if (t1 != null && t2 != null && t1[1].equals(t2[1]) && t2[0].equals("1") && states) {
                y = Lex.join(cat(sub(u, 0, isAt + 1), sub(u, isAt + 2, u.size() - 1)));
                addTag(tags, "EQ:is-a-state-T");
            }
        }
        // <X>'s (list of) <Xs> (list) is empty  ->  <X> has no <Xs>
        Matcher em = Pattern.compile("^(.+?)'s (?:list of )?([a-z]+)(?: list)? is empty\\.?$", Pattern.CASE_INSENSITIVE).matcher(y);
        if (em.matches() && lx.relPlural.containsKey(em.group(2).toLowerCase())) { y = em.group(1) + " has no " + em.group(2); addTag(tags, "EQ:is-empty"); }
        // <NP> does not have a <property> of <value>  ->  <NP>'s <property> is not <value>
        Matcher dn = Pattern.compile("^((?:\\S+\\s){0,3}?\\S+) does not have an? ([a-z]+(?: [a-z]+)?) of (\\S+?)\\.?$", Pattern.CASE_INSENSITIVE).matcher(y);
        if (dn.matches() && lx.allPropPhrases.contains(dn.group(2).toLowerCase()) && !containsVerb(dn.group(1))) { y = dn.group(1) + "'s " + dn.group(2) + " is not " + dn.group(3); addTag(tags, "EQ:not-have-of"); }
        return y;
    }

    private static boolean containsVerb(String s) { for (String w : Lex.tok(s)) if (Lex.VERBS.contains(w.toLowerCase())) return true; return false; }

    /** a type word or relation noun within the next k tokens (modifiers allowed in between). */
    static boolean headWithin(Lex lx, List<String> t, int i, int k) {
        for (int j = i; j < Math.min(t.size(), i + k); j++) {
            if (lx.typeAt(t, j) != null || lx.relAt(t, j) != null) return true;
            String w = t.get(j).toLowerCase();
            if (Lex.FUNCTION.contains(w) || Lex.VERBS.contains(w) || w.equals("'s") || !w.matches("[a-z\\-]+")) return false;
        }
        return false;
    }

    static boolean pluralHead(Lex lx, List<String> t, int i) {
        for (int j = i; j < Math.min(t.size(), i + 3); j++) {
            String[] ty = lx.typeAt(t, j);
            if (ty != null) return ty[2].equals("p");
            String[] r = lx.relAt(t, j);
            if (r != null) return r[2].equals("p");
        }
        return false;
    }

    // ================================================================ REF

    /** the P of Name -> Name's P (also of Name's Q); "For a/some T, ..." -> there is a T + the rest. */
    static List<String> refLine(Lex lx, String s, List<String> tags) {
        Matcher fm = Pattern.compile("^(?i)for (?:a|an|some) ((?:[a-z\\-]+ ){0,2}?[a-z\\-]+(?: [a-z\\-]+)?)\\s*,\\s*(.+)$").matcher(s.strip());
        if (fm.matches()) {
            List<String> np = Lex.tok(fm.group(1));
            String[] ty = lx.typeAt(np, np.size() - 1);
            if (ty == null && np.size() >= 2) ty = lx.typeAt(np, np.size() - 2);
            if (ty != null) {
                addTag(tags, "REF:for-frame");
                List<String> out = new ArrayList<>();
                out.add("there is " + Lex.article(fm.group(1)) + " " + fm.group(1));
                out.addAll(refLine(lx, fm.group(2), tags));
                return out;
            }
        }
        List<String> t = Lex.tok(s);
        boolean changed = false;
        // "the number / sum / highest / lowest / average of the T's <Xs>" -> "... of <Xs> of the T" (the schema's aggregate form)
        for (int i = 0; i + 5 < t.size(); i++) {
            if (!t.get(i).equalsIgnoreCase("the") || !List.of("number", "sum", "highest", "lowest", "average").contains(t.get(i + 1).toLowerCase()) || !t.get(i + 2).equalsIgnoreCase("of")) continue;
            int ap = -1;
            for (int j = i + 3; j < Math.min(t.size(), i + 8); j++) if (t.get(j).equals("'s")) { ap = j; break; }
            if (ap < 0) continue;
            List<String> owner = sub(t, i + 3, ap);
            String ot = ownerType(lx, owner);
            if (ot == null || ot.isEmpty()) continue;
            int k = ap + 1;
            while (k < t.size() && lx.enumVals.containsKey(t.get(k).toLowerCase())) k++;
            String[] r = k < t.size() ? lx.relAt(t, k) : null;
            if (r == null || !r[2].equals("p")) continue;
            int e = k + Integer.parseInt(r[0]);
            List<String> nt = cat(cat(sub(t, 0, i + 3), sub(t, ap + 1, e)), cat(List.of("of"), lowerFirst(owner)));
            nt.addAll(sub(t, e, t.size()));
            t = nt;
            changed = true;
            addTag(tags, "REF:possessive-of");
        }
        for (int i = 0; i + 3 < t.size(); i++) {
            if (!t.get(i).equalsIgnoreCase("the")) continue;
            String[] p = lx.propAt(t, i + 1);
            if (p == null) continue;
            int L = Integer.parseInt(p[0]);
            int of = i + 1 + L;
            if (of + 1 >= t.size() || !t.get(of).equalsIgnoreCase("of") || !lx.isName(t.get(of + 1))) continue;
            int end = of + 2;
            List<String> owner = new ArrayList<>(List.of(t.get(of + 1)));
            while (end + 1 < t.size() && t.get(end).equals("'s")) {
                String[] q = lx.propAt(t, end + 1);
                if (q == null) break;
                int ql = Integer.parseInt(q[0]);
                owner.addAll(t.subList(end, end + 1 + ql));
                end = end + 1 + ql;
            }
            List<String> rep = new ArrayList<>(owner);
            rep.add("'s");
            rep.addAll(t.subList(i + 1, i + 1 + L));
            if (i == 0) rep.set(0, rep.get(0));
            List<String> nt = new ArrayList<>(t.subList(0, i));
            nt.addAll(rep);
            nt.addAll(t.subList(end, t.size()));
            t = nt;
            changed = true;
            addTag(tags, "REF:of-name");
        }
        return List.of(changed ? Lex.join(t) : s);
    }

    /** a thing mentioned in the item: a name, a labelled thing, or an unlabelled thing of a type. */
    /** words: the state words of the noun phrase that introduced or mentioned it ("a pet dog", "a black cat"). */
    private record Thing(String key, List<String> ref, String type, Set<String> words) {
        Thing(String key, List<String> ref, String type) { this(key, ref, type, Set.of()); }
    }

    /**
     * possessive pronouns (its / their / his / her + property) and he / she: replaced by the one thing mentioned before them that
     * fits (has that property; for he / she: a name or a thing of a type with a naming property). Nothing is changed when zero or
     * several things fit.
     */
    static List<Line> pronouns(Lex lx, List<Line> lines) {
        List<Thing> seen = new ArrayList<>();
        List<Line> out = new ArrayList<>();
        for (Line l : lines) {
            List<String> t = Lex.tok(l.text());
            List<String> tags = new ArrayList<>(l.tags());
            List<String> nt = new ArrayList<>();
            for (int i = 0; i < t.size(); i++) {
                String w = t.get(i).toLowerCase();
                if (List.of("its", "their", "his", "her").contains(w) && i + 1 < t.size()) {
                    String[] p = lx.propAt(t, i + 1);
                    String phrase = p != null ? p[1] : null;
                    if (phrase != null) {
                        Thing fit = only(seen, th -> th.type() == null ? anyNamingHas(lx, phrase) : lx.hasProp(th.type(), phrase));
                        if (fit != null && !fit.ref().isEmpty()) { nt.addAll(fit.ref()); nt.add("'s"); addTag(tags, "REF:pronoun"); note(lx, t, i, seen); continue; }
                    }
                }
                // "the dog" (a state word used as a noun) -> the one thing of that type mentioned before
                if (w.equals("the") && i + 1 < t.size() && lx.typeAt(t, i + 1) == null && lx.relAt(t, i + 1) == null) {
                    String et = lx.enumNounType(t, i + 1);
                    if (et != null) {
                        String sw = t.get(i + 1).toLowerCase();
                        Thing fit = only(seen, th -> et.equals(th.type()));
                        // only when that thing was itself described with the word ("a pet dog ... the dog"), so no constraint is lost
                        if (fit != null && seen.stream().anyMatch(th -> th.key().equals(fit.key()) && th.words().contains(sw))) { nt.addAll(fit.ref()); addTag(tags, "REF:state-noun"); i++; continue; }
                    }
                }
                if (List.of("he", "she", "him").contains(w) || (w.equals("her") && !(i + 1 < t.size() && lx.propAt(t, i + 1) != null))) {
                    Thing fit = only(seen, th -> th.type() == null || lx.m.naming.containsKey(th.type()));
                    if (fit != null && !fit.ref().isEmpty()) { nt.addAll(fit.ref()); addTag(tags, "REF:pronoun"); continue; }
                }
                note(lx, t, i, seen);
                nt.add(t.get(i));
            }
            out.add(new Line(Lex.join(nt), tags));
        }
        return out;
    }

    private static boolean anyNamingHas(Lex lx, String phrase) { for (String ty : lx.m.naming.keySet()) if (lx.hasProp(ty, phrase)) return true; return false; }

    private static Thing only(List<Thing> seen, java.util.function.Predicate<Thing> fits) {
        Thing f = null;
        Set<String> keys = new LinkedHashSet<>();
        for (Thing th : seen) if (fits.test(th) && keys.add(th.key())) f = th;
        return keys.size() == 1 ? f : null;
    }

    /** records the thing that starts at token i, if any. */
    private static void note(Lex lx, List<String> t, int i, List<Thing> seen) {
        String tok = t.get(i);
        if (lx.isName(tok)) { seen.add(new Thing("name:" + tok, List.of(tok), null)); return; }
        String[] ty = lx.typeAt(t, i);
        String type = null;
        int len = 0;
        if (ty != null && ty[2].equals("s")) { type = ty[1]; len = Integer.parseInt(ty[0]); }
        else {
            String[] r = lx.relAt(t, i);
            if (r != null && r[2].equals("s") && !r[1].contains(";") && i > 0 && List.of("a", "an", "the", "another").contains(t.get(i - 1).toLowerCase())) { type = r[1]; len = Integer.parseInt(r[0]); }
            // a possessed relation ("Mark's employer", "his employer") is a thing too; it has no simple reference, so it can only block
            else if (r != null && r[2].equals("s") && !r[1].contains(";") && i > 0 && List.of("'s", "his", "her", "its", "their").contains(t.get(i - 1).toLowerCase())) {
                seen.add(new Thing("poss:" + r[1] + "@" + i + ":" + t.hashCode(), List.of(), r[1]));
                return;
            }
        }
        if (type == null) { type = lx.enumNounType(t, i); len = 1; }
        if (type == null) return;
        String word = lx.word(type);
        Set<String> words = new LinkedHashSet<>();
        int j = i - 1;
        while (j >= 0 && lx.enumVals.containsKey(t.get(j).toLowerCase())) words.add(t.get(j--).toLowerCase());
        if (lx.enumVals.containsKey(t.get(i).toLowerCase())) words.add(t.get(i).toLowerCase());
        if (i + len < t.size() && lx.enumVals.containsKey(t.get(i + len).toLowerCase())) words.add(t.get(i + len).toLowerCase());
        if (i + len < t.size() && Lex.isLabel(t.get(i + len))) { seen.add(new Thing(type + "#" + t.get(i + len), List.of(word, t.get(i + len)), type, words)); return; }
        boolean another = i > 0 && t.get(i - 1).equalsIgnoreCase("another");
        seen.add(new Thing(type + (another ? "#another" : ""), another ? List.of("the", "other", word) : List.of("the", word), type, words));
    }

    // ================================================================ CTX: same-line back-reference

    /**
     * "a car's odometer is over the car's service mileage" -> "there is a car | the car's odometer is over the car's service mileage":
     * the line introduces a car (line-initially or after "of") and refers back to "the car" later in the same line. Not applied
     * to negated lines.
     */
    static List<Line> ctxLine(Lex lx, Line l) {
        List<String> t = Lex.tok(l.text());
        if (t.isEmpty()) return List.of(l);
        String first = t.get(0).toLowerCase();
        if (first.equals("not") || first.equals("no") || first.equals("there") || first.equals("none")) return List.of(l);
        for (int i = 0; i < t.size(); i++) {
            String w = t.get(i).toLowerCase();
            if (!(w.equals("a") || w.equals("an"))) continue;
            if (!(i == 0 || t.get(i - 1).equalsIgnoreCase("of"))) continue;
            int j = i + 1, mods = 0;
            String[] ty = null;
            while (j < t.size() && mods <= 2) {
                ty = lx.typeAt(t, j);
                if (ty != null) break;
                String x = t.get(j).toLowerCase();
                if (!lx.enumVals.containsKey(x)) break;
                j++;
                mods++;
            }
            if (ty == null || !ty[2].equals("s")) continue;
            int end = j + Integer.parseInt(ty[0]);
            if (end < t.size() && Lex.isLabel(t.get(end))) continue;
            String word = lx.word(ty[1]);
            boolean back = false;
            for (int k = end; k + 1 < t.size(); k++) {
                if (!t.get(k).equalsIgnoreCase("the")) continue;
                String[] ty2 = lx.typeAt(t, k + 1);
                if (ty2 == null || !ty2[1].equals(ty[1]) || !ty2[2].equals("s")) continue;
                int e2 = k + 1 + Integer.parseInt(ty2[0]);
                if (e2 < t.size() && Lex.isLabel(t.get(e2))) continue;
                back = true;
                break;
            }
            if (!back) continue;
            List<String> intro = new ArrayList<>(List.of("there", "is"));
            intro.addAll(t.subList(i, end));
            intro.set(2, intro.get(2).toLowerCase());
            List<String> rest = new ArrayList<>(t.subList(0, i));
            rest.add(i == 0 ? "the" : "the");
            rest.add(word);
            rest.addAll(t.subList(end, t.size()));
            List<String> tags = new ArrayList<>(l.tags());
            addTag(tags, "CTX:same-line");
            return List.of(new Line(Lex.join(intro), tags), new Line(Lex.join(rest), tags));
        }
        return List.of(l);
    }

    // ================================================================ L1FIX: names as labelled things (generate-and-test over types)

    /**
     * Every proper name becomes a labelled thing: first mention "there is a &lt;type&gt; X | &lt;type&gt; X's name is "Name"", later
     * mentions "&lt;type&gt; X". Every assignment of types with a naming property to the names is generated; the checker decides
     * which parse. (Mechanism vii-b at the pre-pass level: names in object position, exact property phrases at L0.)
     */
    static List<Alt> names(Lex lx, Alt a) {
        if (!lx.naming()) return List.of();
        List<String> found = new ArrayList<>();
        for (Line l : a.lines()) for (String x : Lex.tok(l.text())) if (lx.isName(x) && !found.contains(x)) found.add(x);
        if (found.isEmpty() || found.size() > 4) return List.of();
        Set<String> used = new LinkedHashSet<>();
        for (Line l : a.lines()) for (String x : Lex.tok(l.text())) if (Lex.isLabel(x)) used.add(x);
        List<String> labels = new ArrayList<>();
        for (char c = 'Z'; c >= 'K' && labels.size() < found.size(); c--) if (!used.contains(String.valueOf(c))) labels.add(String.valueOf(c));
        if (labels.size() < found.size()) return List.of();
        List<String> types = new ArrayList<>(lx.m.naming.keySet());
        List<Alt> out = new ArrayList<>();
        int combos = (int) Math.pow(types.size(), found.size());
        for (int c = 0; c < combos; c++) {
            Map<String, String> ty = new LinkedHashMap<>();
            int x = c;
            for (String n : found) { ty.put(n, types.get(x % types.size())); x /= types.size(); }
            Set<String> introduced = new LinkedHashSet<>();
            List<Line> ls = new ArrayList<>();
            for (Line l : a.lines()) {
                List<String> t = Lex.tok(l.text());
                List<String> nt = new ArrayList<>();
                List<Line> before = new ArrayList<>();
                for (String tok : t) {
                    if (!ty.containsKey(tok)) { nt.add(tok); continue; }
                    String word = lx.word(ty.get(tok)), lab = labels.get(found.indexOf(tok));
                    if (introduced.add(tok)) {
                        List<String> tg = new ArrayList<>(l.tags());
                        addTag(tg, "L1FIX:name-label");
                        before.add(new Line("there is " + Lex.article(word) + " " + word + " " + lab, tg));
                        before.add(new Line(word + " " + lab + "'s " + lx.m.naming.get(ty.get(tok)) + " is \"" + tok + "\"", tg));
                    }
                    nt.add(word);
                    nt.add(lab);
                }
                ls.addAll(before);
                List<String> tg = new ArrayList<>(l.tags());
                if (!before.isEmpty() || !nt.equals(t)) addTag(tg, "L1FIX:name-label");
                ls.add(new Line(Lex.join(nt), tg));
            }
            List<String> g0 = new ArrayList<>(ls.get(0).tags());
            g0.add("GROUP=" + nameKey(lx, a));
            ls.set(0, new Line(ls.get(0).text(), g0));
            out.add(new Alt(ls));
        }
        return out;
    }

    // ================================================================ CLAUSE: generate every split, the checker tests each

    private static final Set<String> REL = Set.of("whose", "that", "which", "who");
    private static final Set<String> CMP_START = Set.of("over", "under", "more", "less", "greater", "above", "below", "at", "between", "within", "before", "after",
            "later", "earlier", "on", "equal", "exceeding", "higher", "lower", "not");
    private static final Set<String> POSSESS = Set.of("belonging", "owned", "placed", "made", "held");

    /** a head noun before position w: index, length, type, and the reference to write for it. */
    private record Head(int at, int len, String type, List<String> ref) {}

    private static List<Head> heads(Lex lx, List<String> t, int from, int to) {
        List<Head> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            if (lx.isName(t.get(i))) { out.add(new Head(i, 1, null, List.of(t.get(i)))); continue; }
            String[] ty = lx.typeAt(t, i);
            String type = null;
            int len = 0;
            if (ty != null) { type = ty[1]; len = Integer.parseInt(ty[0]); }
            else {
                String[] r = lx.relAt(t, i);
                if (r != null && !r[1].contains(";")) { type = r[1]; len = Integer.parseInt(r[0]); }
            }
            if (type == null) { type = lx.enumNounType(t, i); len = 1; }
            if (type == null || i + len > to) continue;
            String word = lx.word(type);
            List<String> ref = i + len < t.size() && Lex.isLabel(t.get(i + len)) ? List.of(word, t.get(i + len)) : List.of("the", word);
            out.add(new Head(i, len, type, ref));
            i += len - 1;
        }
        return out;
    }

    /**
     * heads a modifier at w may attach to: the noun phrases after the last verb before w (the noun phrase just before w and the
     * ones it is built from with of / in / on / for / 's), never across a verb. A head that is quantified or negated ("no order",
     * "at least 3 orders", a plural) is excluded: splitting its modifier off would change the quantifier's scope.
     */
    private static List<Head> attachHeads(Lex lx, List<String> t, int w) {
        int from = 0;
        for (int j = w - 1; j >= 0; j--) if (Lex.VERBS.contains(t.get(j).toLowerCase()) && !(j > 0 && t.get(j - 1).equalsIgnoreCase("there"))) { from = j + 1; break; }
        List<Head> out = new ArrayList<>();
        for (Head h : heads(lx, t, from, w)) if (!quantifiedHead(lx, t, h)) out.add(h);
        return out;
    }

    /** determiner of the head's noun phrase is no / a number / at least / at most / exactly / any / all / every, or the head word is plural. */
    private static boolean quantifiedHead(Lex lx, List<String> t, Head h) {
        if (h.type() == null) return false;
        String[] ty = lx.typeAt(t, h.at());
        if (ty != null && ty[2].equals("p")) return true;
        String[] r = ty == null ? lx.relAt(t, h.at()) : null;
        if (r != null && r[2].equals("p")) return true;
        int j = h.at() - 1;
        while (j >= 0 && (lx.enumVals.containsKey(t.get(j).toLowerCase()) || (!Lex.FUNCTION.contains(t.get(j).toLowerCase()) && !Lex.VERBS.contains(t.get(j).toLowerCase()) && t.get(j).matches("[a-z\\-]+")))) j--;
        if (j < 0) return false;
        String d = t.get(j).toLowerCase();
        return d.matches("\\d+") || List.of("no", "least", "most", "exactly", "any", "all", "every", "each", "none").contains(d);
    }

    /** extent ends for a modifier starting after w: each later ',' / 'and' / 'while' (outside 'between ... and'), and the end. */
    private static List<Integer> ends(List<String> t, int w) {
        List<Integer> out = new ArrayList<>();
        boolean between = false;
        for (int j = w + 1; j < t.size(); j++) {
            String x = t.get(j).toLowerCase();
            if (x.equals("between")) between = true;
            if ((x.equals("and") && !between) || x.equals(",") || x.equals("while")) out.add(j);
            if (x.equals("and") && between) between = false;
        }
        out.add(t.size());
        return out;
    }

    private static List<String> sub(List<String> t, int a, int b) { return new ArrayList<>(t.subList(Math.max(0, a), Math.min(t.size(), b))); }

    private static List<String> cat(List<String> a, List<String> b) { List<String> o = new ArrayList<>(a); o.addAll(b); return o; }

    private static List<String> cat(List<String> a, String b) { List<String> o = new ArrayList<>(a); o.add(b); return o; }

    private static List<String> poss(List<String> ref) { return cat(ref, "'s"); }

    /** strip leading connectors from a tail: ", and", "and", ",", "while". */
    private static List<String> rest(List<String> tail) {
        int i = 0;
        while (i < tail.size() && List.of(",", "and", "while", "also").contains(tail.get(i).toLowerCase())) i++;
        return sub(tail, i, tail.size());
    }

    private static boolean startsVerb(List<String> t) { return !t.isEmpty() && Lex.VERBS.contains(t.get(0).toLowerCase()); }

    /** options for what follows a modifier's extent: back into the main clause; a second modifier on the same head; a clause on the head (elided subject); an independent clause. */
    private static void withTail(List<List<List<String>>> opts, List<String> main, List<String> mod, List<String> tail, List<String> ref) {
        if (tail.isEmpty()) { opts.add(List.of(main, mod)); return; }
        opts.add(List.of(cat(main, tail), mod));
        List<String> r = rest(tail);
        if (r.isEmpty()) { opts.add(List.of(main, mod)); return; }
        String f = r.get(0).toLowerCase();
        if (f.equals("whose")) opts.add(List.of(main, mod, cat(poss(ref), sub(r, 1, r.size()))));
        else if (REL.contains(f)) opts.add(List.of(main, mod, cat(ref, sub(r, 1, r.size()))));
        else if (startsVerb(r)) opts.add(List.of(main, mod, cat(ref, r)));
        opts.add(List.of(main, mod, r));
    }

    private static void expand(Lex lx, Set<String> st, Line l, int depth, List<Alt> out, boolean[] cap) {
        if (cap[0]) return;
        if (out.size() > MAX_LINE_ALTS) { cap[0] = true; return; }
        List<String> t = Lex.tok(l.text());
        String[] tag = {null};
        List<List<List<String>>> opts = depth >= MAX_DEPTH ? null : options(lx, t, tag);
        if (opts == null || opts.isEmpty()) { out.add(new Alt(List.of(l))); return; }
        for (List<List<String>> o : opts) {
            List<String> tags = new ArrayList<>(l.tags());
            addTag(tags, "CLAUSE:" + tag[0]);
            List<List<Alt>> per = new ArrayList<>();
            for (List<String> nl : o) {
                if (nl.isEmpty()) continue;
                List<Alt> sub = new ArrayList<>();
                expand(lx, st, new Line(Lex.join(nl), tags), depth + 1, sub, cap);
                if (cap[0]) return;
                per.add(sub);
            }
            List<Alt> combos = new ArrayList<>();
            combos.add(new Alt(new ArrayList<>()));
            for (List<Alt> alts : per) {
                List<Alt> next = new ArrayList<>();
                for (Alt c : combos) for (Alt a : alts) next.add(new Alt(new ArrayList<>(cat2(c.lines(), a.lines()))));
                combos = next;
                if (combos.size() > MAX_LINE_ALTS) { cap[0] = true; return; }
            }
            out.addAll(combos);
            if (out.size() > MAX_LINE_ALTS) { cap[0] = true; return; }
        }
    }

    private static List<Line> cat2(List<Line> a, List<Line> b) { List<Line> o = new ArrayList<>(a); o.addAll(b); return o; }

    /** the first applicable clause rule, in priority order: member, relative, with, participle / money, coordination. */
    private static List<List<List<String>>> options(Lex lx, List<String> t, String[] tag) {
        List<List<List<String>>> o;
        if (!(o = member(lx, t)).isEmpty()) { tag[0] = "member"; return o; }
        if (!(o = memberOf(lx, t)).isEmpty()) { tag[0] = "member"; return o; }
        if (!(o = relative(lx, t)).isEmpty()) { tag[0] = "relative"; return o; }
        if (!(o = with(lx, t)).isEmpty()) { tag[0] = "with"; return o; }
        if (!(o = participle(lx, t)).isEmpty()) { tag[0] = "participle"; return o; }
        if (!(o = money(lx, t)).isEmpty()) { tag[0] = "money"; return o; }
        if (!(o = coord(lx, t)).isEmpty()) { tag[0] = "coordination"; return o; }
        if (!(o = hasAttr(lx, t)).isEmpty()) { tag[0] = "has-attribute"; return o; }
        if (!(o = isAState(lx, t)).isEmpty()) { tag[0] = "is-a-state"; return o; }
        return o;
    }

    private static int find(List<String> t, String w, int from) { for (int i = from; i < t.size(); i++) if (t.get(i).equalsIgnoreCase(w)) return i; return -1; }

    /** owner possessive "O 's Xs" ending at index e (exclusive) starting at s: the owner tokens and the relation plural. */
    private record Own(List<String> owner, String plural, String type, int end) {}

    private static Own ownerAt(Lex lx, List<String> t, int s) {
        int ap = -1;
        for (int i = s; i < Math.min(t.size(), s + 6); i++) if (t.get(i).equals("'s")) { ap = i; break; }
        if (ap < 0 || ap + 1 >= t.size()) return null;
        String[] r = lx.relAt(t, ap + 1);
        if (r == null || !r[2].equals("p") || r[1].contains(";")) return null;
        return new Own(sub(t, s, ap), Lex.lowJoin(t, ap + 1, ap + 1 + Integer.parseInt(r[0])), r[1], ap + 1 + Integer.parseInt(r[0]));
    }

    private static List<List<List<String>>> member(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        // X and Y are both <Xs> of <O>
        int both = find(t, "both", 0);
        if (both > 0 && both + 2 < t.size() && t.get(both - 1).equalsIgnoreCase("are")) {
            int and = find(t, "and", 0);
            String[] r = lx.relAt(t, both + 1);
            if (and > 0 && and < both - 1 && r != null && r[2].equals("p") && both + 1 + Integer.parseInt(r[0]) < t.size() && t.get(both + 1 + Integer.parseInt(r[0])).equalsIgnoreCase("of")) {
                List<String> owner = sub(t, both + 2 + Integer.parseInt(r[0]), t.size());
                List<String> x = sub(t, 0, and), y = sub(t, and + 1, both - 1);
                opts.add(List.of(cat(cat(owner, "has"), intro(x)), cat(cat(owner, "has"), intro(y))));
                return opts;
            }
        }
        for (int i = 0; i + 2 < t.size(); i++) {
            String w = t.get(i).toLowerCase();
            if ((w.equals("one") || w.equals("another")) && t.get(i + 1).equalsIgnoreCase("of")) {
                Own o = ownerAt(lx, t, i + 2);
                if (o == null) continue;
                String x = R.singular(o.plural()), tw = lx.word(o.type());
                boolean another = w.equals("another");
                // <A> is one of O's Xs  ->  O has <A>
                if (!another && i >= 2 && t.get(i - 1).equalsIgnoreCase("is") && (o.end() == t.size() || List.of("and", ",").contains(t.get(o.end()).toLowerCase()))) {
                    List<List<String>> o1 = new ArrayList<>();
                    o1.add(cat(cat(o.owner(), "has"), intro(sub(t, 0, i - 1))));
                    List<String> r = rest(sub(t, o.end(), t.size()));
                    if (!r.isEmpty()) o1.add(r);
                    opts.add(o1);
                    return opts;
                }
                // one of O's Xs is / has ... (clause start)
                boolean start = i == 0 || List.of("and", ",").contains(t.get(i - 1).toLowerCase());
                if (!another && start && o.end() < t.size() && List.of("is", "has").contains(t.get(o.end()).toLowerCase())) {
                    List<String> pre = sub(t, 0, i);
                    while (!pre.isEmpty() && List.of("and", ",").contains(pre.get(pre.size() - 1).toLowerCase())) pre.remove(pre.size() - 1);
                    List<String> intro = cat(cat(o.owner(), "has"), List.of(Lex.article(x), x));
                    List<String> pred = sub(t, o.end(), t.size());
                    List<List<String>> a1 = new ArrayList<>();
                    if (!pre.isEmpty()) a1.add(pre);
                    a1.add(intro);
                    a1.add(cat(List.of("the", tw), pred));
                    opts.add(a1);
                    if (t.get(o.end()).equalsIgnoreCase("is") && o.end() + 1 < t.size() && List.of("a", "an").contains(t.get(o.end() + 1).toLowerCase())) {
                        List<List<String>> a2 = new ArrayList<>();
                        if (!pre.isEmpty()) a2.add(pre);
                        a2.add(cat(cat(o.owner(), "has"), sub(t, o.end() + 1, t.size())));
                        opts.add(a2);
                    }
                    return opts;
                }
                // ... one of O's Xs ... (elsewhere) -> the X, after a line "O has an X";  another of O's Xs -> the other X, after "O has another X"
                List<String> repl = another ? List.of("the", "other", tw) : List.of("the", tw);
                List<String> line = cat(cat(sub(t, 0, i), repl), sub(t, o.end(), t.size()));
                List<String> intro = cat(cat(o.owner(), "has"), another ? List.of("another", x) : List.of(Lex.article(x), x));
                // the owner's own introduction in this line moves into the new line ("Some customer has a payment ... of one of its
                // invoices" -> "a customer has an invoice | the customer has a payment ... of the invoice")
                if (o.owner().size() == 2 && o.owner().get(0).equalsIgnoreCase("the")) {
                    String ow = o.owner().get(1).toLowerCase();
                    for (int k = 0; k + 1 < line.size(); k++) {
                        if (!List.of("a", "an").contains(line.get(k).toLowerCase()) || !line.get(k + 1).equalsIgnoreCase(ow)) continue;
                        if (k + 2 < line.size() && Lex.isLabel(line.get(k + 2))) continue;
                        List<String> l2 = new ArrayList<>(line);
                        l2.set(k, k == 0 ? "The" : "the");
                        List<String> i2 = cat(cat(List.of(Lex.article(ow), ow), "has"), sub(intro, o.owner().size() + 1, intro.size()));
                        opts.add(List.of(i2, l2));
                        return opts;
                    }
                }
                opts.add(List.of(intro, line));
                return opts;
            }
            // among O's Xs [there is] ...
            if (w.equals("among")) {
                Own o = ownerAt(lx, t, i + 1);
                if (o == null) continue;
                if (i == 0 && o.end() + 2 < t.size() && t.get(o.end()).equalsIgnoreCase("there") && t.get(o.end() + 1).equalsIgnoreCase("is")) {
                    opts.add(List.of(cat(cat(o.owner(), "has"), sub(t, o.end() + 2, t.size()))));
                    return opts;
                }
                opts.add(List.of(cat(sub(t, 0, i), sub(t, o.end(), t.size()))));
                return opts;
            }
        }
        return opts;
    }

    /** an owner noun phrase at s..e: "the T", "a T", "T L", or a name; returns its type (null for a name) or "" if not one. */
    private static String ownerType(Lex lx, List<String> np) {
        if (np.size() == 1 && lx.isName(np.get(0))) return null;
        int i = 0;
        if (!np.isEmpty() && List.of("the", "a", "an").contains(np.get(0).toLowerCase())) i = 1;
        String[] ty = i < np.size() ? lx.typeAt(np, i) : null;
        if (ty == null || !ty[2].equals("s")) return "";
        int end = i + Integer.parseInt(ty[0]);
        if (end < np.size() && Lex.isLabel(np.get(end))) end++;
        return end == np.size() ? ty[1] : "";
    }

    private static String pluralOf(Lex lx, String ownerType, String rel) {
        for (var e : lx.relPlural.entrySet()) if (e.getValue().containsKey(ownerType) && R.singular(e.getKey()).equals(rel)) return e.getKey();
        return null;
    }

    /**
     * "(at least|at most|exactly) N of O's Xs are S" -> "O has (..) N S Xs"; "none of O's Xs is S" -> "O has no S Xs";
     * "there is no S X of O" -> "O has no S Xs"; "a X of O" (X a relation of O's type) -> "O has a X" before the line, which then says "the X".
     */
    private static List<List<List<String>>> memberOf(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        for (int i = 0; i + 3 < t.size(); i++) {
            boolean start = i == 0 || List.of("and", ",").contains(t.get(i - 1).toLowerCase());
            String w = t.get(i).toLowerCase();
            // quantified membership with a state predicate
            if (start && (w.equals("none") || w.equals("at") || w.equals("exactly"))) {
                int of = w.equals("none") ? i + 1 : w.equals("at") ? i + 3 : i + 2;
                if (of >= t.size() || !t.get(of).equalsIgnoreCase("of")) continue;
                List<String> q = w.equals("none") ? List.of("no") : sub(t, i, of);
                if (!w.equals("none") && !q.get(q.size() - 1).matches("\\d+")) continue;
                Own o = ownerAt(lx, t, of + 1);
                if (o == null || o.end() + 1 >= t.size() || !List.of("is", "are").contains(t.get(o.end()).toLowerCase())) continue;
                List<String> states = sub(t, o.end() + 1, t.size());
                if (states.isEmpty() || !states.stream().allMatch(s -> lx.enumVals.containsKey(s.toLowerCase()))) continue;
                List<String> pre = sub(t, 0, i);
                while (!pre.isEmpty() && List.of("and", ",").contains(pre.get(pre.size() - 1).toLowerCase())) pre.remove(pre.size() - 1);
                List<List<String>> o1 = new ArrayList<>();
                if (!pre.isEmpty()) o1.add(pre);
                o1.add(cat(cat(cat(o.owner(), "has"), q), cat(states, List.of(o.plural().split(" ")))));
                opts.add(o1);
                return opts;
            }
            // there is no S X of O
            if (start && w.equals("there") && t.get(i + 1).equalsIgnoreCase("is") && t.get(i + 2).equalsIgnoreCase("no")) {
                int j = i + 3;
                List<String> states = new ArrayList<>();
                while (j < t.size() && lx.enumVals.containsKey(t.get(j).toLowerCase()) && !(j + 1 < t.size() && t.get(j + 1).equalsIgnoreCase("of"))) states.add(t.get(j++));
                if (j + 2 >= t.size() || !t.get(j + 1).equalsIgnoreCase("of")) continue;
                String rel = t.get(j).toLowerCase();
                List<String> owner = sub(t, j + 2, t.size());
                String ot = ownerType(lx, owner);
                if (ot == null || ot.isEmpty()) continue;
                String pl = pluralOf(lx, ot, rel);
                if (pl == null) continue;
                opts.add(List.of(cat(cat(cat(owner, "has"), List.of("no")), cat(states, List.of(pl.split(" "))))));
                return opts;
            }
            // a X of O
            if ((w.equals("a") || w.equals("an")) && t.get(i + 2).equalsIgnoreCase("of")) {
                String rel = t.get(i + 1).toLowerCase();
                // owner: the noun phrase after 'of' (up to 3 tokens)
                for (int e = Math.min(t.size(), i + 6); e > i + 3; e--) {
                    List<String> owner = sub(t, i + 3, e);
                    String ot = ownerType(lx, owner);
                    if (ot == null || ot.isEmpty()) continue;
                    Map<String, String> r = lx.rel.get(rel);
                    if (r == null || !r.containsKey(ot) || lx.props.get(ot).get(rel) != null && lx.props.get(ot).get(rel)[0].equals("ENTITY")) continue;
                    String target = lx.word(r.get(ot));
                    List<String> line = cat(cat(sub(t, 0, i), List.of(i == 0 ? "The" : "the", target)), sub(t, e, t.size()));
                    List<String> ownerRef = owner;
                    List<String> intro = cat(cat(ownerRef, "has"), List.of(Lex.article(rel), rel));
                    // an indefinite owner ("a payment of a customer") is introduced by the new line; later mentions say "the"
                    opts.add(List.of(intro, line));
                    return opts;
                }
            }
        }
        return opts;
    }

    /** a labelled reference without an article ("trip A") becomes an introduction ("a trip A"). */
    private static List<String> intro(List<String> np) {
        if (np.size() == 2 && Lex.isLabel(np.get(1)) && !List.of("a", "an", "the").contains(np.get(0).toLowerCase())) return List.of(Lex.article(np.get(0)), np.get(0).toLowerCase(), np.get(1));
        if (np.size() >= 2 && np.get(0).equalsIgnoreCase("the") && !np.contains("'s")) { List<String> o = new ArrayList<>(np); o.set(0, Lex.article(np.get(1))); return o; }
        return np;
    }

    private static List<List<List<String>>> relative(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        for (int w = 1; w < t.size(); w++) {
            String x = t.get(w).toLowerCase();
            if (x.equals("where")) {
                List<String> main = sub(t, 0, w), r = sub(t, w + 1, t.size());
                while (!main.isEmpty() && main.get(main.size() - 1).equals(",")) main.remove(main.size() - 1);
                if (r.isEmpty()) continue;
                opts.add(List.of(main, r));
                return opts;
            }
            if (!REL.contains(x)) continue;
            String prev = t.get(w - 1).toLowerCase();
            if (x.equals("that") && (prev.equals("and") || prev.equals(",") || prev.equals("is") || prev.equals("than"))) continue;
            List<Head> hs = attachHeads(lx, t, w);
            if (hs.isEmpty()) continue;
            for (Head h : hs) for (int e : ends(t, w)) {
                List<String> main = sub(t, 0, w), body = sub(t, w + 1, e), tail = sub(t, e, t.size());
                if (body.isEmpty()) continue;
                List<String> mod = x.equals("whose") ? cat(poss(h.ref()), body) : cat(h.ref(), body);
                withTail(opts, main, mod, tail, h.ref());
            }
            return opts;
        }
        return opts;
    }

    private static boolean quantified(List<String> t, int headAt) {
        for (int j = Math.max(0, headAt - 3); j < headAt; j++) {
            String x = t.get(j).toLowerCase();
            if (x.matches("\\d+") || x.equals("no") || x.equals("least") || x.equals("most") || x.equals("exactly")) return true;
        }
        return false;
    }

    private static List<List<List<String>>> with(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        int w = -1;
        for (int i = 1; i < t.size(); i++) if (t.get(i).equalsIgnoreCase("with")) { w = i; break; }
        if (w < 0) return opts;
        String low = Lex.lowJoin(t, 0, w);
        if (low.contains("number of") || low.contains("sum of") || low.matches(".*\\b(highest|lowest|average)\\b.*")) return opts;
        List<Head> hs = heads(lx, t, 0, w);
        if (hs.isEmpty()) return opts;
        Head last = hs.get(hs.size() - 1);
        boolean adjacent = last.at() + last.len() == w;
        // state filter: <X> with (a) <enum property> (of) <state>  ->  <state> <X>
        if (adjacent && last.type() != null) {
            int k = w + 1;
            if (k < t.size() && List.of("a", "an", "the").contains(t.get(k).toLowerCase())) k++;
            String[] p = lx.propAt(t, k);
            if (p != null && lx.hasProp(last.type(), p[1])) {
                int v = k + Integer.parseInt(p[0]);
                if (v < t.size() && t.get(v).equalsIgnoreCase("of")) v++;
                String[] kind = lx.props.get(last.type()).get(p[1]);
                if (v < t.size() && kind[0].equals("ENUM") && lx.m.enums.getOrDefault(kind[1], List.of()).contains(t.get(v).toLowerCase())) {
                    int hs0 = last.at();
                    List<String> pre = sub(t, 0, hs0);
                    if (!pre.isEmpty() && List.of("a", "an").contains(pre.get(pre.size() - 1).toLowerCase())) pre.set(pre.size() - 1, Lex.article(t.get(v)));
                    opts.add(List.of(cat(cat(cat(pre, t.get(v).toLowerCase()), sub(t, hs0, w)), sub(t, v + 1, t.size()))));
                }
            }
        }
        // count: S has [at least|at most|exactly] N Xs with F  ->  the number of Xs of S with F is [..] N;  S has no X(s) with F -> ... is 0
        if (adjacent && quantified(t, last.at())) {
            int has = -1;
            for (int i = 0; i < last.at(); i++) if (List.of("has", "have").contains(t.get(i).toLowerCase())) { has = i; break; }
            List<String> subj0 = sub(t, 0, Math.max(0, has));
            if (has > 0 && !containsVerbList(subj0) && !subj0.contains("and") && !subj0.contains(",")) {
                List<String> q = sub(t, has + 1, last.at());
                String plural = Lex.lowJoin(t, last.at(), last.at() + last.len());
                String[] rr = lx.relAt(t, last.at());
                if (rr != null && rr[2].equals("s")) plural = lx.relPlural.keySet().stream().filter(k2 -> R.singular(k2).equals(Lex.lowJoin(t, last.at(), last.at() + last.len()))).findFirst().orElse(plural);
                else if (lx.typeAt(t, last.at()) != null && lx.typeAt(t, last.at())[2].equals("s")) plural = lx.m.typePlurals.entrySet().stream().filter(en -> en.getValue().equals(last.type())).map(Map.Entry::getKey).findFirst().orElse(plural);
                boolean none = q.size() == 1 && q.get(0).equalsIgnoreCase("no");
                for (int e : ends(t, w)) {
                    List<String> f = sub(t, w + 1, e), tail = sub(t, e, t.size());
                    if (f.isEmpty()) continue;
                    List<String> line = new ArrayList<>(List.of("the", "number", "of"));
                    line.addAll(List.of(plural.split(" ")));
                    line.add("of");
                    line.addAll(sub(t, 0, has));
                    line.add("with");
                    line.addAll(f);
                    line.add("is");
                    line.addAll(none ? List.of("0") : q);
                    if (tail.isEmpty()) opts.add(List.of(line));
                    else { List<String> r = rest(tail); opts.add(List.of(line, r)); if (startsVerb(r)) opts.add(List.of(line, cat(subjectRef(lx, sub(t, 0, has)), r))); }
                }
                return opts;
            }
        }
        // attribute / relation on a head: <head> with a <p> <cmp> <v> -> head's p is <cmp> <v>;  with (a|no|N) <X> -> head has ...
        for (Head h : attachHeads(lx, t, w)) {
            if (h.type() == null) continue;
            for (int e : ends(t, w)) {
                List<String> main = sub(t, 0, w), f = sub(t, w + 1, e), tail = sub(t, e, t.size());
                if (f.isEmpty()) continue;
                List<String> mod = attr(lx, h, f);
                if (mod == null) continue;
                withTail(opts, main, mod, tail, h.ref());
            }
        }
        return opts;
    }

    /** "a total over $10,000" on head h -> "the invoice's total is over $10,000"; "an overdue invoice" -> "the customer has an overdue invoice". */
    private static List<String> attr(Lex lx, Head h, List<String> f) {
        int k = 0;
        boolean art = List.of("a", "an").contains(f.get(0).toLowerCase());
        if (art) k = 1;
        String[] p = lx.propAt(f, k);
        if (p != null && lx.hasProp(h.type(), p[1]) && !lx.props.get(h.type()).get(p[1])[0].equals("LIST")) {
            List<String> r = sub(f, k + Integer.parseInt(p[0]), f.size());
            if (r.isEmpty()) return null;
            if (r.get(0).equalsIgnoreCase("of")) r.set(0, "is");
            else if (!startsVerb(r)) r.add(0, "is");
            return cat(cat(poss(h.ref()), List.of(p[1].split(" "))), r);
        }
        return cat(cat(h.ref(), "has"), f);
    }

    private static List<String> subjectRef(Lex lx, List<String> subj) {
        List<Head> hs = heads(lx, subj, 0, subj.size());
        if (hs.isEmpty()) return subj;
        return hs.get(0).ref();
    }

    private static List<List<List<String>>> participle(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        for (int w = 1; w < t.size(); w++) {
            String x = t.get(w).toLowerCase();
            boolean possess = POSSESS.contains(x) && w + 1 < t.size() && List.of("to", "by").contains(t.get(w + 1).toLowerCase());
            boolean named = x.equals("named") || x.equals("called");
            boolean part = x.endsWith("ed") || x.equals("due");
            if (!possess && !named && !part) continue;
            List<Head> hs = heads(lx, t, 0, w);
            if (hs.isEmpty()) continue;
            Head h = hs.get(hs.size() - 1);
            if (h.at() + h.len() != w || h.type() == null) continue;
            if (quantifiedHead(lx, t, h)) {
                // counted head: the participle becomes the count's filter in place ("orders dated within the last 30 days" -> "orders in the last 30 days", "items priced over $X" -> "items with price over $X")
                if (possess || named) continue;
                String prop = partProp(lx, h.type(), x);
                if (prop == null) continue;
                List<String> r = sub(t, w + 1, t.size());
                String kind = lx.props.get(h.type()).get(prop)[0];
                List<String> nt = sub(t, 0, w);
                if (kind.equals("DATE") && r.size() >= 3 && List.of("within", "in").contains(r.get(0).toLowerCase()) && r.get(1).equalsIgnoreCase("the") && r.get(2).equalsIgnoreCase("last")) nt.addAll(cat(List.of("in"), sub(r, 1, r.size())));
                else if (!kind.equals("DATE")) { nt.add("with"); nt.addAll(List.of(prop.split(" "))); nt.addAll(r); }
                else continue;
                opts.add(List.of(nt));
                return opts;
            }
            if (named) {
                if (!lx.hasProp(h.type(), "name") || w + 1 >= t.size()) continue;
                String nm = t.get(w + 1);
                if (!(nm.startsWith("\"") || Character.isUpperCase(nm.charAt(0)))) continue;
                List<String> main = cat(sub(t, 0, w), sub(t, w + 2, t.size()));
                opts.add(List.of(main, cat(poss(h.ref()), List.of("name", "is", nm.startsWith("\"") ? nm : "\"" + nm + "\""))));
                return opts;
            }
            for (int e : ends(t, w)) {
                List<String> main = sub(t, 0, w), tail = sub(t, e, t.size());
                List<String> mod;
                if (possess) {
                    // "an order placed by a suspended customer" -> "a suspended customer has an order" before the main clause, whose "an order" becomes "the order"
                    List<String> np = sub(t, w + 2, e);
                    if (np.isEmpty()) continue;
                    int det = h.at() - 1;
                    while (det >= 0 && lx.enumVals.containsKey(main.get(det).toLowerCase())) det--;
                    if (det < 0 || !List.of("a", "an", "some").contains(main.get(det).toLowerCase())) continue;
                    List<String> headWords = sub(t, det + 1, h.at() + h.len());
                    List<String> intro = cat(cat(np, "has"), cat(List.of(Lex.article(headWords.get(0))), headWords));
                    List<String> m2 = cat(cat(sub(main, 0, det), "the"), sub(main, h.at(), main.size()));
                    List<List<String>> o = new ArrayList<>();
                    o.add(intro);
                    String ml = Lex.lowJoin(m2, 0, m2.size());
                    if (!ml.matches("^there is the [a-z ]+$")) o.add(cat(m2, tail.isEmpty() ? List.of() : tail));
                    else if (!tail.isEmpty()) o.add(rest(tail));
                    opts.add(o);
                    continue;
                } else {
                    String stem = x.equals("due") ? "due" : x.endsWith("ied") ? x.substring(0, x.length() - 3) + "y" : x.substring(0, x.length() - 1);
                    String stem2 = x.equals("due") ? "due" : x.substring(0, x.length() - 2);
                    String prop = null;
                    for (String pp : lx.props.get(h.type()).keySet()) {
                        String first = pp.split(" ")[0];
                        if (first.equals(stem) || first.equals(stem2)) { if (prop != null) { prop = null; break; } prop = pp; }
                    }
                    if (prop == null) continue;
                    List<String> r = sub(t, w + 1, e);
                    if (r.isEmpty()) continue;
                    if (!startsVerb(r)) r.add(0, "is");
                    mod = cat(cat(poss(h.ref()), List.of(prop.split(" "))), r);
                }
                withTail(opts, main, mod, tail, h.ref());
            }
            if (!opts.isEmpty()) return opts;
        }
        return opts;
    }

    /** the one property of the type whose first word is the participle's stem (priced -> price, dated -> date, aged -> age, due -> due date). */
    private static String partProp(Lex lx, String type, String x) {
        String stem = x.equals("due") ? "due" : x.endsWith("ied") ? x.substring(0, x.length() - 3) + "y" : x.substring(0, x.length() - 1);
        String stem2 = x.equals("due") ? "due" : x.substring(0, x.length() - 2);
        String prop = null;
        for (String pp : lx.props.get(type).keySet()) {
            String first = pp.split(" ")[0];
            if (first.equals(stem) || first.equals(stem2)) { if (prop != null) return null; prop = pp; }
        }
        return prop;
    }

    private static boolean money(String x) { return x.matches("^\\$\\d.*"); }

    /** "an invoice of $1,000", "an order over $1,000", "the order is for more than $1,000": the head's only money property. */
    private static List<List<List<String>>> money(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        for (int w = 1; w < t.size(); w++) {
            String x = t.get(w).toLowerCase();
            // is for [cmp] $v (subject's only money property)
            if (x.equals("for") && t.get(w - 1).equalsIgnoreCase("is")) {
                int v = w + 1;
                while (v < t.size() && !money(t.get(v)) && v < w + 4) v++;
                if (v >= t.size() || !money(t.get(v))) continue;
                List<Head> hs = heads(lx, t, 0, w - 1);
                if (hs.isEmpty() || hs.get(0).type() == null) continue;
                List<String> mp = lx.moneyProps(hs.get(0).type());
                if (mp.size() != 1) continue;
                List<String> line = cat(cat(sub(t, 0, hs.get(0).at() + hs.get(0).len()), "'s"), List.of(mp.get(0).split(" ")));
                line.add("is");
                line.addAll(sub(t, w + 1, t.size()));
                opts.add(List.of(line));
                return opts;
            }
            boolean of = x.equals("of");
            boolean cmp = List.of("over", "under", "above", "below").contains(x) || (x.equals("more") || x.equals("less")) && w + 1 < t.size() && t.get(w + 1).equalsIgnoreCase("than");
            if (!of && !cmp) continue;
            int v = w + (of ? 1 : 0);
            int stop = Math.min(t.size(), w + 4);
            int mv = -1;
            for (int j = v; j < stop; j++) if (money(t.get(j))) { mv = j; break; }
            if (mv < 0) continue;
            List<Head> hs = heads(lx, t, 0, w);
            if (hs.isEmpty()) continue;
            Head h = hs.get(hs.size() - 1);
            if (h.at() + h.len() != w || h.type() == null) continue;
            if (h.at() > 0 && t.get(h.at() - 1).equals("'s")) continue;
            List<String> mp = lx.moneyProps(h.type());
            if (mp.size() != 1) continue;
            if (quantifiedHead(lx, t, h)) {
                // counted head: "no order over $200" -> "no orders with amount over $200" (the count's filter), in place
                if (of) continue;
                List<String> nt = sub(t, 0, w);
                String[] ty = lx.typeAt(t, h.at());
                if (ty != null && ty[2].equals("s")) {
                    String pl = lx.m.typePlurals.entrySet().stream().filter(en -> en.getValue().equals(h.type())).map(Map.Entry::getKey).findFirst().orElse(null);
                    if (pl == null) continue;
                    nt = cat(sub(t, 0, h.at()), List.of(pl.split(" ")));
                }
                nt.add("with");
                nt.addAll(List.of(mp.get(0).split(" ")));
                nt.addAll(sub(t, w, t.size()));
                opts.add(List.of(nt));
                return opts;
            }
            List<String> main = sub(t, 0, w), tail = sub(t, mv + 1, t.size());
            List<String> mod = cat(cat(poss(h.ref()), List.of(mp.get(0).split(" "))), "is");
            mod.addAll(sub(t, of ? w + 1 : w, mv + 1));
            List<List<String>> o = new ArrayList<>();
            o.add(cat(main, tail));
            o.add(mod);
            opts.add(o);
            return opts;
        }
        return opts;
    }

    @SuppressWarnings("unused")
    private static List<List<List<String>>> coordOld(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        boolean between = false, q = false;
        int start = 0;
        if (!t.isEmpty() && t.get(0).equalsIgnoreCase("both")) start = 1;
        for (int w = 1; w < t.size(); w++) {
            String x = t.get(w).toLowerCase();
            if (x.equals("between")) between = true;
            if (!(x.equals("and") || x.equals(",") || x.equals("while"))) continue;
            if (x.equals("and") && between) { between = false; continue; }
            int r0 = w + 1;
            if (x.equals(",") && r0 < t.size() && List.of("and", "while").contains(t.get(r0).toLowerCase())) r0++;
            List<String> left = sub(t, start, w), right = sub(t, r0, t.size());
            if (left.isEmpty() || right.isEmpty()) continue;
            // "X and Y have the same / different P", "are the same", "share": not a coordination of clauses
            String after = Lex.lowJoin(t, r0, t.size());
            if (x.equals("and") && after.matches("^(?:\\S+\\s){0,3}?(?:have|has|are|is) (?:the same|different|both the same|not the same)\\b.*")) continue;
            if (x.equals("and") && after.matches("^(?:\\S+\\s){0,3}?(?:share|work for the same|work for different)\\b.*")) continue;
            // distributive: [both] NP1 and NP2 VP  ->  NP1 VP' | NP2 VP'
            if (x.equals("and") && !containsVerbList(left)) {
                int v = -1;
                for (int j = r0; j < t.size(); j++) if (Lex.VERBS.contains(t.get(j).toLowerCase())) { v = j; break; }
                if (v > r0) {
                    List<String> np2 = sub(t, r0, v), vp = sub(t, v, t.size());
                    List<String> vp1 = new ArrayList<>(vp);
                    if (vp1.get(0).equalsIgnoreCase("are")) vp1.set(0, "is");
                    if (vp1.get(0).equalsIgnoreCase("have")) vp1.set(0, "has");
                    vp1.removeIf(s -> s.equalsIgnoreCase("both"));
                    opts.add(List.of(cat(left, vp1), cat(np2, vp1)));
                    return opts;
                }
                continue;
            }
            // independent clauses
            opts.add(List.of(sub(t, 0, w), right));
            // elided subject (VP coordination): "A customer is active and has no ..."
            List<String> l0 = sub(t, 0, w);
            int verb = -1;
            for (int j = 0; j < l0.size(); j++) if (Lex.VERBS.contains(l0.get(j).toLowerCase())) { verb = j; break; }
            if (verb > 0) {
                List<String> subj = sub(l0, 0, verb);
                if (subj.size() >= 2 && subj.get(0).equalsIgnoreCase("there")) subj = sub(l0, verb + 1, l0.size());
                List<String> sref = subjectRef(lx, subj);
                if (startsVerb(right)) opts.add(List.of(l0, cat(sref, right)));
                else if (!containsVerbList(right)) opts.add(List.of(l0, cat(cat(sref, l0.get(verb)), right)));
            }
            return opts;
        }
        return opts;
    }

    private static boolean containsVerbList(List<String> t) { for (String w : t) if (Lex.VERBS.contains(w.toLowerCase())) return true; return false; }

    private static List<String> lowerFirst(List<String> t) {
        List<String> o = new ArrayList<>(t);
        if (!o.isEmpty() && List.of("the", "a", "an").contains(o.get(0).toLowerCase())) o.set(0, o.get(0).toLowerCase());
        return o;
    }

    /** "a pet is a dog" -> "a pet's kind is dog": the state word belongs to exactly one property of the subject's type. */
    private static List<List<List<String>>> isAState(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        int is = find(t, "is", 0);
        if (is <= 0 || is + 3 != t.size() || !List.of("a", "an").contains(t.get(is + 1).toLowerCase())) return opts;
        List<String> subj = sub(t, 0, is);
        List<Head> hs = heads(lx, subj, 0, subj.size());
        if (hs.isEmpty()) return opts;
        Head h = hs.get(hs.size() - 1);
        if (h.type() == null || h.at() + h.len() != subj.size()) return opts;
        String v = t.get(is + 2).toLowerCase();
        String prop = null;
        for (String o : lx.enumVals.getOrDefault(v, List.of())) {
            if (!o.startsWith(h.type() + ".")) continue;
            if (prop != null) return opts;
            prop = o.substring(o.indexOf('.') + 1);
        }
        if (prop == null) return opts;
        opts.add(List.of(cat(cat(cat(subj, "'s"), List.of(prop.split(" "))), List.of("is", v))));
        return opts;
    }

    private static int firstVerb(List<String> t) { for (int j = 0; j < t.size(); j++) if (Lex.VERBS.contains(t.get(j).toLowerCase())) return j; return -1; }

    /**
     * Coordination: the line is cut at every top-level 'and' / ',' / 'while' (not inside 'between ... and', not before
     * "have the same / different ..."). A conjunct with its own subject and verb is a clause; one that starts with a verb gets
     * the subject of the last full clause (ellipsis); one without a verb gets that clause's subject and verb (gapping:
     * "has black hair and green eyes"). A line that starts with two or more subjects and one verb phrase is distributive
     * ("Owen and Ruth are both active", "both Ben and Leo have green eyes"). One option per line, the checker tests it.
     */
    private static List<List<List<String>>> coord(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        List<Integer> cuts = new ArrayList<>();
        boolean between = false;
        for (int w = 1; w < t.size(); w++) {
            String x = t.get(w).toLowerCase();
            if (x.equals("between")) between = true;
            if (!(x.equals("and") || x.equals(",") || x.equals("while"))) continue;
            if (x.equals("and") && between) { between = false; continue; }
            String after = Lex.lowJoin(t, w + 1, t.size());
            if (x.equals("and") && after.matches("^(?:\\S+\\s){0,3}?(?:have|has|are|is) (?:the same|different|both the same|not the same)\\b.*")) continue;
            if (x.equals("and") && after.matches("^(?:\\S+\\s){0,3}?(?:share|work for the same|work for different)\\b.*")) continue;
            cuts.add(w);
        }
        if (cuts.isEmpty()) return opts;
        List<List<String>> segs = new ArrayList<>();
        int last = 0;
        for (int c : cuts) { segs.add(sub(t, last, c)); last = c + 1; }
        segs.add(sub(t, last, t.size()));
        List<List<String>> clean = new ArrayList<>();
        for (List<String> s : segs) { List<String> r = rest(s); if (!r.isEmpty()) clean.add(r); }
        if (clean.size() < 2) return opts;
        // distributive subjects: leading conjuncts without a verb, then one with a verb phrase
        int fv = firstVerb(clean.get(0));
        if (fv < 0) {
            int k = 0;
            while (k < clean.size() && firstVerb(clean.get(k)) < 0) k++;
            if (k >= clean.size()) return opts;
            List<String> lastSeg = clean.get(k);
            int v = firstVerb(lastSeg);
            if (v <= 0) return opts;
            List<String> vp = new ArrayList<>(sub(lastSeg, v, lastSeg.size()));
            if (vp.get(0).equalsIgnoreCase("are")) vp.set(0, "is");
            if (vp.get(0).equalsIgnoreCase("have")) vp.set(0, "has");
            vp.removeIf(s -> s.equalsIgnoreCase("both"));
            List<List<String>> o = new ArrayList<>();
            for (int i = 0; i < k; i++) { List<String> np = new ArrayList<>(clean.get(i)); np.removeIf(s -> s.equalsIgnoreCase("both")); o.add(cat(np, vp)); }
            List<String> np = new ArrayList<>(sub(lastSeg, 0, v));
            np.removeIf(s -> s.equalsIgnoreCase("both"));
            o.add(cat(np, vp));
            for (int i = k + 1; i < clean.size(); i++) o.add(clean.get(i));
            opts.add(o);
            return opts;
        }
        List<List<String>> o = new ArrayList<>();
        List<String> full = clean.get(0);
        o.add(full);
        for (int i = 1; i < clean.size(); i++) {
            List<String> s = clean.get(i);
            int v = firstVerb(full);
            List<String> subj = sub(full, 0, v);
            if (subj.size() >= 2 && subj.get(0).equalsIgnoreCase("there")) subj = sub(full, v + 1, full.size());
            List<String> sref = subjectRef(lx, subj);
            if (startsVerb(s)) o.add(cat(sref, s));
            else if (firstVerb(s) < 0) o.add(cat(cat(sref, full.get(v)), s));
            else { o.add(s); full = s; }
        }
        opts.add(o);
        return opts;
    }

    /** "the customer has a balance over the customer's credit limit" -> "the customer's balance is over ...": has + a non-list property of the subject + a comparison or value. */
    private static List<List<List<String>>> hasAttr(Lex lx, List<String> t) {
        List<List<List<String>>> opts = new ArrayList<>();
        int has = find(t, "has", 0);
        if (has <= 0 || has + 2 >= t.size()) return opts;
        int k = has + 1;
        int pAt = List.of("a", "an").contains(t.get(k).toLowerCase()) ? k + 1 : k;
        String[] p = lx.propAt(t, pAt);
        if (p == null) return opts;
        List<String> subj = sub(t, 0, has);
        if (containsVerbList(subj) || subj.contains("and") || subj.contains(",")) return opts;
        List<Head> hs = heads(lx, t, 0, has);
        if (hs.isEmpty()) return opts;
        boolean ofForm = Lex.lowJoin(subj, 0, subj.size()).matches(".*\\bof\\b.*");
        // the subject's head: the last noun before 'has' ("Fido's owner has ..."), or for an of-phrase the first ("the most recent payment of a customer has ...")
        Head h = ofForm ? hs.get(0) : hs.get(hs.size() - 1);
        if (!ofForm && h.at() + h.len() != has) return opts;
        if (h.type() == null) {
            boolean any = false;
            for (String ty : lx.m.naming.keySet()) if (lx.hasProp(ty, p[1]) && !lx.props.get(ty).get(p[1])[0].equals("LIST")) any = true;
            if (!any) return opts;
        } else if (!lx.hasProp(h.type(), p[1]) || lx.props.get(h.type()).get(p[1])[0].equals("LIST")) return opts;
        List<String> r = sub(t, pAt + Integer.parseInt(p[0]), t.size());
        if (r.isEmpty()) return opts;
        if (r.size() > 2 && List.of("that", "which").contains(r.get(0).toLowerCase()) && r.get(1).equalsIgnoreCase("is")) r = sub(r, 1, r.size());
        else if (r.get(0).equalsIgnoreCase("of")) r.set(0, "is");
        else if (!startsVerb(r)) r.add(0, "is");
        List<String> pw = List.of(p[1].split(" "));
        if (ofForm) opts.add(List.of(cat(cat(cat(List.of("the"), pw), cat(List.of("of"), lowerFirst(subj))), r)));
        else opts.add(List.of(cat(cat(cat(subj, "'s"), pw), r)));
        return opts;
    }
}
