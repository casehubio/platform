package io.casehub.template.registry.nlp.svo.experiment1015e;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.DG;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.EntV;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.MV;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.PropV;
import io.casehub.template.registry.nlp.svo.experiment1015e.D.Res;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 5): a layer over the unchanged experiment1015d checker. It never matches a clause
 * itself: it rewrites a rejected line into a canonical line and asks the checker again (a "trial"), or replaces the
 * checker's diagnostic by a more specific one. Parts: (i) agreement, (ii) plurals, (iii) pronouns, (iv) tense,
 * (v) number agreement, (vi) surface noise, C three-class matching, D typed-constituent attribute fallback.
 */
final class Morph {

    enum Agree { OFF, STRICT, LOOSE }

    static final class Cfg {
        final String name;
        boolean layer = true;
        Agree agree = Agree.STRICT;
        boolean numberReject = true, pronounAccept, threeClass, attr, attrNeedsPredicate = true;
        Cfg(String name) { this.name = name; }
    }

    record Rewrite(int line, String from, String to, String how) {}

    record LDiag(int line, String text, String kind, String reason, String suggestion) {
        String render() { return "line " + line + ": `" + text + "`\n  reason [" + kind + "]: " + reason + "\n" + (suggestion == null ? "" : "  suggestion: " + suggestion + "\n"); }
    }

    record Out(String status, String tree, String diags, List<Rewrite> rewrites, List<LDiag> ldiags) {}

    record Item(String head, String body) {}

    private static final Pattern ITEM = Pattern.compile("^(\\s*- (?:(?:not:|\\d+ or more times:|\\d+ to \\d+ times:|exactly \\d+ times:|optionally:)\\s*)?)(.*)$");

    static Item item(String line) {
        Matcher mm = ITEM.matcher(line);
        if (!mm.matches()) return null;
        String body = mm.group(2).strip();
        if (body.isEmpty() || body.endsWith(":")) return null;
        return new Item(mm.group(1), body);
    }

    final MV mv;
    final boolean v21;
    final Cfg cfg;
    String[] lines;
    final List<Rewrite> rewrites = new ArrayList<>();
    final List<LDiag> ldiags = new ArrayList<>();
    int trials;
    private String lastHow, attrNote;

    final Map<String, String> sg2pl = new HashMap<>(), pl2sg = new HashMap<>();
    final Set<String> same = new HashSet<>(), vocab = new HashSet<>();
    final Map<String, String> verbPl2Sg = new LinkedHashMap<>();
    final Set<String> actionVerbs = new LinkedHashSet<>(), eventVerbs = new LinkedHashSet<>(), passiveEventVerbs = new LinkedHashSet<>();
    final Map<String, String> contentByLemma = new LinkedHashMap<>();

    private static String last(String phrase) { return phrase.substring(phrase.lastIndexOf(' ') + 1); }

    Morph(MV mv, boolean v21, Cfg cfg) {
        this.mv = mv;
        this.v21 = v21;
        this.cfg = cfg;
        for (EntV e : mv.ents.values()) {
            String sg = last(e.word()), pl = null;
            for (var en : mv.typePlurals.entrySet()) if (en.getValue().equals(e.name())) pl = last(en.getKey());
            if (pl == null) continue;
            if (pl.equals(sg)) same.add(sg); else { sg2pl.put(sg, pl); pl2sg.put(pl, sg); }
        }
        for (EntV e : mv.ents.values()) for (PropV p : e.props().values()) {
            for (String w : p.phrase().split(" ")) vocab.add(w);
            if (!p.kind().equals("LIST")) continue;
            String pl = last(p.phrase());
            if (pl2sg.containsKey(pl) || same.contains(pl)) continue;
            String sg = D.singular(pl);
            if (!sg.equals(pl)) { pl2sg.put(pl, sg); sg2pl.putIfAbsent(sg, pl); }
        }
        for (String u : List.of("second", "minute", "hour", "day", "week", "month", "year")) { sg2pl.put(u, u + "s"); pl2sg.put(u + "s", u); }
        for (String k : mv.typeWords.keySet()) for (String w : k.split(" ")) vocab.add(w);
        for (String k : mv.typePlurals.keySet()) for (String w : k.split(" ")) vocab.add(w);
        for (List<String> vs : mv.enums.values()) for (String v : vs) for (String w : v.split(" ")) vocab.add(w);
        // ---- (i) the closed verb table, plus the event verbs of the model
        for (String[] v : new String[][] {{"are", "is"}, {"have", "has"}, {"do", "does"}, {"exceed", "exceeds"}, {"equal", "equals"}, {"become", "becomes"}, {"drop", "drops"}, {"fall", "falls"}, {"rise", "rises"}, {"occur", "occurs"}})
            verbPl2Sg.put(v[0], v[1]);
        eventVerbs.add("occurs");
        for (EntV e : mv.ents.values()) for (String c : e.clauseTexts()) {
            String[] w = c.toLowerCase().split(" ");
            for (int i = 0; i < w.length; i++) {
                if (vocab.contains(w[i]) || Set.of("a", "an", "the", "is").contains(w[i])) continue;
                eventVerbs.add(w[i]);
                if (i > 0 && w[i - 1].equals("is")) passiveEventVerbs.add(w[i]);
                else if (w[i].endsWith("s")) verbPl2Sg.put(w[i].substring(0, w[i].length() - 1), w[i]);
            }
        }
        for (List<Object> a : mv.actions) if (!a.isEmpty() && a.get(0) instanceof String s) actionVerbs.add(s);
        // ---- C: lemma of every content word, from the real tokenizer on a carrier phrase
        for (String v : actionVerbs) putLemma(v, lemmaIn(v + " the thing", v));
        for (String v : eventVerbs) putLemma(v, lemmaIn(passiveEventVerbs.contains(v) ? "a thing is " + v : "a thing " + v, v));
    }

    private void putLemma(String surface, String lemma) {
        if (contentByLemma.containsKey(lemma) && !contentByLemma.get(lemma).equals(surface)) contentByLemma.put(lemma, "?");
        else contentByLemma.put(lemma, surface);
    }

    // ==== C: lemmas, with the exceptions table (surface -> lemma) for forms the OpenNLP lemmatiser gets wrong
    static final Map<String, String> LEMMA_FIX = new HashMap<>();
    static boolean USE_LEMMA_FIX = true;
    static {
        for (String[] e : new String[][] {{"escalate", "escalate"}, {"escalates", "escalate"}, {"flags", "flag"}, {"flagged", "flag"}, {"flagging", "flag"}, {"notifying", "notify"}, {"occurs", "occur"},
                {"fails", "fail"}, {"approves", "approve"}, {"alerting", "alert"}, {"rejects", "reject"}, {"rejecting", "reject"}, {"loaded", "load"}}) LEMMA_FIX.put(e[0], e[1]);
    }

    static String lemmaOf(AnnotatedToken a) {
        String sf = a.surface().toLowerCase();
        String fix = USE_LEMMA_FIX ? LEMMA_FIX.get(sf) : null;
        if (fix != null) return fix;
        return a.lemma() == null || a.lemma().isBlank() || a.lemma().equals("O") ? sf : a.lemma().toLowerCase();
    }

    static String lemmaIn(String sentence, String surface) {
        for (AnnotatedToken a : D.annotated(sentence)) if (a.surface().equalsIgnoreCase(surface)) return lemmaOf(a);
        return surface;
    }

    // ==== (ii) irregular and same-form plurals: a small table plus a per-model 'Plural forms:' line
    static final Map<String, String> IRREGULAR = Map.of("child", "children", "man", "men", "woman", "women", "foot", "feet", "tooth", "teeth", "mouse", "mice", "goose", "geese", "analysis", "analyses", "person", "people");
    static final Set<String> SAME_FORM = Set.of("equipment", "series", "species", "sheep", "aircraft", "information", "staff", "luggage", "software", "data");

    static List<String> patchPlurals(MV m, Path modelFile) throws IOException {
        Map<String, String> table = new HashMap<>(IRREGULAR);
        for (String l : Files.readAllLines(modelFile))
            if (l.startsWith("Plural forms:")) for (String pair : l.substring(13).split(",")) { String[] sp = pair.trim().split("/"); if (sp.length == 2) table.put(sp[0].trim(), sp[1].trim()); }
        List<String> changes = new ArrayList<>();
        for (EntV e : m.ents.values()) {
            int sp = e.word().lastIndexOf(' ');
            String head = sp < 0 ? "" : e.word().substring(0, sp + 1), lw = e.word().substring(sp + 1);
            String right = table.containsKey(lw) ? head + table.get(lw) : SAME_FORM.contains(lw) ? e.word() : null;
            String regular = D.plural(e.word());
            if (right == null || right.equals(regular)) continue;
            m.typePlurals.remove(regular);
            m.typePlurals.put(right, e.name());
            changes.add(regular + " -> " + right);
        }
        return changes;
    }
    // ==== end (ii)

    // ==== (vi) surface noise: repeated spaces and a trailing full stop (capitals are already folded by the 1015d tokeniser)
    static String noise(String line) {
        int ind = 0;
        while (ind < line.length() && line.charAt(ind) == ' ') ind++;
        String rest = line.substring(ind);
        if (!rest.startsWith("- ")) return line;
        StringBuilder sb = new StringBuilder();
        boolean q = false;
        for (char ch : rest.substring(2).strip().toCharArray()) {
            if (ch == '"') q = !q;
            if (!q && ch == ' ' && sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') continue;
            sb.append(ch);
        }
        String b = sb.toString();
        while (b.endsWith(".") && !b.endsWith("\".")) b = b.substring(0, b.length() - 1).stripTrailing();
        return line.substring(0, ind) + "- " + b;
    }
    // ==== end (vi)

    // ---------- trials against the unchanged checker ----------

    private Res run(String[] ls) { trials++; return D.check(String.join("\n", ls), mv, v21); }

    private boolean ok(int i, String head, String body) {
        String[] c = lines.clone();
        c[i] = head + body;
        for (DG d : run(c).diags()) if (d.line() == i + 1 || d.cat().equals("CRASH")) return false;
        return true;
    }

    /** candidate canonical lines of the accepting rewriters, in order. */
    private List<String[]> cands(String body) {
        List<String[]> out = new ArrayList<>();
        List<String> t = D.tokens(body);
        String n3 = cfg.threeClass ? norm3(body) : null;
        if (cfg.agree != Agree.OFF) { List<String> a = agree(t, cfg.agree == Agree.STRICT); if (a != null) out.add(new String[] {D.text(a), "agreement"}); }
        if (n3 != null) {
            out.add(new String[] {n3, "three-class"});
            if (cfg.agree != Agree.OFF) { List<String> a = agree(D.tokens(n3), cfg.agree == Agree.STRICT); if (a != null) out.add(new String[] {D.text(a), "three-class+agreement"}); }
        }
        if (cfg.attr) {
            attrNote = null;
            String x = attr(body);
            if (x != null) out.add(new String[] {x, "attribute"});
            if (n3 != null && (x = attr(n3)) != null) out.add(new String[] {x, "three-class+attribute"});
        }
        return out;
    }

    private String resolve(int i, Item it, String body) {
        for (String[] c : cands(body)) if (ok(i, it.head(), c[0])) { lastHow = c[1]; return c[0]; }
        return null;
    }

    private String resolves(int i, Item it, String body) {
        if (ok(i, it.head(), body)) { lastHow = "as written"; return body; }
        return resolve(i, it, body);
    }

    Out check(String text) {
        lines = text.split("\n", -1);
        if (!cfg.layer) {
            Res r = run(lines);
            return new Out(r.status(), r.tree(), r.rendered(), rewrites, ldiags);
        }
        for (int i = 0; i < lines.length; i++) lines[i] = noise(lines[i]);
        Set<Integer> handled = new HashSet<>();
        while (true) {
            DG target = null;
            for (DG d : run(lines).diags())
                if (!handled.contains(d.line()) && d.line() >= 1 && d.line() <= lines.length && item(lines[d.line() - 1]) != null) { target = d; break; }
            if (target == null) break;
            handled.add(target.line());
            handle(target.line() - 1);
        }
        Res r = run(lines);
        Set<Integer> bad = new HashSet<>();
        for (DG d : r.diags()) bad.add(d.line());
        Set<Integer> rewritten = new HashSet<>();
        for (Rewrite w : rewrites) rewritten.add(w.line());
        if (cfg.numberReject) for (int i = 0; i < lines.length; i++) if (item(lines[i]) != null && !bad.contains(i + 1) && !rewritten.contains(i + 1)) numberLint(i);
        Set<Integer> mine = new HashSet<>();
        for (LDiag d : ldiags) mine.add(d.line());
        StringBuilder ds = new StringBuilder();
        for (DG d : r.diags()) if (!mine.contains(d.line())) ds.append(d.rendered());
        for (LDiag d : ldiags) ds.append(d.render());
        String status = r.status().equals("ACCEPTED") && !ldiags.isEmpty() ? "REJECTED" : r.status();
        return new Out(status, r.tree(), ds.toString(), rewrites, ldiags);
    }

    private void handle(int i) {
        Item it = item(lines[i]);
        List<String> t = D.tokens(it.body());
        String acc = resolve(i, it, it.body());
        if (acc != null) {
            rewrites.add(new Rewrite(i + 1, it.body(), acc, lastHow));
            lines[i] = it.head() + acc;
            return;
        }
        String note = attrNote;
        if (pronoun(i, it, t)) return;
        if (tense(i, it, t)) return;
        if (agreeDiag(i, it, t)) return;
        if (note != null) ldiags.add(new LDiag(i + 1, it.body(), "ATTRIBUTE", note, null));
    }

    // ==== (i) agreement variants
    private boolean isPl(String w) { return pl2sg.containsKey(w) || same.contains(w); }

    private boolean pluralSubject(List<String> t, int v) {
        int n = t.size();
        if (t.get(0).equals("there")) return v + 1 < n && !Set.of("a", "an", "another", "one").contains(t.get(v + 1)) && isPl(t.get(n - 1));
        List<String> s = t.subList(0, v);
        if (s.contains("and")) return true;
        String head = null;
        for (String w : s) if (!w.startsWith("#")) head = w;
        return head != null && isPl(head) && !Set.of("a", "an").contains(s.get(0));
    }

    /** every plural verb form replaced by its singular (the form the shapes are registered with); strict: only after a plural subject. */
    private List<String> agree(List<String> t, boolean strict) {
        List<String> out = new ArrayList<>(t);
        boolean changed = false;
        int n = t.size();
        for (int v = 1; v < n; v++) {
            String sg = verbPl2Sg.get(t.get(v));
            if (sg == null) continue;
            if (t.get(v).equals("have") && v + 1 < n && (t.get(v + 1).equals("different") || v + 2 < n && t.get(v + 1).equals("the") && t.get(v + 2).equals("same"))) continue;
            if (t.get(v).equals("equal") && v + 1 < n && t.get(v + 1).equals("to")) continue;
            if (Set.of("not", "do", "does").contains(t.get(v - 1))) continue;
            if (strict && !pluralSubject(t, v)) continue;
            out.set(v, sg);
            changed = true;
        }
        return changed ? out : null;
    }

    private boolean agreeDiag(int i, Item it, List<String> t) {
        if (cfg.agree == Agree.OFF) return false;
        List<String> a = agree(t, false);
        if (a == null) {
            int h = t.indexOf("has");
            if (h > 1 && t.subList(0, h).contains("and") && h + 1 < t.size() && (t.get(h + 1).equals("different") || t.get(h + 1).equals("the"))) { a = new ArrayList<>(t); a.set(h, "have"); }
        }
        if (a == null) return false;
        String fixed = D.text(a);
        if (resolves(i, it, fixed) != null) {
            ldiags.add(new LDiag(i + 1, it.body(), "AGREEMENT", "the verb does not agree with its subject (a plural verb form is accepted only after a plural subject)", "- " + fixed));
            return true;
        }
        if (t.get(0).equals("the") || t.get(0).equals("all")) for (int v = 1; v < t.size(); v++) if (verbPl2Sg.containsKey(t.get(v)) && pl2sg.containsKey(t.get(v - 1))) {
            ldiags.add(new LDiag(i + 1, it.body(), "PLURAL_SUBJECT", "'" + D.text(t.subList(0, v)) + "' is a plural subject; there is no plural reference, a statement about several things is a statement about each of them",
                    "introduce one thing ('<owner> has a " + pl2sg.get(t.get(v - 1)) + "') and state it about 'the " + pl2sg.get(t.get(v - 1)) + "', or state the violating case under '- none of:' / '<owner> has no <term> " + t.get(v - 1) + "'"));
            return true;
        }
        return false;
    }
    // ==== end (i)

    // ==== (v) number agreement inside phrases: reject with the exact rewrite
    private void numberLint(int i) {
        Item it = item(lines[i]);
        List<String> t = D.tokens(it.body());
        List<String> f = new ArrayList<>(t);
        int n = t.size();
        Set<String> stop = Set.of("has", "is", "of", "'s", "and", "with", "in", "to", "for", "about");
        for (int k = 0; k < n; k++) {
            if (!Set.of("a", "an", "another").contains(t.get(k))) continue;
            for (int j = k + 1; j < Math.min(n, k + 5); j++) {
                String w = t.get(j);
                if (sg2pl.containsKey(w) || same.contains(w) || stop.contains(w)) break;
                if (pl2sg.containsKey(w)) { f.set(j, pl2sg.get(w)); break; }
            }
        }
        for (int k = 1; k < n; k++) {
            if (!t.get(k).matches("\\d+")) continue;
            int num = Integer.parseInt(t.get(k));
            boolean count = t.get(k - 1).equals("exactly") || k >= 2 && t.get(k - 2).equals("at") && (t.get(k - 1).equals("least") || t.get(k - 1).equals("most"));
            List<String> tail = t.subList(k + 1, n);
            if (count && !tail.isEmpty() && tail.stream().noneMatch(w -> Set.of("times", "of", "the", "is", "a", "an").contains(w))) {
                String lw = t.get(n - 1);
                if (num == 1 && pl2sg.containsKey(lw)) f.set(n - 1, pl2sg.get(lw));
                if (num != 1 && sg2pl.containsKey(lw)) f.set(n - 1, sg2pl.get(lw));
            }
            if (k + 1 < n) {
                String u = t.get(k + 1);
                boolean unitSg = sg2pl.containsKey(u) && pl2sg.containsKey(u + "s") && u.matches("second|minute|hour|day|week|month|year");
                boolean unitPl = u.matches("(second|minute|hour|day|week|month|year)s");
                if (unitSg && num != 1) f.set(k + 1, u + "s");
                if (unitPl && num == 1) f.set(k + 1, u.substring(0, u.length() - 1));
            }
        }
        for (int k = 0; k + 2 < n; k++) {
            if (!t.get(k).equals("number") || !t.get(k + 1).equals("of")) continue;
            int j = k + 2;
            while (j < n && !Set.of("of", "in", "with", "within", "is").contains(t.get(j))) j++;
            if (j - 1 > k + 1 && sg2pl.containsKey(t.get(j - 1))) f.set(j - 1, sg2pl.get(t.get(j - 1)));
        }
        if (cfg.agree != Agree.OFF && n > 3 && t.get(0).equals("there") && t.get(1).equals("is") && t.get(2).equals("no") && pl2sg.containsKey(t.get(n - 1))) f.set(1, "are");
        // regular inflection of a noun the plural table knows better ('equipments', 'childs'): the 1015d lexicon strips the -s itself
        for (int k = 0; k < n; k++) {
            String w = t.get(k), sgl = D.singular(w);
            if (sgl.equals(w) || pl2sg.containsKey(w) || sg2pl.containsKey(w) || same.contains(w) || vocab.contains(w)) continue;
            if (same.contains(sgl)) f.set(k, sgl);
            else if (sg2pl.containsKey(sgl) && !sg2pl.get(sgl).equals(w)) f.set(k, sg2pl.get(sgl));
        }
        if (f.equals(t)) return;
        String fixed = D.text(f);
        if (resolves(i, it, fixed) == null) return;
        ldiags.add(new LDiag(i + 1, it.body(), "NUMBER", "singular / plural does not agree with the count or article", "- " + fixed));
    }
    // ==== end (v)

    // ==== (iii) pronouns: stay rejected; candidates are found by trial, never guessed
    private static final Set<String> SUBJ = Set.of("it", "they", "them", "this", "that", "these", "those", "he", "she", "him", "both");
    private static final Set<String> POSS = Set.of("its", "their", "his", "her");
    private static final Set<String> DEMO = Set.of("this", "that", "these", "those");
    private static final Map<String, String> STATIC_PRON = Map.of(
            "such", "'such' points back at a description: write a Definition and use its term before the noun",
            "itself", "name the thing: a reference names its noun",
            "themselves", "name the thing: a reference names its noun",
            "either", "'either' is a choice between things: write '- any of:' with one line per thing",
            "neither", "'neither' denies each thing: write '- none of:' with one line per thing");

    private String typeAt(List<String> t, int k, int[] end) {
        for (int len = 3; len >= 1; len--) {
            if (k + len > t.size()) continue;
            String ph = String.join(" ", t.subList(k, k + len));
            String ty = mv.typeWords.get(ph);
            if (ty == null) ty = mv.typePlurals.get(ph);
            if (ty != null) { end[0] = k + len; return ty; }
        }
        return null;
    }

    private boolean pronoun(int i, Item it, List<String> t) {
        int n = t.size(), k = -1;
        for (int j = 0; j < n && k < 0; j++) {
            String w = t.get(j);
            if (STATIC_PRON.containsKey(w)) { ldiags.add(new LDiag(i + 1, it.body(), "PRONOUN", "'" + w + "' is not part of the language. " + STATIC_PRON.get(w), null)); return true; }
            if (w.equals("same") && j == n - 1) { ldiags.add(new LDiag(i + 1, it.body(), "PRONOUN", "'the same' needs its noun", "'<thing> and <thing> have the same <property>'")); return true; }
            if (DEMO.contains(w) || w.equals("both")) { if (j == 0 || !vocab.contains(t.get(j - 1))) k = j; }
            else if (SUBJ.contains(w) || POSS.contains(w)) k = j;
            else if ((w.equals("former") || w.equals("latter")) && j > 0 && t.get(j - 1).equals("the")) k = j;
            else if (w.equals("one") && j > 0 && t.get(j - 1).equals("another")) k = j;
        }
        if (k < 0) return false;
        String pw = t.get(k);
        int s = k, e = k + 1;
        String only = null;
        if (pw.equals("former") || pw.equals("latter")) s = k - 1;
        if (DEMO.contains(pw)) { int[] end = {0}; String ty = typeAt(t, k + 1, end); if (ty != null) { only = ty; e = end[0]; } }
        // noun phrases that could stand here: every type word, and every labelled thing of an earlier line
        List<List<String>> nps = new ArrayList<>();
        if (pw.equals("one")) { for (String w : mv.typeWords.keySet()) nps.add(List.of(w.split(" "))); }
        else {
            for (var en : mv.typeWords.entrySet()) {
                if (only != null && !only.equals(en.getValue())) continue;
                List<String> a = new ArrayList<>(List.of("the")); a.addAll(List.of(en.getKey().split(" "))); nps.add(a);
                List<String> b = new ArrayList<>(List.of("the", "other")); b.addAll(List.of(en.getKey().split(" "))); nps.add(b);
            }
            for (int li = 0; li < i; li++) {
                Item o = item(lines[li]);
                if (o == null) continue;
                List<String> ot = D.tokens(o.body());
                for (int j = 1; j < ot.size(); j++) {
                    if (!ot.get(j).startsWith("#")) continue;
                    for (int len = 3; len >= 1; len--) {
                        if (j - len < 0) continue;
                        String ty = mv.typeWords.get(String.join(" ", ot.subList(j - len, j)));
                        if (ty == null || only != null && !only.equals(ty)) continue;
                        List<String> np = new ArrayList<>(ot.subList(j - len, j + 1));
                        if (!nps.contains(np)) nps.add(np);
                        break;
                    }
                }
            }
        }
        List<String> names = new ArrayList<>(), bodies = new ArrayList<>(), accepted = new ArrayList<>();
        boolean pluralPron = Set.of("they", "these", "those", "both", "their", "them").contains(pw);
        for (boolean poss : POSS.contains(pw) ? (pw.equals("her") ? new boolean[] {true, false} : new boolean[] {true}) : new boolean[] {false}) {
            if (!poss && !names.isEmpty()) break;
            for (List<String> np : nps) {
                List<String> nt = new ArrayList<>(t.subList(0, s));
                nt.addAll(np);
                if (poss) nt.add("'s");
                nt.addAll(t.subList(e, n));
                String body = D.text(nt), a = resolves(i, it, body);
                if (a == null && pluralPron) { List<String> ag = agree(nt, false); if (ag != null) { body = D.text(ag); a = resolves(i, it, body); } }
                if (a == null) continue;
                names.add(D.text(np) + (poss ? "'s" : ""));
                bodies.add(body);
                accepted.add(a);
            }
        }
        String spanText = D.text(t.subList(s, e));
        String what = "'" + spanText + "' is a pronoun; a reference must name its noun";
        if (names.size() == 1 && cfg.pronounAccept && Set.of("it", "its", "they", "their", "them").contains(pw)) {
            rewrites.add(new Rewrite(i + 1, it.body(), accepted.get(0), "pronoun"));
            lines[i] = it.head() + accepted.get(0);
            return true;
        }
        if (names.size() == 1) ldiags.add(new LDiag(i + 1, it.body(), "PRONOUN", what + ". Exactly one thing in scope fits here: write '" + names.get(0) + "' instead of '" + spanText + "'", "- " + bodies.get(0)));
        else if (names.size() > 1) ldiags.add(new LDiag(i + 1, it.body(), "PRONOUN", what + ". " + names.size() + " things in scope fit here: " + names
                + (pw.equals("both") ? "; write one line per thing" : "; name the one you mean"), "one of: " + String.join("  |  ", bodies)));
        else ldiags.add(new LDiag(i + 1, it.body(), "PRONOUN", what + ". Nothing in scope fits '" + spanText + "' in this clause", "name the thing by its type word ('the <type>', or '<type> <letter>')"));
        return true;
    }
    // ==== end (iii)

    // ==== (iv) tense and modality: stay rejected; the diagnostic names the present-tense form
    private static final String[][] TENSE = {
            {"has been", "is"}, {"have been", "is"}, {"had been", "is"}, {"will be", "is"}, {"would be", "is"}, {"should be", "is"}, {"must be", "is"}, {"can be", "is"}, {"could be", "is"},
            {"may be", "is"}, {"might be", "is"}, {"shall be", "is"}, {"is being", "is"}, {"was being", "is"},
            {"has become", "becomes"}, {"had become", "becomes"}, {"will become", "becomes"}, {"became", "becomes"},
            {"will have", "has"}, {"would have", "has"}, {"did not have", "does not have"}, {"did not", "does not"}, {"has never had a", "has no"}, {"has never had an", "has no"},
            {"was", "is"}, {"were", "is"}, {"had", "has"}, {"failed", "fails"}, {"occurred", "occurs"}, {"exceeded", "exceeds"}, {"equalled", "equals"}, {"equaled", "equals"},
            {"dropped", "drops"}, {"fell", "falls"}, {"rose", "rises"}};
    private static final Set<String> MODALS = Set.of("will", "would", "should", "must", "can", "could", "may", "might", "shall");
    private static final Set<String> ASPECT = Set.of("still", "already", "ever", "yet", "now", "currently");

    private boolean tense(int i, Item it, List<String> t) {
        List<String> out = new ArrayList<>(), said = new ArrayList<>();
        boolean negate = false, had = false;
        int n = t.size();
        outer:
        for (int k = 0; k < n; k++) {
            for (String[] e : TENSE) {
                String[] from = e[0].split(" ");
                if (k + from.length > n) continue;
                boolean eq = true;
                for (int q = 0; q < from.length; q++) if (!t.get(k + q).equals(from[q])) eq = false;
                if (!eq) continue;
                if (e[0].equals("had") && k > 0 && Set.of("has", "have").contains(t.get(k - 1))) continue;
                out.addAll(List.of(e[1].split(" ")));
                said.add("'" + e[1] + "' instead of '" + e[0] + "'");
                if (e[0].equals("had")) had = true;
                k += from.length - 1;
                continue outer;
            }
            String w = t.get(k);
            if (MODALS.contains(w) && k + 1 < n) {
                String sg = verbPl2Sg.get(t.get(k + 1));
                if (sg != null) { out.add(sg); said.add("'" + sg + "' instead of '" + w + " " + t.get(k + 1) + "'"); k++; }
                else said.add("leave out '" + w + "'");
                continue;
            }
            if (ASPECT.contains(w)) { said.add("leave out '" + w + "'"); continue; }
            if (w.equals("never")) { said.add("leave out 'never' and negate"); negate = true; continue; }
            if (w.equals("no") && k + 1 < n && t.get(k + 1).equals("longer")) { said.add("negate the clause instead of 'no longer'"); negate = true; k++; continue; }
            out.add(w);
        }
        if (said.isEmpty()) return false;
        String present = D.text(out);
        boolean parses = resolves(i, it, present) != null;
        String line = (negate ? "not: " : "") + present;
        ldiags.add(new LDiag(i + 1, it.body(), "TENSE", "clauses state what holds now, in the present tense, without modal or aspect words: write " + String.join(", ", said)
                + (had ? " (for the past: '<owner> has had a <thing> in <duration>')" : ""),
                parses ? "- " + line : "present-tense form '" + line + "' (the rest of the line still does not match a clause form)"));
        return true;
    }
    // ==== end (iv)

    // ==== C: three-class matching, as a normaliser in front of the exact matcher
    /** class 1: words that are never lemma-matched or dropped (only the closed equivalences below may replace them). */
    static final Set<String> CRITICAL = Set.of("over", "under", "more", "less", "fewer", "than", "least", "most", "at", "between", "before", "after", "within", "above", "below",
            "no", "not", "none", "never", "a", "an", "the", "another", "other", "same", "different", "exactly", "is", "are", "has", "have", "does", "do", "was", "were", "had", "did",
            "be", "been", "being", "will", "would", "should", "must", "can", "could", "may", "might", "shall", "and", "or", "if", "unless");
    static final String CONTRACTIONS = "(?i)\\b(is|are|does|do|has|have|was|were|did|would|should|could)n['’]t\\b";
    static final String[][] EQUIV = {
            {"more than or equal to", "at least"}, {"greater than or equal to", "at least"}, {"less than or equal to", "at most"}, {"fewer than or equal to", "at most"},
            {"no more than", "at most"}, {"not more than", "at most"}, {"no fewer than", "at least"}, {"no less than", "at least"}, {"not less than", "at least"}, {"not fewer than", "at least"},
            {"does not have any", "has no"}, {"does not have a", "has no"}, {"does not have an", "has no"}, {"does not have", "has no"},
            {"has not had any", "has had no"}, {"has not had a", "has had no"}, {"has not had an", "has had no"},
            {"is not equal to", "is not"}, {"fewer than", "less than"}, {"greater than", "more than"}};
    static final Set<String> IGNORABLE = Set.of("then", "also", "currently", "please");
    static final String[][] EVENT_AUX = {{"has", "been"}, {"have", "been"}, {"had", "been"}, {"is", "being"}, {"was"}, {"were"}, {"gets"}, {"got"}};

    String norm3(String body) {
        String s = body.replaceAll(CONTRACTIONS, "$1 not");
        List<String> t = new ArrayList<>(D.tokens(s));
        List<String> orig = D.tokens(body);
        // class 3: ignorable words
        t.removeIf(IGNORABLE::contains);
        int n = t.size();
        if (n > 2 && t.get(n - 2).equals("as") && t.get(n - 1).equals("well")) t = new ArrayList<>(t.subList(0, n - 2));
        // class 2: content words by lemma (never a word of the lexicon, never a critical word)
        Map<String, String> sub = new HashMap<>();
        for (AnnotatedToken a : D.annotated(s)) {
            String sf = a.surface().toLowerCase();
            if (vocab.contains(sf) || CRITICAL.contains(sf) || actionVerbs.contains(sf) || eventVerbs.contains(sf)) continue;
            String target = contentByLemma.get(lemmaOf(a));
            if (target != null && !target.equals("?")) sub.put(sf, target);
        }
        Set<Integer> substituted = new HashSet<>();
        for (int k = 0; k < t.size(); k++) {
            String target = sub.get(t.get(k));
            if (target == null || actionVerbs.contains(target) && k != 0) continue;
            t.set(k, target);
            substituted.add(k);
        }
        // event verbs: auxiliaries of tense and aspect do not change which event it is
        for (int k = 1; k < t.size(); k++) {
            String w = t.get(k);
            if (passiveEventVerbs.contains(w)) {
                for (String[] aux : EVENT_AUX) {
                    if (k - aux.length < 0 || !t.subList(k - aux.length, k).equals(List.of(aux))) continue;
                    for (int q = 0; q < aux.length; q++) t.remove(k - aux.length);
                    t.add(k - aux.length, "is");
                    break;
                }
            } else if (eventVerbs.contains(w) && substituted.contains(k) && Set.of("has", "have", "had").contains(t.get(k - 1))) {
                t.remove(k - 1);
            }
        }
        // class 1: closed equivalence sets
        for (String[] e : EQUIV) {
            List<String> from = List.of(e[0].split(" "));
            for (int k = 0; k + from.size() <= t.size(); k++) {
                if (!t.subList(k, k + from.size()).equals(from)) continue;
                for (int q = 0; q < from.size(); q++) t.remove(k);
                t.addAll(k, List.of(e[1].split(" ")));
            }
        }
        return t.equals(orig) ? null : D.text(t);
    }
    // ==== end C

    // ==== D: typed-constituent fallback for attribute statements
    static final Set<String> GLUE = Set.of("has", "is", "of", "the", "a", "an", "with", "in", "coloured", "colored", "colour", "color", "type", "kind", "state", "there", "'s");
    static final Set<String> PREDICATE = Set.of("has", "is", "with", "in");
    static final Set<String> ATTR_CRITICAL = Set.of("not", "no", "never", "none", "over", "under", "more", "less", "least", "most", "between", "before", "after", "within", "or", "and", "if", "unless",
            "second", "seconds", "minute", "minutes", "hour", "hours", "day", "days", "week", "weeks", "month", "months", "year", "years");

    String attr(String body) {
        List<String> t = D.tokens(body);
        int n = t.size();
        for (String w : t) if (ATTR_CRITICAL.contains(w) || w.matches("[$\\d].*")) return null;
        boolean[] used = new boolean[n];
        List<String> ref = null;
        String type = null;
        int refs = 0;
        for (int k = 0; k < n; k++) {
            for (int len = 3; len >= 1; len--) {
                if (k + len > n) continue;
                String ty = mv.typeWords.get(String.join(" ", t.subList(k, k + len)));
                if (ty == null) continue;
                int s = k, e = k + len;
                boolean label = e < n && t.get(e).startsWith("#"), art = k > 0 && Set.of("the", "a", "an").contains(t.get(k - 1));
                if (!label && !art) break;
                if (label) e++;
                if (art) s--;
                refs++;
                ref = new ArrayList<>(t.subList(s, e));
                type = ty;
                for (int q = s; q < e; q++) used[q] = true;
                k = e - 1;
                break;
            }
        }
        if (refs != 1) { if (refs > 1) attrNote = "an attribute statement names exactly one thing; this line names " + refs; return null; }
        EntV ent = mv.ents.get(type);
        List<String> value = null;
        List<PropV> cands = new ArrayList<>();
        int values = 0;
        for (int k = 0; k < n; k++) {
            if (used[k]) continue;
            for (int len = 2; len >= 1; len--) {
                if (k + len > n) continue;
                String ph = String.join(" ", t.subList(k, k + len));
                List<PropV> hit = new ArrayList<>();
                for (PropV p : ent.props().values()) if (p.kind().equals("ENUM") && mv.enums.get(p.cls()).contains(ph)) hit.add(p);
                if (hit.isEmpty()) continue;
                values++;
                value = new ArrayList<>(t.subList(k, k + len));
                cands = hit;
                for (int q = k; q < k + len; q++) used[q] = true;
                k += len - 1;
                break;
            }
        }
        if (values != 1) return null;
        List<String> evidence = new ArrayList<>();
        boolean predicate = false;
        for (int k = 0; k < n; k++) {
            if (used[k]) continue;
            String w = t.get(k);
            if (PREDICATE.contains(w)) predicate = true;
            if (GLUE.contains(w)) continue;
            boolean nameWord = false;
            for (PropV p : ent.props().values()) if (List.of(p.phrase().split(" ")).contains(w)) nameWord = true;
            evidence.add(nameWord ? w : D.singular(w));
        }
        if (cfg.attrNeedsPredicate && !predicate) return null;
        PropV chosen = null;
        String v = String.join(" ", value);
        if (evidence.isEmpty()) {
            if (cands.size() > 1) { attrNote = "'" + v + "' could be the " + String.join(" or the ", cands.stream().map(PropV::phrase).toList()) + " of a " + ent.word() + ": name the property"; return null; }
            chosen = cands.get(0);
        } else {
            List<PropV> named = new ArrayList<>();
            for (PropV p : ent.props().values()) if (List.of(p.phrase().split(" ")).containsAll(evidence)) named.add(p);
            if (named.isEmpty()) return null;
            List<PropV> both = new ArrayList<>(named);
            both.retainAll(cands);
            if (both.size() != 1) {
                if (both.isEmpty()) attrNote = "'" + v + "' is not a value of " + named.stream().map(PropV::phrase).toList() + " of a " + ent.word() + "; it is a value of " + cands.stream().map(PropV::phrase).toList();
                return null;
            }
            chosen = both.get(0);
        }
        List<String> out = new ArrayList<>(ref);
        out.add("'s");
        out.addAll(List.of(chosen.phrase().split(" ")));
        out.add("is");
        out.addAll(value);
        return D.text(out);
    }
    // ==== end D

    // ---------- ambiguity: distinct trees of a clause over the line as written and every variant ----------

    private Set<String> treesOf(int i, String head, String body) {
        String[] c = lines.clone();
        c[i] = head + body;
        D.collect(true);
        D.check(String.join("\n", c), mv, v21);
        String key = D.text(D.tokens(body));
        int skip = 0;
        for (int j = 0; j < i; j++) { Item o = item(c[j]); if (o != null && D.text(D.tokens(o.body())).equals(key)) skip++; }
        Set<String> out = new LinkedHashSet<>();
        for (D.Stat s : D.stats()) if (s.text().equals(key) && skip-- == 0) out.addAll(s.trees());
        D.collect(false);
        return out;
    }

    /** {clauses, >1 as written, >1 with agreement variants, >1 with three-class too, >1 with the attribute fallback too}; detail gets the cases. */
    int[] ambiguity(String text, List<String> detail) {
        lines = text.split("\n", -1);
        int[] r = new int[5];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = noise(lines[i]);
            Item it = item(lines[i]);
            if (it == null) continue;
            r[0]++;
            Set<String> trees = treesOf(i, it.head(), it.body());
            if (trees.size() > 1) r[1]++;
            List<String> t = D.tokens(it.body());
            List<String> a = agree(t, false);
            if (a != null) trees.addAll(treesOf(i, it.head(), D.text(a)));
            if (trees.size() > 1) r[2]++;
            String n3 = norm3(it.body());
            if (n3 != null) {
                trees.addAll(treesOf(i, it.head(), n3));
                List<String> a2 = agree(D.tokens(n3), false);
                if (a2 != null) trees.addAll(treesOf(i, it.head(), D.text(a2)));
            }
            if (trees.size() > 1) r[3]++;
            // the fallback only runs when no shape matched, so its tree competes only with other fallback trees
            if (trees.isEmpty()) {
                String x = attr(it.body());
                if (x != null) trees.addAll(treesOf(i, it.head(), x));
                if (n3 != null && (x = attr(n3)) != null) trees.addAll(treesOf(i, it.head(), x));
            }
            if (trees.size() > 1) { r[4]++; detail.add("`" + it.body() + "` -> " + trees); }
        }
        return r;
    }
}
