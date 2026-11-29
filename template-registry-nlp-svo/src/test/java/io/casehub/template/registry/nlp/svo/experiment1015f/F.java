package io.casehub.template.registry.nlp.svo.experiment1015f;

import io.casehub.template.registry.nlp.svo.experiment1015f.E.Mv;
import io.casehub.template.registry.nlp.svo.experiment1015f.E.Prop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 6): one outline item may hold several sentences and several and/comma segments, proper
 * names and pronouns. The item is expanded into flat canonical lines and the round 5 layer is asked again; this class never
 * matches a clause. Two resolvers share the generator: FIXED (item-subject / number-driven discourse rules pick one candidate
 * or reject) and GT (generate every candidate reading, test each with the checker, accept iff exactly one distinct tree).
 * GTX is GT with things of earlier lines of the rule as pronoun candidates too.
 */
final class F {

    enum Policy { FIXED, GT, GTX }

    enum Q { NONE, BOTH, ALL, EACH }

    static final int CAP = 400;
    static final Set<String> FUNCTION = new HashSet<>(List.of(("the a an there he she it they his her its their them him both each all of no not is are has have had does do and or but if unless either neither nor "
            + "except as well at least most exactly over under more less than between in on with within for to same different another other every this that these those when then please one two three four five six "
            + "seven eight nine ten second seconds minute minutes hour hours day days week weeks month months year years old ago before after last next equals exceeds becomes drops rises occurs number sum highest "
            + "lowest average recent earliest times was were be been").split(" ")));
    static final Map<String, Integer> NUMWORD = Map.of("one", 1, "two", 2, "three", 3, "four", 4, "five", 5, "six", 6, "seven", 7, "eight", 8, "nine", 9, "ten", 10);
    static final Set<String> VERBS = Set.of("is", "are", "has", "have", "does", "do", "was", "were", "had");
    static final Set<String> FORBIDDEN = Set.of("or", "but", "unless", "if", "nor", "either", "neither", "except");
    private static final Pattern ITEM = Pattern.compile("^(\\s*)- (.*)$");
    private static final Pattern HEADED = Pattern.compile("^(not:|\\d+ or more times:|\\d+ to \\d+ times:|exactly \\d+ times:|optionally:|no .* within ).*");

    record Line(String text, String type) {}

    record Pron(int len, boolean plural, boolean poss, Q q, String cls) {}

    record Seg(List<String> low, List<String> raw, int sent) {}

    record Intro(String type, List<String> mods, String noun, Set<String> nouns) {}

    record Item(int line, String body, String kind, List<String> flat, List<String> canon, String diag, int generated, int checked, int distinct, List<String> readings) {}

    record Res(String status, String tree, String diags, List<Item> items, String expanded) {
        boolean accepted() { return status.equals("ACCEPTED"); }
    }

    static final class Thing {
        String canon, type, name;
        final Set<String> nouns = new LinkedHashSet<>();
        boolean subject, related, external;
        String pclass;
        int owner = -1;
        Thing copy() {
            Thing t = new Thing();
            t.canon = canon; t.type = type; t.name = name; t.nouns.addAll(nouns); t.subject = subject; t.related = related; t.external = external; t.pclass = pclass; t.owner = owner;
            return t;
        }
        String display() { return name != null ? name : canon; }
    }

    static final class St {
        List<Thing> things = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        Set<String> labels = new TreeSet<>();
        List<Integer> lastHas = List.of(), lastAnts = List.of(), pending = new ArrayList<>();
        Q lastQ = Q.NONE, lastHasQ = Q.NONE;
        int lastSent = -1, curSent;
        List<String> desc = new ArrayList<>();
        String phantom;
        St copy() {
            St s = new St();
            for (Thing t : things) s.things.add(t.copy());
            s.lines = new ArrayList<>(lines); s.labels = new TreeSet<>(labels); s.lastHas = lastHas; s.lastAnts = lastAnts; s.pending = new ArrayList<>(pending);
            s.lastQ = lastQ; s.lastHasQ = lastHasQ; s.lastSent = lastSent; s.curSent = curSent; s.desc = new ArrayList<>(desc); s.phantom = phantom;
            return s;
        }
        String alloc(char pref) {
            char c = Character.toUpperCase(pref);
            if (c < 'A' || c > 'Z') c = 'A';
            for (int k = 0; k < 26; k++) {
                if (labels.add(String.valueOf(c))) return String.valueOf(c);
                c = c == 'Z' ? 'A' : (char) (c + 1);
            }
            throw new IllegalStateException("no free label");
        }
    }

    final Mv m;
    final Policy policy;
    final Set<String> vocab = new HashSet<>();
    final Map<String, List<String[]>> valueProps = new HashMap<>();
    final List<List<String>> andPhrases = new ArrayList<>();
    // per rule
    private Map<String, Thing> ruleNames = new LinkedHashMap<>();
    private Set<String> ruleLabels = new TreeSet<>();
    // per item
    private Set<String> fails, notes;
    long checks, generatedTotal;

    F(Mv m, Policy policy) {
        this.m = m;
        this.policy = policy;
        List<String> phrases = new ArrayList<>(m.typeWords.keySet());
        phrases.addAll(m.typePlurals.keySet());
        for (var e : m.props.entrySet()) for (Prop p : e.getValue().values()) {
            phrases.add(p.phrase());
            if (p.kind().equals("ENUM")) for (String v : m.enums.get(p.cls())) { phrases.add(v); valueProps.computeIfAbsent(v, k -> new ArrayList<>()).add(new String[] {e.getKey(), p.phrase()}); }
        }
        for (String ph : phrases) {
            List<String> ws = List.of(ph.split(" "));
            if (ws.contains("and")) andPhrases.add(ws);
            for (String w : ws) { vocab.add(w); vocab.add(E.singular(w)); vocab.add((String) E.call(E.cls("D"), null, "plural", w)); }
        }
    }

    // ---------------------------------------------------------------- small helpers

    private boolean known(String w) { return vocab.contains(w) || FUNCTION.contains(w) || w.matches("[$\\d\"#,.;'].*"); }

    private static String txt(List<String> t) {
        StringBuilder sb = new StringBuilder();
        for (String x : t) {
            if (x.equals("'s")) { sb.append(x); continue; }
            if (sb.length() > 0) sb.append(' ');
            sb.append(x.startsWith("#") ? x.substring(1) : x);
        }
        return sb.toString();
    }

    private static String art(String next) { return next.matches("^[aeiou].*") ? "an" : "a"; }

    private void fail(String s) { fails.add(s); }

    private boolean propWord(String type, String w) {
        if (type == null) return false;
        for (Prop p : m.props.get(type).values()) if (List.of(p.phrase().split(" ")).contains(w)) return true;
        return false;
    }

    private String valueOf(String type, String tok) {
        for (Prop p : m.props.get(type).values()) if (p.kind().equals("ENUM") && m.enums.get(p.cls()).contains(tok)) return p.phrase();
        return null;
    }

    private String pluralWord(String type) {
        for (var e : m.typePlurals.entrySet()) if (e.getValue().equals(type)) return e.getKey();
        return m.word.get(type) + "s";
    }

    private static String num(String tok) { return tok.matches("\\d+") ? tok : NUMWORD.containsKey(tok) ? String.valueOf(NUMWORD.get(tok)) : null; }

    static int lev(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            prev = cur;
        }
        return prev[b.length()];
    }

    // ---------------------------------------------------------------- tokens, sentences, segments

    /** {lower tokens of the round 4 tokeniser (aliases applied), the same tokens with the case of the source}. */
    private List<List<String>> toks(String body) {
        List<String> low = new ArrayList<>(), raw = new ArrayList<>();
        String lb = body.toLowerCase();
        int cur = 0;
        for (String t : E.tokens(body)) {
            String key = (t.startsWith("#") ? t.substring(1) : t).toLowerCase();
            int idx = lb.indexOf(key, cur);
            String r = t;
            if (idx >= 0) { r = body.substring(idx, idx + key.length()); cur = idx + key.length(); }
            low.add(m.alias.getOrDefault(t, t));
            raw.add(r);
        }
        return List.of(low, raw);
    }

    private boolean inPhrase(List<String> low, int i) {
        for (List<String> p : andPhrases) for (int j = 0; j < p.size(); j++) {
            if (!p.get(j).equals("and")) continue;
            int s = i - j;
            if (s >= 0 && s + p.size() <= low.size() && low.subList(s, s + p.size()).equals(p)) return true;
        }
        return false;
    }

    private List<Seg> segments(List<String> low, List<String> raw, Set<Integer> masked) {
        List<Seg> out = new ArrayList<>();
        int sent = 0, start = 0;
        for (int i = 0; i <= low.size(); i++) {
            String w = i < low.size() ? low.get(i) : ".";
            boolean stop = w.equals(".") || w.equals(";");
            if (!stop && !w.equals(",") && !(w.equals("and") && !masked.contains(i))) continue;
            if (i > start) out.add(new Seg(new ArrayList<>(low.subList(start, i)), new ArrayList<>(raw.subList(start, i)), sent));
            start = i + 1;
            if (stop) sent++;
        }
        // 'have brown' + 'black hair' -> one segment with coordinated values sharing the noun
        for (int i = 0; i + 1 < out.size(); i++) {
            Seg a = out.get(i), b = out.get(i + 1);
            int n = a.low().size();
            if (a.sent() != b.sent() || n < 2 || b.low().size() < 2) continue;
            if (!Set.of("has", "have").contains(a.low().get(n - 2)) || !valueProps.containsKey(a.low().get(n - 1)) || !valueProps.containsKey(b.low().get(0))) continue;
            if (b.low().stream().anyMatch(VERBS::contains)) continue;
            List<String> l = new ArrayList<>(a.low().subList(0, n - 1)), r = new ArrayList<>(a.raw().subList(0, n - 1));
            l.add(a.low().get(n - 1) + "|" + b.low().get(0)); r.add(a.raw().get(n - 1) + "|" + b.raw().get(0));
            l.addAll(b.low().subList(1, b.low().size())); r.addAll(b.raw().subList(1, b.raw().size()));
            out.set(i, new Seg(l, r, a.sent()));
            out.remove(i + 1);
        }
        return out;
    }

    // ---------------------------------------------------------------- the generator

    private static Pron pron(List<String> t) {
        String a = t.get(0), b = t.size() > 1 ? t.get(1) : "", c = t.size() > 2 ? t.get(2) : "";
        switch (a) {
            case "he": case "she": case "it": return new Pron(1, false, false, Q.NONE, a);
            case "his": return new Pron(1, false, true, Q.NONE, "he");
            case "her": return new Pron(1, false, true, Q.NONE, "she");
            case "its": return new Pron(1, false, true, Q.NONE, "it");
            case "they": return b.equals("both") ? new Pron(2, true, false, Q.BOTH, null) : b.equals("all") ? new Pron(2, true, false, Q.ALL, null) : b.equals("each") ? new Pron(2, true, false, Q.EACH, null) : new Pron(1, true, false, Q.NONE, null);
            case "their": return new Pron(1, true, true, Q.NONE, null);
            case "both": return b.equals("of") && c.equals("them") ? new Pron(3, true, false, Q.BOTH, null) : new Pron(1, true, false, Q.BOTH, null);
            case "all": return b.equals("of") && c.equals("them") ? new Pron(3, true, false, Q.ALL, null) : null;
            case "each": return b.equals("of") && c.equals("them") ? new Pron(3, true, false, Q.EACH, null) : VERBS.contains(b) ? new Pron(1, true, false, Q.EACH, null) : null;
            default: return null;
        }
    }

    private String names(St s, List<Integer> idx) {
        List<String> o = new ArrayList<>();
        for (int i : idx) o.add(s.things.get(i).display());
        return String.join(", ", o);
    }

    private String relatedHint(St s) {
        List<String> o = new ArrayList<>();
        for (Thing t : s.things) if (t.related) for (String n : t.nouns) o.add("'the " + n + "'");
        return o.isEmpty() ? "" : "; to refer to a thing introduced in the item write " + String.join(" / ", new LinkedHashSet<>(o));
    }

    private List<List<Integer>> antecedents(St s, Pron p, String word) {
        List<List<Integer>> out = new ArrayList<>();
        if (policy == Policy.FIXED) {
            List<Integer> subs = new ArrayList<>();
            for (int i = 0; i < s.things.size(); i++) if (s.things.get(i).subject) subs.add(i);
            if (!p.plural()) {
                if (subs.size() == 1) out.add(subs);
                else fail("'" + word + "' is singular and means the item's subject, but the item has " + subs.size() + " subject(s) so far" + (subs.isEmpty() ? "" : " (" + names(s, subs) + ")") + ": use the name" + relatedHint(s));
            } else if (subs.size() < 2) fail("'" + word + "' is plural and needs two or more subjects in the item; there " + (subs.size() == 1 ? "is 1 (" + names(s, subs) + ")" : "are none"));
            else if (p.q() == Q.BOTH && subs.size() != 2) fail("'both' needs exactly two subjects; the item has " + subs.size() + " (" + names(s, subs) + ")");
            else out.add(subs);
            return out;
        }
        List<Integer> cand = new ArrayList<>();
        for (int i = 0; i < s.things.size() && cand.size() < 6; i++) if (policy == Policy.GTX || !s.things.get(i).external) cand.add(i);
        if (!p.plural()) { for (int i : cand) out.add(List.of(i)); }
        else for (int mask = 1; mask < (1 << cand.size()); mask++) {
            if (Integer.bitCount(mask) < 2 || p.q() == Q.BOTH && Integer.bitCount(mask) != 2) continue;
            List<Integer> set = new ArrayList<>();
            for (int k = 0; k < cand.size(); k++) if ((mask & (1 << k)) != 0) set.add(cand.get(k));
            out.add(set);
        }
        if (out.isEmpty()) fail("nothing in scope for '" + word + "'");
        return out;
    }

    private boolean isName(Seg g, int i) {
        String raw = g.raw().get(i), low = g.low().get(i);
        if (known(low) || raw.length() < 2 || !Character.isUpperCase(raw.charAt(0)) || !raw.matches("[A-Za-z]+")) return false;
        if (!raw.matches("[A-Z][a-z]+")) notes.add("'" + raw + "' looks like a name with unusual capitals. A name is exact text and cannot be checked against the lexicon, so only the form 'Mark' is read as a name; write it that way, or state it explicitly: <type> A's <naming property> is \"" + raw + "\"");
        return true;
    }

    private List<St> nameStates(St s, String name) {
        List<St> out = new ArrayList<>();
        for (Thing t : s.things) if (name.equals(t.name)) { out.add(s.copy()); return out; }
        Thing known = ruleNames.get(name);
        if (known != null) { St st = s.copy(); Thing k = known.copy(); k.subject = false; k.pclass = null; st.things.add(k); out.add(st); return out; }
        if (m.naming.isEmpty()) fail("'" + name + "' looks like a name, but no type of the model declares a naming property");
        for (var e : m.naming.entrySet()) {
            St st = s.copy();
            String w = m.word.get(e.getKey()), l = st.alloc(name.charAt(0));
            Thing t = new Thing();
            t.canon = w + " " + l; t.type = e.getKey(); t.name = name; t.nouns.add(w);
            st.things.add(t);
            st.lines.add(new Line("there is " + art(w) + " " + w + " " + l, t.type));
            st.lines.add(new Line(w + " " + l + "'s " + e.getValue() + " is \"" + name + "\"", t.type));
            if (m.naming.size() > 1) st.desc.add(name + " is a " + w);
            out.add(st);
        }
        return out;
    }

    private int findName(St s, String name) { for (int i = 0; i < s.things.size(); i++) if (name.equals(s.things.get(i).name)) return i; return -1; }

    /** {length, type, canonical later reference} of '[the|a|an] <type word> [label]' at the start, or null. */
    private Object[] typed(List<String> t) {
        int a = Set.of("the", "a", "an").contains(t.get(0)) ? 1 : 0;
        for (int len = 3; len >= 1; len--) {
            if (a + len > t.size()) continue;
            String ty = m.typeWords.get(String.join(" ", t.subList(a, a + len)));
            if (ty == null) continue;
            boolean label = a + len < t.size() && t.get(a + len).startsWith("#");
            if (a == 0 && !label) return null;
            String w = m.word.get(ty);
            return new Object[] {a + len + (label ? 1 : 0), ty, label ? w + " " + t.get(a + len).substring(1) : "the " + w};
        }
        return null;
    }

    private void step(St s0, Seg g, List<St> out) {
        List<String> t = g.low();
        St s = s0.copy();
        s.curSent = g.sent();
        boolean sameSent = s.lastSent == g.sent();
        String text = txt(t);
        Pron p = pron(t);
        if (p != null) {
            List<String> pred = t.subList(p.len(), t.size());
            if (pred.isEmpty() || !s.pending.isEmpty()) { fail("'" + text + "' says nothing about the things listed"); return; }
            for (List<Integer> ants : antecedents(s, p, txt(t.subList(0, p.len())))) {
                St st = s.copy();
                if (!p.plural()) {
                    Thing th = st.things.get(ants.get(0));
                    if (th.pclass != null && !th.pclass.equals(p.cls())) {
                        fail("'" + t.get(0) + "' cannot mean " + th.display() + ", which this item already calls '" + th.pclass + "' (gender is not modelled, but one thing keeps one pronoun)" + relatedHint(st));
                        continue;
                    }
                    if (!th.external) th.pclass = p.cls();
                }
                out.addAll(apply(st, ants, p.poss(), p.q(), pred, p.plural(), null));
            }
            return;
        }
        if (isName(g, 0)) {
            boolean poss = t.size() > 1 && t.get(1).equals("'s");
            List<String> rest = t.subList(Math.min(t.size(), poss ? 2 : 1), t.size());
            for (St st : nameStates(s, g.raw().get(0))) {
                int idx = findName(st, g.raw().get(0));
                st.things.get(idx).subject = true;
                if (rest.isEmpty()) { st.pending.add(idx); out.add(st); continue; }
                List<Integer> ants = new ArrayList<>(st.pending);
                if (!ants.contains(idx)) ants.add(idx);
                st.pending = new ArrayList<>();
                if (ants.size() > 1 && poss) { fail("a list of things cannot be followed by a possessive ('" + text + "')"); continue; }
                out.addAll(apply(st, ants, poss, Q.NONE, rest, ants.size() > 1, null));
            }
            return;
        }
        // verbless fragment after a 'has' statement of the same sentence: inherits '<its subject> has' (the one allowed ellipsis)
        if (sameSent && !s.lastHas.isEmpty() && s.pending.isEmpty() && !t.get(0).equals("the") && !t.get(t.size() - 1).startsWith("#")
                && t.stream().noneMatch(w -> VERBS.contains(w) || w.equals("not") || w.equals("no") || w.equals("'s"))) {
            List<String> pred = new ArrayList<>(List.of("has"));
            pred.addAll(t);
            out.addAll(apply(s, s.lastHas, false, s.lastHasQ, pred, false, null));
            return;
        }
        if (t.get(0).equals("the") && t.size() > 2) {
            String noun = t.get(1);
            List<Integer> rel = new ArrayList<>();
            for (int i = 0; i < s.things.size(); i++) { Thing th = s.things.get(i); if (th.related && th.nouns.contains(noun)) rel.add(i); }
            if (!rel.isEmpty()) {
                if (policy == Policy.FIXED && rel.size() > 1) { fail("'the " + noun + "' could be any of " + rel.size() + " things introduced in this item (" + names(s, rel) + "): introduce them with letters ('a " + noun + " A') and use the letter"); return; }
                boolean poss = t.get(2).equals("'s");
                for (int idx : rel) out.addAll(apply(s.copy(), List.of(idx), poss, Q.NONE, t.subList(poss ? 3 : 2, t.size()), false, null));
                return;
            }
            if (valueProps.containsKey(noun) && !m.typeWords.containsKey(noun)) { fail("'the " + noun + "': no " + noun + " was introduced in this item"); return; }
        }
        Object[] ty = typed(t);
        if (ty != null) {
            int len = (Integer) ty[0];
            String canon = (String) ty[2];
            int idx = -1;
            for (int i = 0; i < s.things.size(); i++) if (s.things.get(i).canon.equals(canon)) idx = i;
            if (idx < 0) { Thing th = new Thing(); th.canon = canon; th.type = (String) ty[1]; th.nouns.add(m.word.get(th.type)); s.things.add(th); idx = s.things.size() - 1; }
            s.things.get(idx).subject = true;
            boolean poss = len < t.size() && t.get(len).equals("'s");
            List<String> rest = t.subList(Math.min(t.size(), len + (poss ? 1 : 0)), t.size());
            if (rest.isEmpty()) { s.pending.add(idx); out.add(s); return; }
            List<Integer> ants = new ArrayList<>(s.pending);
            if (!ants.contains(idx)) ants.add(idx);
            s.pending = new ArrayList<>();
            if (ants.size() > 1 && poss) { fail("a list of things cannot be followed by a possessive ('" + text + "')"); return; }
            out.addAll(apply(s, ants, poss, Q.NONE, rest, ants.size() > 1, ants.size() == 1 ? txt(t.subList(0, len)) : null));
            return;
        }
        if (!s.pending.isEmpty()) { fail("'" + text + "' does not continue the list of things before it"); return; }
        if (VERBS.contains(t.get(0)) && sameSent && !s.lastAnts.isEmpty()) {
            if (policy == Policy.FIXED) { fail("the subject is left out in '" + text + "': repeat it (" + names(s, s.lastAnts) + ") or use a pronoun"); return; }
            out.addAll(apply(s, s.lastAnts, false, s.lastQ, t, s.lastAnts.size() > 1, null));
            return;
        }
        if (false) {
            List<String> pred = new ArrayList<>(List.of("has"));
            pred.addAll(t);
            out.addAll(apply(s, s.lastHas, false, s.lastHasQ, pred, false, null));
            return;
        }
        if (!known(t.get(0)) && t.get(0).matches("[a-z]+") && t.size() > 1 && (VERBS.contains(t.get(1)) || t.get(1).equals("'s")))
            notes.add("'" + t.get(0) + "' is not a word of the model; if it is a name, write it with a capital: '" + Character.toUpperCase(t.get(0).charAt(0)) + t.get(0).substring(1) + "'");
        if (Character.isUpperCase(g.raw().get(0).charAt(0)) && valueProps.containsKey(t.get(0)) && t.size() > 1 && VERBS.contains(t.get(1)))
            notes.add("'" + g.raw().get(0) + "' is a value word of the model and is not read as a name; state the name explicitly: <type> A's <naming property> is \"" + g.raw().get(0) + "\"");
        s.lines.add(new Line(text, null));
        s.lastAnts = List.of();
        s.lastHas = List.of();
        s.lastSent = g.sent();
        out.add(s);
    }

    private List<St> apply(St st, List<Integer> ants, boolean poss, Q q, List<String> pred0, boolean pluralForm, String refText) {
        List<String> pred = new ArrayList<>(pred0);
        String type0 = st.things.get(ants.get(0)).type;
        boolean wasAre = false;
        if (!poss && pluralForm) {
            // agreement stays strict: a plural subject takes the plural verb ('each of them has' is the singular exception)
            if (Set.of("has", "is", "does").contains(pred.get(0)) != (q == Q.EACH && ants.size() > 1 && st.pending.isEmpty() && pred0 != null && Set.of("has", "is", "does").contains(pred.get(0)))) {
                fail("the verb '" + pred.get(0) + "' does not agree with the plural subject (" + names(st, ants) + "): write '" + (pred.get(0).equals("has") ? "have" : pred.get(0).equals("is") ? "are" : "do") + "'");
                return new ArrayList<>();
            }
            pred.set(0, pred.get(0).equals("have") ? "has" : pred.get(0).equals("are") ? "is" : pred.get(0).equals("do") ? "does" : pred.get(0));
        }
        if (!poss && pred.size() == 2 && pred.get(0).equals("has") && valueProps.containsKey(pred.get(1))) {
            fail("after 'has' a value needs its property word ('has " + pred.get(1) + " <what>')");
            return new ArrayList<>();
        }
        if (poss) for (int k = 1; k < Math.min(4, pred.size()); k++) {
            if (!pred.get(k).equals("are")) continue;
            String w = pred.get(k - 1), sg = E.singular(w);
            if (!sg.equals(w) && propWord(type0, sg) && !propWord(type0, w)) { pred.set(k - 1, sg); pred.set(k, "is"); wasAre = true; }
            break;
        }
        st.lastAnts = ants; st.lastQ = q; st.lastSent = st.curSent;
        if (!poss && pred.get(0).equals("has")) { st.lastHas = ants; st.lastHasQ = q; } else st.lastHas = List.of();
        if (!poss && pred.size() > 2 && pred.get(1).contains("|")) {
            String[] vals = pred.get(1).split("\\|");
            List<String> tail = pred.subList(2, pred.size());
            List<St> res = new ArrayList<>();
            if (ants.size() > 1 && policy == Policy.FIXED) { fail("'" + names(st, ants) + " have " + vals[0] + " and " + vals[1] + " …': each has both, or respectively? Write one statement per thing"); return res; }
            List<St> cur = List.of(st);
            for (int a : ants) for (String v : vals) { List<St> next = new ArrayList<>(); for (St c : cur) next.addAll(predStates(c, a, refText, false, valuePred(pred.get(0), v, tail))); cur = next; }
            if (ants.size() > 1) for (St c : cur) c.desc.add("each has both values");
            res.addAll(cur);
            if (ants.size() == vals.length && ants.size() > 1) {
                cur = List.of(st);
                for (int k = 0; k < vals.length; k++) { List<St> next = new ArrayList<>(); for (St c : cur) next.addAll(predStates(c, ants.get(k), null, false, valuePred(pred.get(0), vals[k], tail))); cur = next; }
                for (St c : cur) c.desc.add("respectively");
                res.addAll(cur);
            }
            return res;
        }
        if (ants.size() == 1) return predStates(st, ants.get(0), refText, poss, pred);
        return plural(st, ants, poss, q, pred, wasAre);
    }

    private static List<String> valuePred(String verb, String v, List<String> tail) {
        List<String> o = new ArrayList<>(List.of(verb, v));
        o.addAll(tail);
        return o;
    }

    private List<St> plural(St st, List<Integer> ants, boolean poss, Q q, List<String> pred, boolean wasAre) {
        List<St> res = new ArrayList<>();
        Thing a = st.things.get(ants.get(0));
        if (pred.contains("same") || pred.contains("different")) {
            if (poss || q == Q.EACH || !pred.get(0).equals("has")) { fail("'the same' / 'different' is stated as '<thing> and <thing> have the same <property>'"); return res; }
            if (ants.size() != 2) { fail("'the same' / 'different' relates exactly two things; " + ants.size() + " are meant here (" + names(st, ants) + ")"); return res; }
            St c = st.copy();
            c.lines.add(new Line(a.canon + " and " + st.things.get(ants.get(1)).canon + " have " + txt(pred.subList(1, pred.size())), a.type));
            res.add(c);
            return res;
        }
        boolean has = !poss && pred.size() > 2 && pred.get(0).equals("has");
        boolean intro = has && Set.of("a", "an").contains(pred.get(1)) && !introParse(pred.subList(2, pred.size())).isEmpty();
        boolean count = has && (num(pred.get(1)) != null || Set.of("at", "exactly").contains(pred.get(1)));
        boolean aggregate = false;
        int is = pred.indexOf("is");
        if (poss && !wasAre && is > 0) { Prop pr = m.props.get(a.type).get(String.join(" ", pred.subList(0, is))); aggregate = pr != null && (pr.kind().equals("NUMBER") || pr.kind().equals("MONEY")); }
        String collective = intro ? "one thing shared by all of them (cannot be written in this language: a thing has one owner)" : count ? "a combined count over all of them (cannot be written in this language)"
                : aggregate ? "one combined value for all of them (cannot be written in this language)" : null;
        if (collective != null && q != Q.EACH) {
            if (policy == Policy.FIXED) { fail("'" + txt(pred) + "' said of several things (" + names(st, ants) + ") could mean each of them or all of them together: write 'each of them " + txt(pred) + "'; " + collective); return res; }
            St ph = st.copy();
            ph.phantom = collective;
            res.add(ph);
        }
        List<St> cur = List.of(st);
        for (int i : ants) { List<St> next = new ArrayList<>(); for (St c : cur) next.addAll(predStates(c, i, null, poss, pred)); cur = next; }
        if (collective != null && q != Q.EACH) for (St c : cur) c.desc.add("each of them separately");
        res.addAll(cur);
        return res;
    }

    private List<Intro> introParse(List<String> r) {
        List<Intro> out = new ArrayList<>();
        int n = r.size();
        for (int k = 0; k < n && out.isEmpty(); k++) for (int len = Math.min(3, n - k); len >= 1; len--) {
            String ty = m.typeWords.get(String.join(" ", r.subList(k, k + len)));
            if (ty == null) continue;
            List<String> mods = new ArrayList<>(r.subList(0, k)), after = r.subList(k + len, n);
            mods.addAll(after);
            boolean ok = true;
            for (String v : mods) if (valueOf(ty, v) == null) ok = false;
            if (!ok) continue;
            Set<String> nouns = new LinkedHashSet<>(after);
            out.add(new Intro(ty, mods, after.isEmpty() ? m.word.get(ty) : after.get(after.size() - 1), nouns));
            break;
        }
        if (out.isEmpty() && n > 0) for (String[] tp : valueProps.getOrDefault(r.get(n - 1), List.of())) {
            boolean ok = out.stream().noneMatch(i -> i.type().equals(tp[0]));
            for (String v : r) if (valueOf(tp[0], v) == null) ok = false;
            if (ok) out.add(new Intro(tp[0], new ArrayList<>(r), r.get(n - 1), Set.of(r.get(n - 1))));
        }
        return out;
    }

    private List<List<String>> countNoun(List<String> rest) {
        List<List<String>> out = new ArrayList<>();
        String last = rest.get(rest.size() - 1), sg = E.singular(last);
        if (m.typePlurals.containsKey(last) || m.typeWords.containsKey(last)) { out.add(rest); return out; }
        Set<String> seen = new HashSet<>();
        for (String[] tp : valueProps.getOrDefault(sg, List.of())) {
            if (!seen.add(tp[0])) continue;
            List<String> np = new ArrayList<>(rest.subList(0, rest.size() - 1));
            np.add(sg);
            np.add(sg.equals(last) ? m.word.get(tp[0]) : pluralWord(tp[0]));
            out.add(np);
        }
        return out;
    }

    private List<St> predStates(St s0, int ti, String refText, boolean poss, List<String> pred) {
        List<St> res = new ArrayList<>();
        Thing th = s0.things.get(ti);
        String ref = refText != null ? refText : th.canon, type = th.type;
        if (!poss) {
            if (pred.size() == 2 && pred.get(0).equals("is") && pred.get(1).matches("\\d+(\\.\\d+)?")) {
                for (Prop p : m.props.get(type).values()) if (p.kind().equals("NUMBER")) {
                    St c = s0.copy();
                    c.lines.add(new Line(ref + "'s " + p.phrase() + " is " + pred.get(1), type));
                    c.desc.add(pred.get(1) + " is the " + p.phrase() + " of " + th.display());
                    res.add(c);
                }
                if (!res.isEmpty()) return res;
            }
            if (policy != Policy.FIXED && pred.size() == 2 && pred.get(0).equals("is")) {
                List<Prop> acc = new ArrayList<>();
                for (Prop p : m.props.get(type).values()) if (p.kind().equals("ENUM") && m.enums.get(p.cls()).contains(pred.get(1))) acc.add(p);
                if (acc.size() > 1) {
                    for (Prop p : acc) { St c = s0.copy(); c.lines.add(new Line(ref + "'s " + p.phrase() + " is " + pred.get(1), type)); c.desc.add(pred.get(1) + " is the " + p.phrase() + " of " + th.display()); res.add(c); }
                    return res;
                }
            }
            if (pred.size() > 2 && pred.get(0).equals("has")) {
                String p1 = pred.get(1);
                if (p1.equals("a") || p1.equals("an")) {
                    for (Intro in : introParse(pred.subList(2, pred.size()))) {
                        St c = s0.copy();
                        String w = m.word.get(in.type()), l = c.alloc(in.noun().charAt(0));
                        List<String> np = new ArrayList<>(in.mods());
                        np.add(w);
                        c.lines.add(new Line(ref + " has " + art(np.get(0)) + " " + String.join(" ", np) + " " + l, type));
                        Thing n = new Thing();
                        n.canon = w + " " + l; n.type = in.type(); n.related = true; n.owner = ti; n.nouns.add(w); n.nouns.addAll(in.nouns());
                        c.things.add(n);
                        res.add(c);
                    }
                    if (!res.isEmpty()) return res;
                } else {
                    int k = -1;
                    String quant = null, bare = null;
                    if (p1.equals("no")) { k = 2; quant = "no"; }
                    else if (p1.equals("at") && pred.size() > 4 && pred.get(3).matches("\\d+")) { k = 4; quant = "at " + pred.get(2) + " " + pred.get(3); }
                    else if (p1.equals("exactly") && pred.size() > 3 && pred.get(2).matches("\\d+")) { k = 3; quant = "exactly " + pred.get(2); }
                    else if (num(p1) != null) { k = 2; bare = num(p1); }
                    List<List<String>> nps = k > 0 && k < pred.size() ? countNoun(pred.subList(k, pred.size())) : List.of();
                    if (bare != null && !nps.isEmpty()) {
                        if (policy == Policy.FIXED) { fail("'has " + p1 + " …' does not say whether more are allowed: write 'has at least " + bare + " …' or 'has exactly " + bare + " …'"); return res; }
                        for (String qf : List.of("exactly", "at least")) for (List<String> np : nps) { St c = s0.copy(); c.lines.add(new Line(ref + " has " + qf + " " + bare + " " + String.join(" ", np), type)); c.desc.add(qf + " " + bare); res.add(c); }
                        return res;
                    }
                    if (quant != null && !nps.isEmpty()) {
                        for (List<String> np : nps) { St c = s0.copy(); c.lines.add(new Line(ref + " has " + quant + " " + String.join(" ", np), type)); res.add(c); }
                        return res;
                    }
                }
            }
        } else if (!pred.isEmpty()) {
            String n0 = pred.get(0);
            if (!propWord(type, n0) && !propWord(type, E.singular(n0)) && (m.typeWords.containsKey(n0) || valueProps.containsKey(n0)) && valueOf(type, n0) == null) {
                List<Integer> rel = new ArrayList<>();
                for (int i = 0; i < s0.things.size(); i++) { Thing o = s0.things.get(i); if (o.related && o.owner == ti && o.nouns.contains(n0)) rel.add(i); }
                if (rel.isEmpty()) {
                    fail("'" + th.display() + "'s " + n0 + "' presupposes one particular " + n0 + ", and none was introduced in this item: write '" + th.display() + " has " + art(n0) + " " + n0 + "' first (or '" + th.display() + " has a <value> " + n0 + "')");
                    return res;
                }
                if (policy == Policy.FIXED && rel.size() > 1) { fail("'" + th.display() + "'s " + n0 + "' could be any of " + rel.size() + " things introduced in this item (" + names(s0, rel) + ")"); return res; }
                List<String> rest = pred.subList(1, pred.size());
                boolean ps = !rest.isEmpty() && rest.get(0).equals("'s");
                for (int idx : rel) {
                    St c = s0.copy();
                    Thing o = c.things.get(idx);
                    c.lines.add(new Line(o.canon + (ps ? "'s " + txt(rest.subList(1, rest.size())) : " " + txt(rest)), o.type));
                    res.add(c);
                }
                return res;
            }
        }
        St c = s0.copy();
        c.lines.add(new Line(ref + (poss ? "'s " : " ") + txt(pred), type));
        res.add(c);
        return res;
    }

    // ---------------------------------------------------------------- one item: generate, test, decide

    private static Set<Integer> diagLines(String diags) {
        Set<Integer> out = new HashSet<>();
        Matcher mm = Pattern.compile("(?m)^line (\\d+):").matcher(diags);
        while (mm.find()) out.add(Integer.parseInt(mm.group(1)));
        return out;
    }

    private List<String> things(St st, List<String> prefix) {
        // GTX: things introduced on earlier lines of the rule are pronoun candidates too
        for (String l : prefix) {
            Matcher mm = ITEM.matcher(l);
            if (!mm.matches()) continue;
            List<String> t = E.tokens(mm.group(2));
            for (int k = 0; k < t.size(); k++) for (int len = 3; len >= 1; len--) {
                if (k + len > t.size()) continue;
                String ty = m.typeWords.get(String.join(" ", t.subList(k, k + len)));
                if (ty == null) continue;
                boolean label = k + len < t.size() && t.get(k + len).startsWith("#");
                boolean intro = false;
                for (int j = k - 1; j >= Math.max(0, k - 3); j--) if (Set.of("a", "an", "another").contains(t.get(j))) intro = true;
                if (!label && !intro) break;
                String w = m.word.get(ty), canon = label ? w + " " + t.get(k + len).substring(1) : "the " + w;
                if (st.things.stream().noneMatch(x -> x.canon.equals(canon))) { Thing th = new Thing(); th.canon = canon; th.type = ty; th.external = true; th.nouns.add(w); st.things.add(th); }
                break;
            }
        }
        return null;
    }

    private String substActions(String line, List<Thing> named) {
        for (Thing t : named) if (t.name != null) line = line.replaceAll("\\b" + Pattern.quote(t.name) + "\\b", t.canon);
        return line;
    }

    private record Tested(St st, List<String> flat, boolean ok, String tree, String diags, List<String> canon, List<Integer> badIdx) {}

    private Tested test(St st, String ind, boolean wrap, List<String> prefix, List<String> tail) {
        List<String> flat = new ArrayList<>(), all = new ArrayList<>(prefix);
        for (Line l : st.lines) flat.add(l.text());
        boolean w = wrap && flat.size() > 1;
        if (w) all.add(ind + "- all of:");
        int first = all.size() + 1;
        for (String f : flat) all.add(ind + (w ? "  - " : "- ") + f);
        List<Thing> named = new ArrayList<>(ruleNames.values());
        named.addAll(st.things);
        for (String tl : tail) all.add(substActions(tl, named));
        checks++;
        E.Out o = E.check(m, String.join("\n", all));
        List<String> canon = new ArrayList<>(flat);
        for (E.Rw r : o.rewrites()) if (r.line() >= first && r.line() < first + flat.size()) canon.set(r.line() - first, r.to());
        List<Integer> bad = new ArrayList<>();
        for (int d : diagLines(o.diags())) if (d >= first && d < first + flat.size()) bad.add(d - first);
        StringBuilder ds = new StringBuilder();
        boolean on = false;
        for (String dl : o.diags().split("\n")) {
            Matcher mm = Pattern.compile("^line (\\d+):.*").matcher(dl);
            if (mm.matches()) { int d = Integer.parseInt(mm.group(1)); on = d >= first && d < first + flat.size(); }
            if (on) ds.append("    ").append(dl).append('\n');
        }
        return new Tested(st, flat, bad.isEmpty(), o.tree(), ds.toString(), canon, bad);
    }

    /** rule 5: a word that is not in the lexicon is never corrected; name the slot and the closest entries. */
    private String spelling(Tested t) {
        StringBuilder sb = new StringBuilder();
        for (int bi : t.badIdx()) {
            Line l = t.st().lines.get(bi);
            if (l.type() == null) continue;
            List<String> toks = E.tokens(l.text());
            for (String u : toks) {
                if (known(u) || u.length() < 3) continue;
                boolean isName = false;
                for (Thing th : t.st().things) if (u.equalsIgnoreCase(th.name)) isName = true;
                if (isName) continue;
                List<Prop> named = new ArrayList<>();
                for (Prop p : m.props.get(l.type()).values()) if (p.kind().equals("ENUM")) for (String w : toks) if (!w.equals("colour") && (List.of(p.phrase().split(" ")).contains(w) || List.of(p.phrase().split(" ")).contains(E.singular(w)))) { named.add(p); break; }
                String w = m.word.get(l.type());
                if (!named.isEmpty()) {
                    Prop p = named.get(0);
                    List<String> close = new ArrayList<>();
                    for (String v : m.enums.get(p.cls())) if (lev(u, v) <= 2) close.add(v);
                    sb.append("  '").append(u).append("' is not ").append(art(p.phrase())).append(' ').append(p.phrase()).append(" of a ").append(w).append("; closest: ").append(close.isEmpty() ? "(none) — values: " + m.enums.get(p.cls()) : String.join(", ", close)).append(" (never corrected automatically)\n");
                    continue;
                }
                List<String> close = new ArrayList<>();
                for (Prop p : m.props.get(l.type()).values()) {
                    for (String pw : p.phrase().split(" ")) if (lev(u, pw) <= 2 || lev(E.singular(u), pw) <= 2) close.add("property '" + p.phrase() + "'");
                    if (p.kind().equals("ENUM")) for (String v : m.enums.get(p.cls())) if (lev(u, v) <= 2) close.add("value '" + v + "' (" + p.phrase() + ")");
                }
                sb.append("  '").append(u).append("' is not a word for a ").append(w).append("; closest: ").append(close.isEmpty() ? "(none)" : String.join(", ", new LinkedHashSet<>(close))).append(" (never corrected automatically)\n");
            }
        }
        return sb.toString();
    }

    private record Outcome(String kind, St st, List<String> flat, List<String> canon, String diag, int generated, int checked, int distinct, List<String> readings) {}

    private Outcome interpret(String body, String ind, boolean wrap, List<String> prefix, List<String> tail) {
        fails = new LinkedHashSet<>();
        notes = new LinkedHashSet<>();
        List<List<String>> lr = toks(body);
        List<String> low = lr.get(0), raw = lr.get(1);
        if (low.isEmpty()) return new Outcome("NA", null, null, null, null, 0, 0, 0, null);
        List<Integer> maskable = new ArrayList<>();
        boolean between = false;
        for (int i = 0; i < low.size(); i++) {
            String w = low.get(i);
            if (w.equals("between")) between = true;
            if (w.equals(".")) between = false;
            if (!w.equals("and")) continue;
            if (between) { maskable.add(i); between = false; } else if (inPhrase(low, i)) maskable.add(i);
        }
        List<Seg> main = segments(low, raw, new HashSet<>(maskable));
        if (main.isEmpty()) return new Outcome("NA", null, null, null, null, 0, 0, 0, null);
        Set<Integer> sents = new HashSet<>();
        boolean name = false;
        for (Seg g : main) { sents.add(g.sent()); if (isName(g, 0)) name = true; }
        List<String> f0 = main.get(0).low();
        boolean verb2 = f0.size() > 1 && (VERBS.contains(f0.get(1)) || f0.get(1).equals("'s"));
        boolean oddStart = verb2 && (!known(f0.get(0)) && f0.get(0).matches("[a-z]+") || Character.isUpperCase(main.get(0).raw().get(0).charAt(0)) && valueProps.containsKey(f0.get(0)));
        boolean trigger = main.size() > 1 || sents.size() > 1 || name || oddStart || policy == Policy.GTX && pron(f0) != null;
        notes.clear();
        if (trigger) {
            for (int i = 0; i < low.size(); i++) {
                String w = low.get(i);
                boolean asWell = w.equals("as") && i + 2 < low.size() && low.get(i + 1).equals("well") && low.get(i + 2).equals("as");
                if (!FORBIDDEN.contains(w) && !asWell) continue;
                if (w.equals("or") && i > 0 && low.get(i - 1).equals("on") && i + 1 < low.size() && Set.of("before", "after").contains(low.get(i + 1))) continue;
                return new Outcome("REJECT", null, null, null, "'" + (asWell ? "as well as" : w) + "' is not a connective inside an item: only ',' and 'and' join statements, and they mean all of them. For alternatives write '- any of:' with one item per alternative; for an exception write '- not: …' or '- none of:'", 0, 0, 0, List.of());
            }
        }
        // every way the maskable 'and' can be a connective or part of a phrase (FIXED: longest lexicon phrase / between wins)
        List<List<Seg>> segmentations = new ArrayList<>();
        segmentations.add(main);
        if (policy != Policy.FIXED) for (int mask = 1; mask < (1 << maskable.size()); mask++) {
            Set<Integer> keep = new HashSet<>(maskable);
            for (int k = 0; k < maskable.size(); k++) if ((mask & (1 << k)) != 0) keep.remove(maskable.get(k));
            segmentations.add(segments(low, raw, keep));
        }
        List<St> finals = new ArrayList<>();
        boolean overflow = false;
        for (List<Seg> segs : segmentations) {
            St init = new St();
            init.labels.addAll(ruleLabels);
            if (policy == Policy.GTX) things(init, prefix);
            List<St> states = List.of(init);
            for (Seg g : segs) {
                List<St> next = new ArrayList<>();
                for (St s : states) step(s, g, next);
                states = next;
                if (states.size() > CAP) { overflow = true; states = states.subList(0, CAP); }
            }
            for (St s : states) { if (s.pending.isEmpty()) finals.add(s); else fail("the item ends with a list of things and says nothing about them"); }
        }
        int generated = finals.size();
        // identical flat expansions are one reading
        Map<String, St> uniq = new LinkedHashMap<>();
        for (St s : finals) uniq.putIfAbsent(s.phantom != null ? "PHANTOM " + s.phantom : s.lines.toString(), s);
        if (!trigger) {
            St only = uniq.size() == 1 ? uniq.values().iterator().next() : null;
            if (only == null || only.phantom != null || only.lines.size() == 1 && only.lines.get(0).text().equals(txt(low))) return new Outcome("NA", null, null, null, null, generated, 0, 0, null);
        }
        generatedTotal += generated;
        List<Tested> ok = new ArrayList<>(), bad = new ArrayList<>();
        List<String> phantoms = new ArrayList<>();
        int checked = 0;
        for (St s : uniq.values()) {
            if (s.phantom != null) { phantoms.add(s.phantom); continue; }
            Tested t = test(s, ind, wrap, prefix, tail);
            checked++;
            (t.ok() ? ok : bad).add(t);
        }
        Map<String, Tested> byTree = new LinkedHashMap<>();
        for (Tested t : ok) byTree.putIfAbsent(t.tree(), t);
        List<String> readings = new ArrayList<>();
        for (Tested t : byTree.values()) readings.add(String.join(" / ", t.canon()) + (t.st().desc.isEmpty() ? "" : "   (" + String.join("; ", t.st().desc) + ")"));
        for (String p : phantoms) readings.add("[no canonical form] " + p);
        int distinct = byTree.size() + phantoms.size();
        StringBuilder d = new StringBuilder();
        for (String n : notes) d.append(n).append('\n');
        if (overflow) d.append("too many candidate readings (more than ").append(CAP).append("); split the item\n");
        if (distinct == 1 && phantoms.isEmpty() && notes.isEmpty() && !overflow) {
            Tested t = byTree.values().iterator().next();
            return new Outcome("ACCEPT", t.st(), t.flat(), t.canon(), null, generated, checked, 1, readings);
        }
        if (distinct == 0) {
            d.append("no reading of this item is accepted (").append(checked).append(" candidate reading(s) checked)\n");
            for (String f : fails) d.append("  ").append(f).append('\n');
            bad.sort((x, y) -> x.badIdx().size() - y.badIdx().size());
            if (!bad.isEmpty()) {
                Tested t = bad.get(0);
                d.append(spelling(t));
                d.append("  nearest reading: ").append(String.join(" / ", t.flat())).append("\n  rejected there:\n").append(t.diags());
            }
        } else if (distinct > 1) {
            d.append("ambiguous: ").append(distinct).append(" readings are accepted; write the one you mean\n");
            int k = 1;
            for (String r : readings) d.append("  ").append(k++).append(". ").append(r).append('\n');
        } else if (!notes.isEmpty() && !byTree.isEmpty()) {
            d.append("otherwise it would read: ").append(readings.get(0)).append('\n');
        }
        return new Outcome("REJECT", null, null, null, d.toString(), generated, checked, distinct, readings);
    }

    // ---------------------------------------------------------------- the whole text

    Res check(String text) {
        E.Out base = E.check(m, text);
        checks++;
        Set<Integer> bad = diagLines(base.diags());
        if (bad.isEmpty()) return new Res(base.status(), base.tree(), base.diags(), List.of(), text);
        String[] orig = text.split("\n", -1);
        List<String> out = new ArrayList<>();
        List<Item> items = new ArrayList<>();
        StringBuilder fd = new StringBuilder();
        boolean cond = false, actions = false, changed = false;
        ruleNames = new LinkedHashMap<>();
        ruleLabels = new TreeSet<>();
        for (int i = 0; i < orig.length; i++) {
            String l = orig[i], tr = l.trim();
            if (tr.startsWith("Rule:") || tr.startsWith("Definition:") || i == 0) {
                ruleNames = new LinkedHashMap<>();
                ruleLabels = new TreeSet<>();
                for (int j = i; j < orig.length && (j == i || !(orig[j].trim().startsWith("Rule:") || orig[j].trim().startsWith("Definition:"))); j++) {
                    Matcher lm = Pattern.compile("(?<=\\s)([A-Z])(?=$|[\\s',.])").matcher(orig[j]);
                    while (lm.find()) ruleLabels.add(lm.group(1));
                }
                actions = false;
                cond = tr.startsWith("Definition:");
            }
            if (tr.startsWith("When ")) { cond = true; actions = false; }
            if (tr.equals("then:")) { cond = false; actions = true; }
            Matcher im = ITEM.matcher(l);
            if (actions && im.matches()) { String s = substActions(l, new ArrayList<>(ruleNames.values())); changed |= !s.equals(l); out.add(s); continue; }
            if (!cond || !im.matches() || !bad.contains(i + 1) || im.group(2).strip().endsWith(":") || HEADED.matcher(im.group(2).strip()).matches()) { out.add(l); continue; }
            String ind = im.group(1), body = im.group(2).strip();
            while (body.endsWith(".")) body = body.substring(0, body.length() - 1).stripTrailing();
            // parent: flat under all-of, wrapped in '- all of:' elsewhere, untouched inside a sequence
            String parent = null;
            for (int j = out.size() - 1; j >= 0 && parent == null; j--) {
                String o = out.get(j);
                if (o.isBlank()) continue;
                int oi = o.length() - o.stripLeading().length();
                if (oi < ind.length() && o.trim().startsWith("- ") || ind.isEmpty() && (o.startsWith("When ") || o.startsWith("Definition:"))) parent = o.trim();
            }
            if (parent == null || parent.startsWith("- in order")) { out.add(l); continue; }
            boolean wrap = !(parent.startsWith("- all of") || parent.contains("all of the following"));
            int j = i + 1;
            while (j < orig.length && (ITEM.matcher(orig[j]).matches() || orig[j].startsWith(" ") && !orig[j].isBlank())) j++;
            List<String> tail = List.of(orig).subList(j, orig.length);
            Outcome oc = interpret(body, ind, wrap, out, tail);
            if (oc.kind().equals("NA")) { out.add(l); continue; }
            items.add(new Item(i + 1, body, oc.kind(), oc.flat(), oc.canon(), oc.diag(), oc.generated(), oc.checked(), oc.distinct(), oc.readings()));
            if (!oc.kind().equals("ACCEPT")) {
                fd.append("line ").append(i + 1).append(": `").append(body).append("`\n  reason [ITEM]: ").append(oc.diag().strip().replace("\n", "\n  ")).append('\n');
                out.add(l);
                continue;
            }
            changed = true;
            boolean w = wrap && oc.flat().size() > 1;
            if (w) out.add(ind + "- all of:");
            for (String f : oc.flat()) out.add(ind + (w ? "  - " : "- ") + f);
            for (Thing t : oc.st().things) if (t.name != null) ruleNames.putIfAbsent(t.name, t);
            ruleLabels.addAll(oc.st().labels);
        }
        if (!changed && fd.length() == 0) return new Res(base.status(), base.tree(), base.diags(), items, text);
        String expanded = String.join("\n", out);
        E.Out fin = E.check(m, expanded);
        checks++;
        String status = fd.length() > 0 && fin.status().equals("ACCEPTED") ? "REJECTED" : fin.status();
        return new Res(status, fin.tree(), fd + fin.diags(), items, expanded);
    }
}
