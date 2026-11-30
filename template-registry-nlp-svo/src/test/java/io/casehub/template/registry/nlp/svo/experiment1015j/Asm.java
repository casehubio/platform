package io.casehub.template.registry.nlp.svo.experiment1015j;

import io.casehub.template.registry.nlp.svo.experiment1015j.Aliases;
import io.casehub.template.registry.nlp.svo.experiment1015j.B;
import io.casehub.template.registry.nlp.svo.experiment1015j.B.M;
import io.casehub.template.registry.nlp.svo.experiment1015j.Chk;
import io.casehub.template.registry.nlp.svo.experiment1015j.Chk.Ev;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Atom;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Item;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.K;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Tgt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY (#1015 round 10): type-driven assembly (exp3/assembler/concept.md).
 * <p>
 * A statement is classified word by word (Lx); any UNKNOWN word rejects. The typed pieces are assembled into every reading
 * the data model allows: every attachment of a property or state word to a thing whose type has it, every relation of the
 * model between two things (an inverse pair counting once; a relation word, when present, must be the one used), every
 * referent of a pronoun and of a `the` with no antecedent (context or a related thing), every elided subject, every meaning of a
 * phrase with several. Each reading is rendered as canonical outline lines and checked by L0 (Chk), which does the typing;
 * the statement is accepted iff exactly one distinct normalised tree results and no reading is ambiguous to the checker.
 * <p>
 * A failure marked "!" is a construct whose rival readings are not generated: it rejects the whole statement. A failure
 * without "!" only means that the reading being built has no tree.
 */
final class Asm {

    static final int MAX_MEANINGS = 64, MAX_STATES = 400;

    record Result(String outcome, int readings, int candidates, String classes, String unknown, String canon, String fp, String norm, String diag, List<String> trace) {}

    static final class Fail extends RuntimeException {
        Fail(String m) { super(m, null, false, false); }
        boolean fatal() { return getMessage().startsWith("!"); }
    }

    // ------------------------------------------------------------------ parse objects

    /** a non-glue atom with the glue words that precede it. */
    record A(Atom a, List<String> pre, String surface) {
        K k() { return a.k(); }
        String op() { return a.op(); }
        boolean preHas(String... ws) { for (String w : ws) if (pre.contains(w)) return true; return false; }
    }

    static final Set<String> VERBS = Set.of("is", "are", "has", "have", "does", "do");
    static final Set<String> REL = Set.of("that", "which", "who", "whose", "where");
    static final Set<String> PRONP = Set.of("its", "his", "her", "their");

    enum TK { NP, PROP, VAL, LIT, AGG, SEL, OP }

    /** a term of a conjunct. */
    static final class T {
        TK tk;
        A head;
        List<A> mods = new ArrayList<>();
        String det = "";        // INDEF, DEF, BARE, PRON, SUBJPRON
        String label;
        T poss;                 // possessor term (`X's`, `of X`)
        boolean pronPoss;       // possessed by a pronoun (its, his, her, their, whose)
        boolean neg;            // NP: no / without / not any
        String quantOp; int quantN;
        boolean afterCopula;
        A aggOp; T coll; A aggProp;
        boolean oneOf;          // NP: `one of X's Ys`
        boolean relVerb;        // OP: a relation word between two noun phrases (`Mark works for Acme`)
        A pairVal;              // PROP: a state word written before it (`brown hair`)
        List<String> firstPre = List.of();
        public String toString() {
            return tk + "(" + (head == null ? "" : head.surface()) + (mods.isEmpty() ? "" : " mods=" + mods.size()) + (det.isEmpty() ? "" : " " + det) + (poss != null ? " poss=" + poss : "") + (pronPoss ? " pron" : "")
                    + (neg ? " NEG" : "") + (quantOp != null ? " " + quantOp + " " + quantN : "") + (afterCopula ? " cop" : "") + (aggOp != null ? " agg=" + aggOp.op() + " coll=" + coll + (aggProp == null ? "" : " prop=" + aggProp.surface()) : "") + ")";
        }
    }

    // ------------------------------------------------------------------ state

    static final int ROOT = 0, HAS = 1, PATH = 2, SEL = 3, COLL = 4;

    /** a thing of a reading. */
    static final class Th {
        int id; String type; String label; String name; int mode; int owner = -1; String word; boolean occurs; String event; int block = -1;
        String quantOp; int quantN; String aggOp; String aggProp; String selOp;
        List<String> mods = new ArrayList<>();
        List<String> filters = new ArrayList<>();
        List<String> filterLines = new ArrayList<>();   // the same filters as clause lines (for a `none of` block)
        String window;
        boolean plural;
        Th copy() {
            Th t = new Th();
            t.filterLines = new ArrayList<>(filterLines);
            t.id = id; t.type = type; t.label = label; t.name = name; t.mode = mode; t.owner = owner; t.word = word; t.occurs = occurs; t.event = event; t.block = block;
            t.quantOp = quantOp; t.quantN = quantN; t.aggOp = aggOp; t.aggProp = aggProp; t.selOp = selOp; t.mods = new ArrayList<>(mods); t.filters = new ArrayList<>(filters);
            t.window = window; t.plural = plural;
            return t;
        }
    }

    /** a negation block (`none of: all of: ...`, written as one line where a canonical one-line form exists); neg = its negated thing. */
    record Blk(int id, int parent, int neg) {}

    record Ln(int block, String tpl) {}

    static final class St {
        List<Th> th = new ArrayList<>();
        List<Ln> lines = new ArrayList<>();
        List<Blk> blocks = new ArrayList<>();
        Map<String, Integer> names = new LinkedHashMap<>();
        int sentStart, elided = -1, conjStart;
        int[] termTh, termOwner;
        Tgt[] termPropT;
        Set<Integer> negUsed = new LinkedHashSet<>();
        St copy() {
            St s = new St();
            s.negUsed = new LinkedHashSet<>(negUsed);
            for (Th t : th) s.th.add(t.copy());
            s.lines = new ArrayList<>(lines);
            s.blocks = new ArrayList<>(blocks);
            s.names = new LinkedHashMap<>(names);
            s.sentStart = sentStart; s.elided = elided; s.conjStart = conjStart;
            s.termTh = termTh == null ? null : termTh.clone();
            s.termOwner = termOwner == null ? null : termOwner.clone();
            s.termPropT = termPropT == null ? null : termPropT.clone();
            return s;
        }
        Th t(int id) { return th.get(id); }
        Th add(String type) { Th x = new Th(); x.id = th.size(); x.type = type; th.add(x); return x; }
        boolean negThing(Th x) { for (Blk b : blocks) if (b.neg() == x.id) return true; return false; }
    }

    // ------------------------------------------------------------------ entry

    static Result run(M m, String text, Aliases al, boolean trace) { return run(m, text, al, trace, false, null); }

    /**
     * Round 11: fix = the FIX stage's assembler changes (safety-rules.md sections 2 and 4); verify = a check applied to every
     * candidate tree that L0 accepts (CONS and / or FIX tree checks): it returns null to keep the reading or the reason it is
     * discarded. A discarded reading does not count; the statement is accepted iff exactly one reading remains.
     */
    static Result run(M m, String text, Aliases al, boolean trace, boolean fix, java.util.function.Function<String, String> verify) {
        Lx           lx      = Lx.of(m, al, fix);
        List<Item>   items   = lx.classify(text);
        String       classes = Lx.classes(items);
        List<String> unk     = Lx.unknown(items);
        List<String> tr      = new ArrayList<>();
        if (!unk.isEmpty()) return new Result("REJECT", 0, 0, classes, String.join(",", unk), "-", "-", "-", "unknown: " + String.join(", ", unk), tr);
        List<List<Atom>> combos = new ArrayList<>();
        combos.add(new ArrayList<>());
        for (Item it : items) {
            List<List<Atom>> next = new ArrayList<>();
            for (List<Atom> c : combos) for (Atom a : it.alts()) { List<Atom> n = new ArrayList<>(c); n.add(a); next.add(n); }
            combos = next;
            if (combos.size() > MAX_MEANINGS) return new Result("REJECT", 0, 0, classes, "-", "-", "-", "-", "meaning cap: more than " + MAX_MEANINGS + " combinations of meanings", tr);
        }
        Asm asm = new Asm(m, lx, fix);
        Map<String, String> discarded = new LinkedHashMap<>();
        Map<String, String[]> fps = new LinkedHashMap<>();
        List<String> amb = new ArrayList<>();
        Set<String> fatal = new LinkedHashSet<>(), whyNot = new LinkedHashSet<>();
        int cands = 0;
        Set<String> seen = new LinkedHashSet<>();
        for (List<Atom> combo : combos) {
            if (Thread.currentThread().isInterrupted()) throw new Fail("!interrupted");
            List<St> sts;
            try {
                sts = asm.assemble(items, combo, tr, trace);
            } catch (Fail f) {
                (f.fatal() ? fatal : whyNot).add(f.fatal() ? f.getMessage().substring(1) : f.getMessage());
                if (trace) tr.add("meaning combination: " + f.getMessage());
                continue;
            }
            for (St s : sts) {
                List<String> lines;
                try { lines = asm.render(s); } catch (Fail f) {
                    (f.fatal() ? fatal : whyNot).add(f.fatal() ? f.getMessage().substring(1) : f.getMessage());
                    if (trace) tr.add("not rendered: " + f.getMessage());
                    continue;
                }
                String key = String.join(" | ", lines);
                if (!seen.add(key)) continue;
                cands++;
                Ev e = Chk.eval(m, lines);
                if (trace) tr.add("candidate `" + key + "` -> " + e.status() + " " + (e.fp() == null ? e.diag() : e.fp() + " " + e.norm()));
                if (e.ambiguous()) amb.add("`" + key + "`: " + e.diag());
                else if (e.accepted()) fps.putIfAbsent(e.fp(), new String[] {e.canon(), e.norm()});
                else whyNot.add(e.diag());
            }
        }
        // round 11: the verifier (CONS, FIX tree checks) judges the one reading that would be accepted. A reading it fails still
        // counts as a reading: the verifier only ever turns an accept into a reject, never an ambiguity into an accept
        if (fatal.isEmpty() && amb.isEmpty() && fps.size() == 1 && verify != null) {
            var e = fps.entrySet().iterator().next();
            String why = verify.apply(e.getValue()[1]);
            if (why != null) { discarded.put(e.getKey(), why + " `" + e.getValue()[0] + "`"); fps.clear(); }
        }
        String dd = discarded.isEmpty() ? "" : " || discarded: " + String.join(" ;; ", discarded.values());
        if (!fatal.isEmpty()) return new Result("REJECT", 0, cands, classes, "-", "-", "-", "-", "not assembled: " + String.join("; ", fatal) + dd, tr);
        if (!amb.isEmpty() || fps.size() > 1) {
            List<String> rs = new ArrayList<>();
            for (var e : fps.entrySet()) rs.add(e.getKey() + " `" + e.getValue()[0] + "`");
            rs.addAll(amb);
            return new Result("REJECT", Math.max(2, fps.size() + amb.size()), cands, classes, "-", "-", "-", "-", "ambiguous: " + String.join(" || ", rs) + dd, tr);
        }
        if (fps.size() == 1) {
            var e = fps.entrySet().iterator().next();
            return new Result("ACCEPT", 1, cands, classes, "-", e.getValue()[0], e.getKey(), e.getValue()[1], "candidates " + cands + dd, tr);
        }
        if (!discarded.isEmpty()) return new Result("REJECT", 1, cands, classes, "-", "-", "-", "-", "the reading is discarded:" + dd.substring(" || discarded:".length()), tr);
        List<String> w = new ArrayList<>(whyNot);
        String why = w.isEmpty() ? "no reading" : String.join("; ", w.subList(0, Math.min(3, w.size())));
        return new Result("REJECT", 0, cands, classes, "-", "-", "-", "-", (cands == 0 ? "no reading assembled: " : "no candidate accepted by L0: ") + why, tr);
    }

    // ------------------------------------------------------------------ the model as relations

    final M  m;
    final Lx lx;

    /** round 11 FIX: the assembler changes of safety-rules.md sections 2 and 4 (off: round 10 behaviour exactly). */
    final boolean fix;

    Asm(M m, Lx lx) { this(m, lx, false); }

    Asm(M m, Lx lx, boolean fix) { this.m = m; this.lx = lx; this.fix = fix; }

    /** FIX 4: names whose type the statement states (filled per meaning combination by {@link #stateNames}). */
    final Map<String, String> nameType = new LinkedHashMap<>();

    private static final Set<String> SENT_END = Set.of(".", ";", "!", "|");

    private String namingType(Atom a) {
        if (a.k() != K.NOUN || a.plural() || relOnly(a)) return null;
        String ty = a.t().get(0).type();
        return m.naming.containsKey(ty) ? ty : null;
    }

    private void stateName(String name, String type) {
        String old = nameType.put(name, type);
        if (old != null && !old.equals(type)) throw new Fail("!two types stated for the name " + name);
    }

    /**
     * FIX 4: the forms that state a name's type: `Globex is a company` (a sentence of its own), `the pet Max` / `pet "Max"` /
     * `the person named Iris`, and the apposition `Max, a pet, ...` (whose items are returned, to be dropped: an apposition
     * types the name, it does not introduce a second thing).
     */
    private Set<Integer> stateNames(List<Item> items, List<Atom> combo) {
        nameType.clear();
        Set<Integer> skip = new LinkedHashSet<>();
        int n = items.size();
        for (int i = 0; i < n; i++) {
            Atom a = combo.get(i);
            String low = items.get(i).surface().toLowerCase();
            if (a.k() == K.LIT && "name".equals(a.lk())) {
                String name = items.get(i).surface();
                // apposition
                if (i + 3 < n && items.get(i + 1).surface().equals(",")) {
                    int j = i + 2;
                    if (combo.get(j).k() == K.GLUE && List.of("a", "an", "the").contains(items.get(j).surface().toLowerCase())) j++;
                    String ty = j < n ? namingType(combo.get(j)) : null;
                    if (ty != null && (j + 1 == n || items.get(j + 1).surface().equals(",") || SENT_END.contains(items.get(j + 1).surface()))) {
                        stateName(name, ty);
                        for (int q = i + 1; q <= j; q++) skip.add(q);
                        if (j + 1 < n && items.get(j + 1).surface().equals(",")) skip.add(j + 1);
                        continue;
                    }
                }
                // `Globex is a company.` as a sentence of its own
                boolean start = i == 0 || SENT_END.contains(items.get(i - 1).surface());
                if (start && i + 3 < n && items.get(i + 1).surface().equalsIgnoreCase("is") && List.of("a", "an").contains(items.get(i + 2).surface().toLowerCase())) {
                    String ty = namingType(combo.get(i + 3));
                    if (ty != null && (i + 4 == n || SENT_END.contains(items.get(i + 4).surface()))) stateName(name, ty);
                }
                continue;
            }
            String ty = namingType(a);
            if (ty == null || i + 1 >= n) continue;
            int ni = i + 1;
            if (List.of("named", "called").contains(items.get(ni).surface().toLowerCase()) && combo.get(ni).k() == K.PROP && ni + 1 < n) ni++;
            Atom nx = combo.get(ni);
            if (nx.k() == K.LIT && "name".equals(nx.lk())) stateName(items.get(ni).surface(), ty);
            else if (nx.k() == K.LIT && "text".equals(nx.lk())) stateName(items.get(ni).surface().replace("\"", ""), ty);
        }
        return skip;
    }

    String word(String type) { String w = m.word.get(type); return w == null ? type.toLowerCase() : w; }

    String pluralWord(String type) {
        for (var e : m.typePlurals.entrySet()) if (e.getValue().equals(type)) return e.getKey();
        return B.plural(word(type));
    }

    boolean hasProp(String type, String phrase) { Map<String, String[]> p = m.props.get(type); return p != null && p.containsKey(phrase); }

    String propKind(String type, String phrase) { return m.props.get(type).get(phrase)[0]; }

    boolean isEvent(String type) { return Boolean.TRUE.equals(m.event.get(type)); }

    boolean oneDate(String type) {
        int n = 0;
        for (String[] p : m.props.get(type).values()) if (p[0].equals("DATE")) n++;
        return n == 1;
    }

    record Rel(String key, String owner, String target, String kind) {
        String prop() { return key.substring(key.indexOf('.') + 1); }
    }

    /**
     * The relations of the model between two types. When exactly one property leads each way, the two are one relation
     * (an inverse pair) and are returned as one group; otherwise every property is a relation of its own.
     */
    List<List<Rel>> relations(String a, String b) {
        List<Rel> all = new ArrayList<>(), ab = new ArrayList<>(), ba = new ArrayList<>();
        for (var e : lx.rel.entrySet()) {
            String[] v = e.getValue();
            if ((v[0].equals(a) && v[1].equals(b)) || (v[0].equals(b) && v[1].equals(a))) {
                Rel r = new Rel(e.getKey(), v[0], v[1], v[2]);
                all.add(r);
                (v[0].equals(a) ? ab : ba).add(r);
            }
        }
        List<List<Rel>> out = new ArrayList<>();
        if (!a.equals(b) && ab.size() == 1 && ba.size() == 1) { out.add(List.of(ab.get(0), ba.get(0))); return out; }
        for (Rel r : all) out.add(List.of(r));
        return out;
    }

    // ------------------------------------------------------------------ one meaning combination

    List<St> assemble(List<Item> items, List<Atom> combo, List<String> tr, boolean trace) {
        List<List<List<A>>> sentences = new ArrayList<>();
        List<List<A>> conj = new ArrayList<>();
        List<A> cur = new ArrayList<>();
        List<String> pre = new ArrayList<>();
        Set<Integer> skip = fix ? stateNames(items, combo) : Set.of();
        for (int i = 0; i < items.size(); i++) {
            if (skip.contains(i)) continue;
            Atom a = combo.get(i);
            String s = items.get(i).surface();
            String low = s.toLowerCase();
            if (a.k() == K.GLUE) {
                if (List.of(".", ";", "!", "|").contains(low)) { flush(cur, conj); flushS(conj, sentences); pre = new ArrayList<>(); continue; }
                if (low.equals(",")) { flush(cur, conj); pre = new ArrayList<>(); continue; }
                pre.add(low);
                continue;
            }
            if (a.k() == K.CONN && a.op().equals("and")) {
                if (betweenOpen(cur) || sameAhead(items, combo, i)) { cur.add(new A(a, pre, s)); pre = new ArrayList<>(); continue; }
                flush(cur, conj);
                pre = new ArrayList<>();
                continue;
            }
            // a leading `all of:` is the conjunction every item already is (schema group keyword)
            if (a.k() == K.CONN && a.op().equals("allof") && i == 0) continue;
            if (a.k() == K.CONN) throw new Fail("!construct outside the assembler: `" + low + "`");
            if (a.k() == K.QUESTION) throw new Fail("!construct outside the assembler: question");
            cur.add(new A(a, pre, s));
            pre = new ArrayList<>();
        }
        flush(cur, conj);
        flushS(conj, sentences);
        if (sentences.isEmpty()) throw new Fail("!nothing to assemble");
        List<St> sts = new ArrayList<>();
        sts.add(new St());
        for (List<List<A>> sent : sentences) {
            for (St s : sts) s.sentStart = s.th.size();
            List<List<T>> chunks = new ArrayList<>();
            for (List<A> c : sent) chunks.add(chunk(c));
            // `is not suspended and active`: a negation followed by a verbless coordinated part has two scopes; the wide one is not generated
            for (int ci = 0; ci + 1 < chunks.size(); ci++) if (negates(chunks.get(ci)) && verbless(chunks.get(ci + 1)))
                throw new Fail("!a negation followed by a coordinated part without its own verb (scope not assembled)");
            for (int ci = 0; ci < sent.size(); ci++) {
                List<T> terms = chunks.get(ci);
                if (trace) tr.add("conjunct " + ci + ": " + terms);
                List<St> out = new ArrayList<>();
                List<String> errs = new ArrayList<>();
                for (St s : sts) {
                    try { out.addAll(conjunct(s, terms, ci, sent.get(ci))); }
                    catch (Fail f) { if (f.fatal()) throw f; errs.add(f.getMessage()); }
                }
                if (out.size() > MAX_STATES) throw new Fail("!candidate cap: more than " + MAX_STATES + " partial readings");
                sts = out;
                if (sts.isEmpty()) throw new Fail("no reading of `" + text(sent.get(ci)) + "`" + (errs.isEmpty() ? "" : ": " + errs.get(0)));
            }
        }
        return sts;
    }

    private boolean negates(List<T> terms) {
        for (T t : terms) if (isOp(t, K.NEG) || (t.tk == TK.NP && t.neg)) return true;
        return false;
    }

    /** a coordinated part that continues the previous predicate without a verb, subject or relative pronoun of its own. */
    private static boolean verbless(List<T> terms) {
        if (terms.isEmpty()) return false;
        T f = terms.get(0);
        if (hasVerb(f.firstPre) || relBefore(f.firstPre) || f.firstPre.contains("there") || f.det.equals("SUBJPRON")) return false;
        if (f.poss != null || f.pronPoss) return false;
        if (f.tk == TK.NP && terms.size() > 1 && hasVerb(terms.get(1).firstPre)) return false;
        return true;
    }

    static String text(List<A> as) { StringBuilder sb = new StringBuilder(); for (A a : as) { if (sb.length() > 0) sb.append(' '); sb.append(a.surface()); } return sb.toString(); }

    private static void flush(List<A> cur, List<List<A>> conj) { if (!cur.isEmpty()) { conj.add(new ArrayList<>(cur)); cur.clear(); } }

    private static void flushS(List<List<A>> conj, List<List<List<A>>> sentences) { if (!conj.isEmpty()) { sentences.add(new ArrayList<>(conj)); conj.clear(); } }

    private static boolean betweenOpen(List<A> cur) {
        int n = cur.size();
        return n >= 2 && cur.get(n - 2).k() == K.BETWEEN && cur.get(n - 1).k() == K.LIT;
    }

    /** `X and Y have the same / different P`: same / different within a few words after the `and`, no other operator between. */
    private static boolean sameAhead(List<Item> items, List<Atom> combo, int i) {
        for (int j = i + 1; j < items.size() && j <= i + 8; j++) {
            Atom a = combo.get(j);
            if (a.k() == K.SAMEP) return true;
            if (a.k() == K.CONN || a.k() == K.CMP || a.k() == K.NEG || a.k() == K.PROP || a.k() == K.VALUE) return false;
            String s = items.get(j).surface().toLowerCase();
            if (List.of(".", ";", ",", "|").contains(s)) return false;
        }
        return false;
    }

    // ------------------------------------------------------------------ chunking a conjunct into terms

    List<T> chunk(List<A> as) {
        List<T> seq = new ArrayList<>();
        int i = 0, n = as.size(), oneOf = -1;
        List<String> oneOfPre = List.of();
        while (i < n) {
            A x = as.get(i);
            // a subject pronoun (he / she / it) before the verb stands for an earlier thing
            int pi = Math.max(x.pre().indexOf("he"), Math.max(x.pre().indexOf("she"), x.pre().indexOf("it")));
            if (pi >= 0) {
                boolean verbAfter = false;
                for (int q = pi + 1; q < x.pre().size(); q++) if (VERBS.contains(x.pre().get(q))) verbAfter = true;
                if (verbAfter || x.k() == K.NEG || x.k() == K.CMP || x.k() == K.CHG || x.k() == K.JUST || x.k() == K.HASHAD) {
                    T p = new T(); p.tk = TK.NP; p.det = "SUBJPRON"; p.firstPre = new ArrayList<>(x.pre().subList(0, pi + 1)); seq.add(p);
                } else throw new Fail("!pronoun `" + x.pre().get(pi) + "` in this position");
            }
            switch (x.k()) {
                case NEG -> {
                    String op = x.op();
                    if (op.equals("none")) {
                        // `none of X's Ys` = no Y of X
                        T part = partitive(as, i + 1);
                        if (part == null) throw new Fail("!construct outside the assembler: `" + x.surface() + "`");
                        part.neg = true;
                        part.firstPre = new ArrayList<>(x.pre());
                        seq.add(part);
                        i = i + 1 + partLen;
                        continue;
                    }
                    if (op.equals("never")) throw new Fail("!construct outside the assembler: `" + x.surface() + "`");
                    int j = i + 1;
                    boolean any = j < n && as.get(j).k() == K.QW && as.get(j).op().equals("any");
                    if (any) j++;
                    boolean npNext = j < n && startsNP(as, j);
                    boolean hasVerb = j < n && as.get(j).preHas("has", "have");
                    if (npNext && (op.equals("no") || op.equals("without") || (op.equals("not") && (any || hasVerb)))) {
                        List<String> p = new ArrayList<>(x.pre());
                        if (any) p.addAll(as.get(i + 1).pre());
                        T np = np(as, j, p);
                        np.neg = true;
                        seq.add(np);
                        i = j + npLen(as, j);
                        continue;
                    }
                    if (any) throw new Fail("!`not any` before " + (j < n ? as.get(j).surface() : "nothing"));
                    if (op.equals("no") || op.equals("without")) throw new Fail("!`" + x.surface() + "` not before a thing");
                    seq.add(op(x));
                    i++;
                }
                case QW -> {
                    // `one of X's Ys`: one thing among X's Ys (an X that has a Y)
                    if (!x.op().equals("oneof") || oneOf >= 0) throw new Fail("!construct outside the assembler: `" + x.surface() + "`");
                    oneOf = seq.size();
                    oneOfPre = x.pre();
                    i++;
                }
                case CMP -> {
                    if (!x.a().postfix() && i + 2 < n && isNum(as.get(i + 1)) && as.get(i + 2).pre().contains("of")) {
                        // `at least 3 of the customer's invoices`
                        T part = partitive(as, i + 2);
                        if (part != null) {
                            quant(part, x.op(), Integer.parseInt(as.get(i + 1).a().lv()));
                            part.firstPre = new ArrayList<>(x.pre());
                            seq.add(part);
                            i = i + 2 + partLen;
                            continue;
                        }
                    }
                    if (!x.a().postfix() && i + 2 < n && isNum(as.get(i + 1)) && startsNP(as, i + 2) && pluralNP(as, i + 2) && as.get(i + 2).pre().isEmpty()) {
                        T np = np(as, i + 2, x.pre());
                        quant(np, x.op(), Integer.parseInt(as.get(i + 1).a().lv()));
                        seq.add(np);
                        i = i + 2 + npLen(as, i + 2);
                        continue;
                    }
                    if (x.a().postfix()) throw new Fail("!`" + x.surface() + "` not after a number");
                    seq.add(op(x));
                    i++;
                }
                case LIT -> {
                    String lk = x.a().lk();
                    if (i + 1 < n && as.get(i + 1).k() == K.CMP && as.get(i + 1).a().postfix()) {
                        A po = as.get(i + 1);
                        if (lk.equals("num") && i + 2 < n && as.get(i + 2).pre().contains("of")) {
                            // `three or more of the customer's invoices`
                            T part = partitive(as, i + 2);
                            if (part != null) {
                                quant(part, po.op(), Integer.parseInt(x.a().lv()));
                                part.firstPre = new ArrayList<>(x.pre());
                                seq.add(part);
                                i = i + 2 + partLen;
                                continue;
                            }
                        }
                        if (lk.equals("num") && i + 2 < n && startsNP(as, i + 2) && pluralNP(as, i + 2)) {
                            T np = np(as, i + 2, x.pre());
                            quant(np, po.op(), Integer.parseInt(x.a().lv()));
                            seq.add(np);
                            i = i + 2 + npLen(as, i + 2);
                            continue;
                        }
                        T t = op(new A(po.a(), x.pre(), po.surface()));
                        seq.add(t);
                        T l = new T(); l.tk = TK.LIT; l.head = x; seq.add(l);
                        i += 2;
                        continue;
                    }
                    if (lk.equals("num") && i + 1 < n && startsNP(as, i + 1) && pluralNP(as, i + 1) && as.get(i + 1).pre().isEmpty())
                        throw new Fail("!a bare count (`" + x.surface() + " " + as.get(i + 1).surface() + "`): at least, at most or exactly?");
                    if (lk.equals("name") || lk.equals("label")) {
                        T np = np(as, i, List.of());
                        possessive(seq, np, x);
                        seq.add(np);
                        i += npLen(as, i);
                        continue;
                    }
                    T t = new T(); t.tk = TK.LIT; t.head = x; t.firstPre = x.pre(); seq.add(t);
                    i++;
                }
                case VALUE, NOUN -> {
                    // FIX 4: `the pet Max`, `pet "Max"`, `the person named Iris`: a named thing whose type is stated
                    if (fix && x.k() == K.NOUN && !relOnly(x.a()) && !x.a().plural() && m.naming.containsKey(x.a().t().get(0).type()) && i + 1 < n) {
                        int ni = i + 1;
                        if (as.get(ni).k() == K.PROP && List.of("named", "called").contains(as.get(ni).surface().toLowerCase()) && as.get(ni).pre().isEmpty() && ni + 1 < n) ni++;
                        A nx = as.get(ni);
                        if (nx.pre().isEmpty() && nx.k() == K.LIT && ("name".equals(nx.a().lk()) || "text".equals(nx.a().lk()))) {
                            String nm = "text".equals(nx.a().lk()) ? nx.surface().replace("\"", "") : nx.surface();
                            A nameA = new A(new Atom(K.LIT, 'L', null, List.of(), false, "name", nm, false, false), List.of(), nm);
                            T np = new T(); np.tk = TK.NP; np.head = nameA; np.firstPre = new ArrayList<>(x.pre());
                            det(np, x.pre());
                            possessive(seq, np, x);
                            seq.add(np);
                            i = ni + 1;
                            continue;
                        }
                    }
                    // FIX 2.3: after a possessive, a kind word introduces a new related thing (`Mark's dog`, `Mark's black dog`)
                    if (fix && x.k() == K.VALUE && x.pre().contains("'s")) {
                        int j = i;
                        while (j + 1 < n && as.get(j + 1).k() == K.VALUE && as.get(j + 1).pre().isEmpty()) j++;
                        boolean nounNext = j + 1 < n && as.get(j + 1).k() == K.NOUN && as.get(j + 1).pre().isEmpty();   // `the customer's overdue invoices`
                        if (!nounNext && valueNounType(as.get(j).a()) != null) {
                            T np = new T(); np.tk = TK.NP; np.firstPre = new ArrayList<>(x.pre());
                            det(np, x.pre());
                            for (int q = i; q < j; q++) np.mods.add(as.get(q));
                            np.head = as.get(j);
                            possessive(seq, np, x);
                            seq.add(np);
                            i = j + 1;
                            continue;
                        }
                    }
                    // `have different employers`: a relation of both things compared like a property
                    if (x.k() == K.NOUN && !seq.isEmpty() && isOp(seq.get(seq.size() - 1), K.SAMEP)) {
                        List<Tgt> ts = new ArrayList<>();
                        for (Tgt tg : x.a().t()) if (tg.phrase() != null && "ENTITY".equals(lx.rel.get(tg.phrase())[2])) {
                            String own = tg.phrase().substring(0, tg.phrase().indexOf('.')), ph = tg.phrase().substring(tg.phrase().indexOf('.') + 1);
                            ts.add(new Tgt(own, ph, "ENTITY", false));
                        }
                        if (!ts.isEmpty()) {
                            T t = new T(); t.tk = TK.PROP; t.head = new A(new Atom(K.PROP, 'M', null, ts, x.a().plural(), null, null, false, false), x.pre(), x.surface()); t.firstPre = x.pre();
                            seq.add(t);
                            i++;
                            continue;
                        }
                    }
                    // a relation word used as a verb between two noun phrases (`Mark works for Acme`, from an alias file)
                    if (x.k() == K.NOUN && relOnly(x.a()) && !x.preHas("a", "an", "the", "some", "its", "his", "her", "their", "'s", "of", "no") && !seq.isEmpty()
                            && seq.get(seq.size() - 1).tk == TK.NP && !seq.get(seq.size() - 1).neg && seq.get(seq.size() - 1).quantOp == null && i + 1 < n && startsNP(as, i + 1)) {
                        T t = op(x);
                        t.relVerb = true;
                        seq.add(t);
                        i++;
                        continue;
                    }
                    // `brown hair`: a state word directly before its property
                    if (x.k() == K.VALUE && i + 1 < n && as.get(i + 1).k() == K.PROP && as.get(i + 1).pre().isEmpty()) {
                        T t = new T(); t.tk = TK.PROP; t.head = as.get(i + 1); t.pairVal = x; t.firstPre = x.pre();
                        det(t, x.pre());
                        possessive(seq, t, x);
                        seq.add(t);
                        i += 2;
                        continue;
                    }
                    if (startsNP(as, i)) {
                        T np = np(as, i, List.of());
                        T last = seq.isEmpty() ? null : seq.get(seq.size() - 1);
                        if (x.k() == K.NOUN && x.pre().isEmpty() && last != null && last.tk == TK.NP && last.head != null && last.head.k() == K.NOUN && !last.neg && last.quantOp == null
                                && !last.head.a().plural() && viaFrom(x.a(), last.head.a().t().get(0).type())) {
                            // compound: `the rental pickup branch` = the rental's pickup branch
                            seq.remove(seq.size() - 1);
                            np.poss = last;
                            np.firstPre = last.firstPre;
                        } else if (x.k() == K.NOUN && x.pre().contains("'s") && last != null && last.tk == TK.AGG && last.coll != null && last.coll.poss == null && x.a().plural()) {
                            // `the number of the customer's orders`: the counted things are possessed by the noun phrase after `of`
                            np.poss = last.coll;
                            last.coll = np;
                            i += npLen(as, i);
                            continue;
                        } else possessive(seq, np, x);
                        seq.add(np);
                        i += npLen(as, i);
                        continue;
                    }
                    T t = new T(); t.tk = TK.VAL; t.head = x; t.firstPre = x.pre(); seq.add(t);
                    i++;
                }
                case PROP -> {
                    // FIX 2.3: `has a kind dog`: a kind word right after `has a <property>` would introduce a new thing, which is not assembled
                    if (fix && x.preHas("has", "have") && x.preHas("a", "an") && i + 1 < n && as.get(i + 1).k() == K.VALUE && as.get(i + 1).pre().isEmpty() && valueNounType(as.get(i + 1).a()) != null)
                        throw new Fail("!a kind word right after `has a " + x.surface() + "`");
                    T t = new T(); t.tk = TK.PROP; t.head = x; t.firstPre = x.pre();
                    det(t, x.pre());
                    T last = seq.isEmpty() ? null : seq.get(seq.size() - 1);
                    if (last != null && x.pre().isEmpty() && last.tk == TK.NP && last.head != null && last.head.k() == K.NOUN && !last.neg && last.quantOp == null && !last.head.a().plural()) {
                        // compound: `the invoice total`
                        seq.remove(seq.size() - 1);
                        t.poss = last;
                        t.firstPre = last.firstPre;
                    } else possessive(seq, t, x);
                    seq.add(t);
                    i++;
                }
                case AGG -> {
                    T t = new T(); t.tk = TK.AGG; t.aggOp = x; t.firstPre = x.pre();
                    possessive(seq, t, x);
                    int j = i + 1;
                    if (x.op().equals("COUNT")) {
                        if (j >= n || !startsNP(as, j)) throw new Fail("`number of` without a plural thing");
                        t.coll = np(as, j, List.of());
                        j += npLen(as, j);
                    } else if (j < n && as.get(j).k() == K.PROP) {
                        // `the sum of the totals of ...`: the counted things follow after `of`
                        t.aggProp = as.get(j);
                        j++;
                    } else if (j < n && startsNP(as, j) && j + npLen(as, j) < n && as.get(j + npLen(as, j)).k() == K.PROP && as.get(j + npLen(as, j)).pre().isEmpty()) {
                        // `the highest overdue invoice total of ...`
                        int len = npLen(as, j);
                        t.coll = np(as, j, List.of());
                        t.aggProp = as.get(j + len);
                        j += len + 1;
                    } else throw new Fail("aggregate without a property");
                    seq.add(t);
                    i = j;
                }
                case SEL -> {
                    if (i + 1 >= n || !startsNP(as, i + 1)) throw new Fail("!selection without a thing");
                    T t = new T(); t.tk = TK.SEL; t.head = x; t.coll = np(as, i + 1, List.of()); t.firstPre = x.pre();
                    possessive(seq, t, x);
                    seq.add(t);
                    i += 1 + npLen(as, i + 1);
                }
                case CHG -> {
                    // `becomes greater than` / `has just become less than` = rises above / drops below
                    if (x.op().equals("TO") && i + 1 < n && as.get(i + 1).k() == K.CMP && as.get(i + 1).pre().isEmpty() && List.of("GT", "LT").contains(as.get(i + 1).op())) {
                        Atom c = new Atom(K.CHG, 'C', as.get(i + 1).op().equals("GT") ? "UP" : "DOWN", List.of(), false, null, null, false, x.a().past());
                        seq.add(op(new A(c, x.pre(), x.surface() + " " + as.get(i + 1).surface())));
                        i += 2;
                        continue;
                    }
                    seq.add(op(x));
                    i++;
                }
                default -> { seq.add(op(x)); i++; }
            }
        }
        // `<property / thing / selection / aggregate> of <thing>` and `... belonging to <thing>`: the thing after possesses the one before
        // right to left, so that `the country of the origin of the flight` nests
        if (oneOf >= 0) {
            T o = oneOf < seq.size() ? seq.get(oneOf) : null;
            if (o == null || o.tk != TK.NP || o.head == null || o.head.k() != K.NOUN || !o.head.a().plural() || (o.poss == null && !o.pronPoss) || o.neg || o.quantOp != null)
                throw new Fail("!`one of` not before the possessed things of something");
            o.oneOf = true;
            List<String> fp = new ArrayList<>(oneOfPre);
            fp.addAll(o.firstPre);
            o.firstPre = fp;
        }
        for (int k = seq.size() - 2; k >= 0; k--) {
            T a = seq.get(k), b = seq.get(k + 1);
            boolean link = b.firstPre.contains("of") || b.firstPre.contains("belonging to");
            if (!link || !(b.tk == TK.NP || b.tk == TK.SEL) || b.neg || b.quantOp != null || b.det.equals("SUBJPRON")) continue;
            if (b.oneOf && a.tk != TK.PROP) continue;   // `the total of one of its invoices`
            if (b.tk == TK.SEL && a.tk != TK.PROP) continue;
            if (a.tk == TK.AGG && a.coll != null && a.coll.poss == null && !a.coll.pronPoss) { a.coll.poss = b; seq.remove(k + 1); continue; }
            if (a.tk == TK.AGG && a.coll == null) { a.coll = b; seq.remove(k + 1); continue; }
            if (a.tk == TK.SEL && a.coll.poss == null && !a.coll.pronPoss && a.poss == null) { a.coll.poss = b; seq.remove(k + 1); continue; }
            if ((a.tk == TK.PROP || a.tk == TK.NP) && a.poss == null && !a.pronPoss && (a.tk != TK.NP || (a.head != null && a.head.k() == K.NOUN))) {
                a.poss = b;
                seq.remove(k + 1);
            }
        }
        for (int k = 0; k < seq.size(); k++) {
            T t = seq.get(k);
            if ((t.firstPre.contains("is") || t.firstPre.contains("are")) && !t.firstPre.contains("there")) t.afterCopula = true;
            if (k > 0 && seq.get(k - 1).tk == TK.OP && seq.get(k - 1).head.k() == K.NEG && (seq.get(k - 1).firstPre.contains("is") || seq.get(k - 1).firstPre.contains("are"))) t.afterCopula = true;
        }
        return seq;
    }

    private static T op(A x) { T t = new T(); t.tk = TK.OP; t.head = x; t.firstPre = x.pre(); return t; }

    private int partLen;

    /** `of X's Ys` / `of its Ys` at j: the possessed plural noun phrase (length in partLen), or null. */
    private T partitive(List<A> as, int j) {
        if (j >= as.size() || !as.get(j).pre().contains("of") || !startsNP(as, j)) return null;
        T p = np(as, j, List.of());
        int len = npLen(as, j);
        if (p.head.k() == K.NOUN && p.head.a().plural() && p.pronPoss) { partLen = len; return p; }
        int k = j + len;
        if (p.head.a().plural() || k >= as.size() || !as.get(k).pre().contains("'s") || !startsNP(as, k) || !pluralNP(as, k)) return null;
        T q = np(as, k, List.of());
        q.poss = p;
        partLen = len + npLen(as, k);
        return q;
    }

    /** the noun names a relation property of `ownerType` (`pickup branch` of Rental). */
    private static boolean viaFrom(Atom a, String ownerType) {
        for (Tgt t : a.t()) if (t.phrase() != null && t.phrase().startsWith(ownerType + ".")) return true;
        return false;
    }

    private static boolean isNum(A a) { return a.k() == K.LIT && "num".equals(a.a().lk()); }

    private static void quant(T np, String op, int n) {
        switch (op) {
            case "GE", "LE", "EQ" -> { np.quantOp = op; np.quantN = n; }
            case "GT" -> { np.quantOp = "GE"; np.quantN = n + 1; }
            case "LT" -> { if (n < 1) throw new Fail("fewer than 0"); np.quantOp = "LE"; np.quantN = n - 1; }
            default -> throw new Fail("!`" + op + "` before a count");
        }
    }

    /** `X's <this>`, or `its / his / her / their / whose <this>`. */
    private static void possessive(List<T> seq, T t, A x) {
        if (x.pre().contains("'s")) {
            if (seq.isEmpty()) throw new Fail("!possessive without an owner");
            T p = seq.get(seq.size() - 1);
            if (!(p.tk == TK.NP || p.tk == TK.SEL) || p.neg || p.quantOp != null || p.det.equals("SUBJPRON")) throw new Fail("!possessive of " + p);
            seq.remove(seq.size() - 1);
            t.poss = p;
            List<String> fp = new ArrayList<>(p.firstPre);
            t.firstPre = fp;
            return;
        }
        for (String w : x.pre()) if (PRONP.contains(w) || w.equals("whose")) { t.pronPoss = true; return; }
    }

    private static void det(T t, List<String> pre) {
        t.det = "BARE";
        for (String w : pre) {
            if (w.equals("a") || w.equals("an") || w.equals("some")) t.det = "INDEF";
            else if (w.equals("the")) t.det = "DEF";
            else if (PRONP.contains(w) || w.equals("whose")) t.det = "PRON";
        }
    }

    private static boolean nameOrLabel(A a) { return a.k() == K.LIT && ("name".equals(a.a().lk()) || "label".equals(a.a().lk())); }

    /** an NP starts here: state words then a thing word, a name or label, or state words used as a noun after a determiner. */
    private boolean startsNP(List<A> as, int i) {
        int j = i;
        while (j < as.size() && as.get(j).k() == K.VALUE && (j == i || as.get(j).pre().isEmpty())) j++;
        if (j < as.size() && (j == i || as.get(j).pre().isEmpty())) {
            A h = as.get(j);
            if (h.k() == K.NOUN) return true;
            if (j == i && nameOrLabel(h)) return true;
        }
        if (as.get(i).k() == K.VALUE && as.get(i).preHas("a", "an", "the") && j > i && valueNounType(as.get(j - 1).a()) != null) return true;
        return false;
    }

    private int npLen(List<A> as, int i) {
        int j = i;
        while (j < as.size() && as.get(j).k() == K.VALUE && (j == i || as.get(j).pre().isEmpty())) j++;
        if (j < as.size() && (j == i || as.get(j).pre().isEmpty()) && (as.get(j).k() == K.NOUN || (j == i && nameOrLabel(as.get(j))))) {
            j++;
            // FIX 2.1: a relation word (`employs`, `works for`) is never absorbed into the noun before it as a compound
            if (j < as.size() && as.get(j).k() == K.NOUN && as.get(j).pre().isEmpty() && as.get(j - 1).k() == K.NOUN && as.get(j).a().t().get(0).type().equals(as.get(j - 1).a().t().get(0).type())
                    && !(fix && relOnly(as.get(j).a()))) j++;
            if (j < as.size() && as.get(j).k() == K.LIT && "label".equals(as.get(j).a().lk()) && as.get(j).pre().isEmpty()) j++;
            return j - i;
        }
        return Math.max(1, j - i);
    }

    private boolean pluralNP(List<A> as, int i) {
        int j = i;
        while (j < as.size() && as.get(j).k() == K.VALUE && (j == i || as.get(j).pre().isEmpty())) j++;
        return j < as.size() && as.get(j).k() == K.NOUN && as.get(j).a().plural();
    }

    private T np(List<A> as, int i, List<String> outerPre) {
        T t = new T();
        t.tk = TK.NP;
        int len = npLen(as, i);
        List<String> pre = new ArrayList<>(outerPre);
        pre.addAll(as.get(i).pre());
        t.firstPre = pre;
        det(t, pre);
        int j = i, end = i + len;
        while (j < end && as.get(j).k() == K.VALUE) { t.mods.add(as.get(j)); j++; }
        if (j < end) {
            t.head = as.get(j);
            j++;
            if (j < end && as.get(j).k() == K.NOUN) j++;
            if (j < end && as.get(j).k() == K.LIT && "label".equals(as.get(j).a().lk())) { t.label = as.get(j).surface(); j++; }
        } else t.head = t.mods.remove(t.mods.size() - 1);
        if (t.head.k() == K.LIT && "label".equals(t.head.a().lk())) t.label = t.head.surface();
        for (String w : pre) if (PRONP.contains(w) || w.equals("whose")) t.pronPoss = true;
        return t;
    }

    /** the one type whose state lists contain this word (`a dog`), else null. */
    String valueNounType(Atom a) {
        Set<String> ts = new LinkedHashSet<>();
        for (Tgt t : a.t()) if (!t.neg() && !"yes".equals(t.value())) ts.add(t.type());
        return ts.size() == 1 ? ts.iterator().next() : null;
    }

    // ------------------------------------------------------------------ one conjunct over one partial reading

    List<St> conjunct(St s0, List<T> terms, int ci, List<A> raw) {
        if (terms.isEmpty()) return List.of(s0);
        boolean gapped = false;
        if (ci > 0) {
            T f = terms.get(0);
            if (f.tk == TK.NP && f.det.equals("SUBJPRON")) gapped = false;
            else if (hasVerb(f.firstPre) || f.tk == TK.VAL || f.tk == TK.OP || f.tk == TK.LIT || (f.tk == TK.NP && (f.neg || f.quantOp != null) && !f.firstPre.contains("there"))) gapped = true;   // `and has no ...`, `and is active`
            else if ((f.tk == TK.NP && f.det.equals("INDEF")) || (f.tk == TK.PROP && f.poss == null && !f.pronPoss)) {
                // object coordination (`and a payment`, `and a status that is not paid`): no verb of its own right after it
                T nx = terms.size() > 1 ? terms.get(1) : null;
                boolean verbNext = nx != null && hasVerb(nx.firstPre) && !relBefore(nx.firstPre);
                boolean predNext = nx != null && nx.tk == TK.OP && nx.head.k() != K.NEG && !relBefore(nx.firstPre);
                if (!verbNext && !predNext) gapped = true;
            }
        }
        List<St> sts = new ArrayList<>();
        if (gapped) {
            // FIX 2.2: a relative clause after a comma (`..., which is not paid`) attaches to the noun it follows: the last thing mentioned
            boolean rel = fix && modMark(terms.get(0).firstPre) && !terms.get(0).firstPre.contains("with");
            for (int k = rel ? s0.th.size() - 1 : s0.sentStart; k < s0.th.size() && k >= s0.sentStart; k += rel ? -1 : 1) {
                Th x = s0.t(k);
                if (x.mode == COLL) continue;
                St s = s0.copy(); s.elided = k; sts.add(s);
                if (rel) break;
            }
            if (sts.isEmpty()) throw new Fail("!no subject for `" + text(raw) + "`");
        } else { St s = s0.copy(); s.elided = -1; sts.add(s); }
        for (St s : sts) {
            s.conjStart = s0.th.size();
            s.termTh = new int[terms.size()]; Arrays.fill(s.termTh, -1);
            s.termOwner = new int[terms.size()]; Arrays.fill(s.termOwner, -1);
            s.termPropT = new Tgt[terms.size()];
        }
        String err = null;
        for (int k = 0; k < terms.size(); k++) {
            T t = terms.get(k);
            if (t.tk != TK.NP && t.tk != TK.SEL && t.tk != TK.AGG) continue;
            List<St> next = new ArrayList<>();
            for (St s : sts) {
                try { next.addAll(resolveTerm(s, terms, k)); } catch (Fail f) { if (f.fatal()) throw f; err = f.getMessage(); }
            }
            sts = next;
            if (sts.size() > MAX_STATES) throw new Fail("!candidate cap: more than " + MAX_STATES + " partial readings");
        }
        for (int k = 0; k < terms.size(); k++) {
            if (terms.get(k).tk != TK.PROP) continue;
            List<St> next = new ArrayList<>();
            for (St s : sts) {
                try { next.addAll(resolveProp(s, terms, k)); } catch (Fail f) { if (f.fatal()) throw f; err = f.getMessage(); }
            }
            sts = next;
            if (sts.size() > MAX_STATES) throw new Fail("!candidate cap: more than " + MAX_STATES + " partial readings");
        }
        List<St> out = new ArrayList<>();
        for (St s : sts) {
            try { out.addAll(predicate(s, terms)); } catch (Fail f) { if (f.fatal()) throw f; err = f.getMessage(); }
        }
        List<St> fin = new ArrayList<>();
        for (St s : out) fin.addAll(connected(s, terms, s0.lines.size(), raw));
        if (fin.isEmpty() && err != null) throw new Fail(err);
        return fin;
    }

    /** the components (union-find roots) of the conjunct's things; empty when they are tied together. */
    private Map<Integer, List<Integer>> components(St s, List<T> terms, int ln0) {
        Set<Integer> inv = new LinkedHashSet<>();
        if (s.elided >= 0) inv.add(s.elided);
        for (int k = 0; k < terms.size(); k++) {
            if (s.termTh[k] >= 0) inv.add(s.termTh[k]);
            if (s.termOwner[k] >= 0) inv.add(s.termOwner[k]);
        }
        int[] up = new int[s.th.size()];
        for (int i = 0; i < up.length; i++) up[i] = i;
        for (Th x : s.th) if (x.owner >= 0) union(up, x.id, x.owner);
        for (int i = ln0; i < s.lines.size(); i++) {
            List<Integer> ids = ids(s.lines.get(i).tpl());
            for (int j = 1; j < ids.size(); j++) union(up, ids.get(0), ids.get(j));
        }
        Map<Integer, List<Integer>> comp = new LinkedHashMap<>();
        for (int id : inv) comp.computeIfAbsent(find(up, id), q -> new ArrayList<>()).add(id);
        return comp;
    }

    /**
     * every thing of a conjunct must be tied to the others by a relation or by a line of this conjunct; two things in one
     * clause with nothing between them means a relation was said (`a rental has the driver`, the driver introduced
     * earlier). Two such groups are joined by every relation of the model between a thing of each (each a reading): the
     * thing with no owner yet becomes the other's (`the rental has a driver` with the earlier driver), or, for a
     * single-valued property, `X's p is Y`. Not writable: the statement is rejected.
     */
    private List<St> connected(St s, List<T> terms, int ln0, List<A> raw) {
        Map<Integer, List<Integer>> comp = components(s, terms, ln0);
        if (comp.size() < 2) return List.of(s);
        String msg = "!two things of one clause with no relation written between them (`" + text(raw) + "`)";
        if (comp.size() > 2) throw new Fail(msg);
        List<List<Integer>> cs = new ArrayList<>(comp.values());
        List<St> out = new ArrayList<>();
        for (int a : cs.get(0)) for (int b : cs.get(1)) {
            Th A0 = s.t(a), B0 = s.t(b);
            if (A0.mode == COLL || B0.mode == COLL || s.negThing(A0) || s.negThing(B0) || A0.type.equals(B0.type)) continue;
            // one rendering per relation (an inverse pair is one relation): a list property's owner gets the other thing;
            // else the single-valued property's owner becomes the other's (`X has a <type>`); else `X's p is Y`
            for (List<Rel> group : relations(A0.type, B0.type)) {
                St c = s.copy();
                boolean done = false;
                for (int pass = 0; pass < 3 && !done; pass++) for (Rel r : group) {
                    Th own = c.t(r.owner().equals(A0.type) ? a : b), oth = c.t(own.id == a ? b : a);
                    if (pass == 0 && r.kind().equals("LIST") && rootable(c, oth)) { oth.mode = HAS; oth.owner = own.id; oth.word = B.singular(r.prop()); oth.block = own.block; done = true; break; }
                    if (pass == 1 && r.kind().equals("ENTITY") && rootable(c, own)) { own.mode = HAS; own.owner = oth.id; own.word = word(own.type); own.block = oth.block; done = true; break; }
                    if (pass == 2 && r.kind().equals("ENTITY")) { c.lines.add(new Ln(join(own.block, oth.block), "{" + own.id + "}'s " + r.prop() + " is {" + oth.id + "}")); done = true; break; }
                }
                if (!done) throw new Fail("!a relation between two earlier things that cannot be written (`" + text(raw) + "`)");
                out.add(c);
            }
        }
        if (out.isEmpty()) throw new Fail(msg);
        return out;
    }

    private static boolean rootable(St s, Th x) { return x.mode == ROOT && x.owner < 0 && x.event == null && !x.occurs && !s.negThing(x); }

    private static int find(int[] up, int i) { while (up[i] != i) i = up[i] = up[up[i]]; return i; }

    private static void union(int[] up, int a, int b) { up[find(up, a)] = find(up, b); }

    private static boolean hasVerb(List<String> pre) { for (String w : pre) if (VERBS.contains(w)) return true; return false; }

    private static boolean relBefore(List<String> pre) {
        for (String w : pre) { if (REL.contains(w)) return true; if (VERBS.contains(w)) return false; }
        return false;
    }

    // ------------------------------------------------------------------ FIX 2.2: attachment of modifiers

    static final Set<String> MODMARK = Set.of("with", "whose", "that", "which", "who", "where");

    private static boolean modMark(List<String> pre) { for (String w : pre) if (MODMARK.contains(w)) return true; return false; }

    /**
     * The noun phrase (term index) a modifier term attaches to, or -1 when the term is not a modifier: a term written after
     * `with`, `whose`, `that`, `which`, `who`, `where` (or a state word after such a negation: `that is not paid`) attaches to
     * the noun phrase it follows.
     */
    private static int anchor(List<T> terms, int k) {
        T t = terms.get(k);
        int q = k;
        if (!modMark(t.firstPre)) {
            if (t.tk != TK.VAL && t.tk != TK.PROP) return -1;
            q = k - 1;
            while (q >= 0 && terms.get(q).tk == TK.OP && terms.get(q).head.k() == K.NEG && !modMark(terms.get(q).firstPre)) q--;
            if (q < 0 || terms.get(q).tk != TK.OP || terms.get(q).head.k() != K.NEG || !modMark(terms.get(q).firstPre)) return -1;
        }
        for (int a = q - 1; a >= 0; a--) if (terms.get(a).tk == TK.NP && !terms.get(a).det.equals("SUBJPRON")) return a;
        return -1;
    }

    /**
     * The things a modifier attached to noun phrase `a` may describe: that noun phrase's thing; and, where English allows
     * the attachment to an earlier noun (`the invoice of the customer whose ...`: the noun phrase is the possessor in an
     * of-phrase), the thing it is the possessor of as a rival reading (both must agree, else the statement is ambiguous).
     */
    private static List<Integer> anchorThings(St s, List<T> terms, int a) {
        List<Integer> out = new ArrayList<>();
        int id = s.termTh[a];
        if (id < 0) return out;
        out.add(id);
        T t = terms.get(a);
        Th x = s.t(id);
        if (t.poss != null && t.poss.firstPre.contains("of") && x.owner >= 0 && !out.contains(x.owner)) out.add(x.owner);
        return out;
    }

    /** the things of a conjunct before term `upto` (resolved), with the elided subject first. */
    private static List<Integer> conjThings(St s, int upto) {
        List<Integer> out = new ArrayList<>();
        if (s.elided >= 0) out.add(s.elided);
        for (int k = 0; k < Math.min(upto, s.termTh.length); k++) if (s.termTh[k] >= 0 && !out.contains(s.termTh[k])) out.add(s.termTh[k]);
        return out;
    }

    /** what a pronoun can stand for: every thing mentioned before it in the statement (not a counted collection). */
    private List<Integer> pronounCands(St s) {
        List<Integer> out = new ArrayList<>();
        // FIX 2.5: a thing inside a negation (`has no overdue invoice and its total ...`) is not there to be referred back to
        for (Th t : s.th) if (t.mode != COLL && !(fix && (s.negThing(t) || t.block >= 0))) out.add(t.id);
        return out;
    }

    // ------------------------------------------------------------------ resolving a thing term (result in termTh[k])

    private List<St> resolveTerm(St s0, List<T> terms, int k) {
        T t = terms.get(k);
        List<St> out = new ArrayList<>();
        if (t.tk == TK.SEL) {
            T c = t.coll;
            if (c.head.k() != K.NOUN || c.head.a().plural()) throw new Fail("selection of " + c.head.surface());
            T ownerT = t.poss != null ? t.poss : c.poss;
            boolean pron = t.pronPoss || c.pronPoss;
            if (ownerT == null && !pron) throw new Fail("!selection without an owner");
            String type = nounType(c);
            for (St s : ownerCands(s0, ownerT, pron, terms, k)) {
                int ow = s.termTh[k];
                s.termTh[k] = -1;
                if (ow < 0 || s.t(ow).mode == COLL || relations(s.t(ow).type, type).isEmpty()) continue;
                Th x = s.add(type);
                x.mode = SEL; x.owner = ow; x.selOp = t.head.op(); x.block = s.t(ow).block;
                s.termTh[k] = x.id;
                out.addAll(withMods(s, x.id, c.mods, null));
            }
            return out;
        }
        if (t.tk == TK.AGG) {
            T c = t.coll;
            if (c == null || c.head == null || c.head.k() != K.NOUN) throw new Fail("aggregate over " + (c == null || c.head == null ? "nothing" : c.head.surface()));
            boolean count = t.aggOp.op().equals("COUNT");
            if (count && !c.head.a().plural()) throw new Fail("`number of` a singular");
            if (!count && t.aggProp == null) throw new Fail("aggregate without a property");
            T ownerT = c.poss != null ? c.poss : t.poss;
            boolean pron = c.pronPoss || t.pronPoss;
            if (ownerT == null && !pron) throw new Fail("!aggregate over all things of a type (no owner)");
            String type = nounType(c);
            for (St s : ownerCands(s0, ownerT, pron, terms, k)) {
                int ow = s.termTh[k];
                s.termTh[k] = -1;
                if (ow < 0 || s.t(ow).mode == COLL || relations(s.t(ow).type, type).isEmpty()) continue;
                Th x = s.add(type);
                x.mode = COLL; x.owner = ow; x.aggOp = t.aggOp.op(); x.plural = true; x.block = s.t(ow).block;
                x.word = c.head.a().plural() ? collWord(c.head, s.t(ow).type, type) : pluralWord(type);
                if (t.aggProp != null) {
                    String ph = null;
                    for (Tgt pt : t.aggProp.a().t()) if (pt.type().equals(type)) ph = pt.phrase();
                    if (ph == null) continue;
                    x.aggProp = ph;
                }
                s.termTh[k] = x.id;
                out.addAll(withMods(s, x.id, c.mods, null));
            }
            return out;
        }
        if (t.det.equals("SUBJPRON")) {
            for (int c : pronounCands(s0)) { St s = s0.copy(); s.termTh[k] = c; out.add(s); }
            if (out.isEmpty()) throw new Fail("!pronoun with nothing before it");
            return out;
        }
        A h = t.head;
        if (h.k() == K.LIT && "name".equals(h.a().lk())) {
            if (t.neg || t.quantOp != null || t.poss != null || t.pronPoss) throw new Fail("!a name in this position");
            Integer ex = s0.names.get(h.surface());
            if (ex != null) { St s = s0.copy(); s.termTh[k] = ex; out.add(s); return out; }
            // FIX 4: a stated type (`Globex is a company`, `the pet Max`, `Max, a pet,`) is the only one tried; otherwise generate-and-test
            String stated = fix ? nameType.get(h.surface()) : null;
            for (String ty : m.naming.keySet()) {
                if (stated != null && !stated.equals(ty)) continue;
                St s = s0.copy();
                Th x = s.add(ty);
                x.mode = ROOT; x.name = h.surface();
                s.names.put(h.surface(), x.id);
                s.termTh[k] = x.id;
                out.add(s);
            }
            return out;
        }
        if (h.k() == K.LIT && "label".equals(h.a().lk())) {
            for (Th x : s0.th) if (h.surface().equals(x.label)) { St s = s0.copy(); s.termTh[k] = x.id; out.add(s); }
            if (out.isEmpty()) throw new Fail("!label " + h.surface() + " used before it is introduced");
            return out;
        }
        String type = nounType(t);
        boolean valueNoun = h.k() == K.VALUE;
        boolean plural = h.k() == K.NOUN && h.a().plural();
        List<A> mods = new ArrayList<>(t.mods);
        if (valueNoun) mods.add(h);
        // predicate nominal: `who is a gold customer`, `is a dog`: the same thing as one before it in the conjunct
        if (t.afterCopula && t.det.equals("INDEF") && !t.neg && t.quantOp == null && t.poss == null && !t.pronPoss) {
            for (int c : conjThings(s0, k)) {
                Th x = s0.t(c);
                if (!x.type.equals(type) || x.mode == COLL) continue;
                if (t.label != null && !t.label.equals(x.label)) continue;
                St s = s0.copy();
                s.termTh[k] = c;
                out.addAll(withMods(s, c, mods, null));
            }
            return out;
        }
        if (t.neg || t.quantOp != null) {
            // FIX 2.5: `No driver of an open rental ...`: the indefinite stays inside the negation; that scope is not assembled
            if (fix && t.poss != null && t.poss.tk == TK.NP && t.poss.det.equals("INDEF")) throw new Fail("!an indefinite inside a negated or quantified noun phrase (`" + t.head.surface() + "`)");
            if (t.poss != null || t.pronPoss) {
                for (St s : ownerCands(s0, t.poss, t.pronPoss, terms, k)) {
                    int ow = s.termTh[k];
                    s.termTh[k] = -1;
                    if (ow >= 0) out.addAll(collOrNeg(s, t, k, type, List.of(ow), mods));
                }
                return out;
            }
            List<Integer> owners = conjThings(s0, k);
            if (fix && !owners.isEmpty() && modMark(t.firstPre)) { int anc = anchor(terms, k); if (anc >= 0) owners = anchorThings(s0, terms, anc); }
            if (owners.isEmpty() && t.neg && t.firstPre.contains("there")) return negRoot(s0, t, k, type, mods);
            if (owners.isEmpty()) throw new Fail("!`" + h.surface() + "`: a count or negation without an owner");
            return collOrNeg(s0, t, k, type, owners, mods);
        }
        if (t.oneOf) {
            // `one of Mark's pets`: a new thing that Mark has (one relation per relation of the model)
            for (St s : ownerCands(s0, t.poss, t.pronPoss, terms, k)) {
                int ow = s.termTh[k];
                s.termTh[k] = -1;
                if (ow >= 0) out.addAll(related(s, ow, t, k, type, false, mods));
            }
            return out;
        }
        if (plural) throw new Fail("!a plural thing without a count (`" + h.surface() + "`)");
        if (t.poss != null || t.pronPoss) {
            for (St s : ownerCands(s0, t.poss, t.pronPoss, terms, k)) {
                int ow = s.termTh[k];
                s.termTh[k] = -1;
                if (ow >= 0) out.addAll(related(s, ow, t, k, type, true, mods));
            }
            return out;
        }
        boolean relOnly = h.k() == K.NOUN && relOnly(h.a());
        if (t.det.equals("DEF") || t.det.equals("BARE")) {
            List<Integer> ante = new ArrayList<>();
            for (Th x : s0.th) {
                if (x.mode == COLL || !x.type.equals(type)) continue;
                // `the customer` refers back to any earlier customer (labelled or named ones too; several -> several readings)
                if (t.label == null || t.label.equals(x.label)) ante.add(x.id);
            }
            if (!ante.isEmpty() && !relOnly) {
                for (int a : ante) { St s = s0.copy(); s.termTh[k] = a; out.addAll(withMods(s, a, mods, null)); }
                return out;
            }
            if (t.label != null) {
                St s = s0.copy();
                Th x = newThing(s, type, t.label);
                x.mode = ROOT;
                s.termTh[k] = x.id;
                return withMods(s, x.id, mods, null);
            }
            if (!relOnly) {
                St s = s0.copy();
                Th x = newThing(s, type, null);
                x.mode = ROOT;
                s.termTh[k] = x.id;
                out.addAll(withMods(s, x.id, mods, null));
            }
            // ... or a thing related to one already mentioned (the context rule must not decide this alone: round 9, finding 4)
            for (int c : pronounCands(s0)) out.addAll(related(s0.copy(), c, t, k, type, true, mods));
            if (out.isEmpty() && relOnly) throw new Fail("`" + h.surface() + "` of nothing mentioned");
            return out;
        }
        // indefinite: a new thing, connected to a thing of its conjunct unless it opens the conjunct
        // the object of a relation word in verb position is related by that word (relVerb), not by any relation
        List<Integer> others = k > 0 && terms.get(k - 1).relVerb ? List.of() : conjThings(s0, k);
        // FIX 2.2: `a customer with an overdue invoice`, `... that has an invoice`: related to the noun phrase it follows
        if (fix && !others.isEmpty() && modMark(t.firstPre)) { int anc = anchor(terms, k); if (anc >= 0) others = anchorThings(s0, terms, anc); }
        if (others.isEmpty()) {
            if (relOnly) throw new Fail("!`" + h.surface() + "` with no owner");
            St s = s0.copy();
            Th x = newThing(s, type, t.label);
            x.mode = ROOT;
            s.termTh[k] = x.id;
            return withMods(s, x.id, mods, null);
        }
        for (int c : others) out.addAll(related(s0.copy(), c, t, k, type, false, mods));
        return out;
    }

    private Th newThing(St s, String type, String label) {
        for (Th x : s.th) if (x.type.equals(type) && (x.mode == ROOT || x.mode == HAS) && x.label == null && x.name == null && label == null && !x.plural && !s.negThing(x))
            throw new Fail("!two things of one type without labels (" + word(type) + ")");
        if (label != null) for (Th x : s.th) if (label.equals(x.label)) throw new Fail("!label " + label + " introduced twice");
        Th x = s.add(type);
        x.label = label;
        return x;
    }

    /** a word that names a relation but is not a type word (`passenger`, `employer`, `owner`). */
    static boolean relOnly(Atom a) {
        for (Tgt t : a.t()) if (t.phrase() == null) return false;
        return true;
    }

    String nounType(T t) {
        A h = t.head;
        if (h.k() == K.NOUN) return h.a().t().get(0).type();
        if (h.k() == K.VALUE) {
            String ty = valueNounType(h.a());
            if (ty == null) throw new Fail("`" + h.surface() + "` is a state word of several types");
            return ty;
        }
        throw new Fail("not a thing: " + h.surface());
    }

    /** the owner of a possessed term: a possessor term (resolved here, recursively) or every thing a pronoun can stand for. */
    private List<St> ownerCands(St s0, T poss, boolean pron, List<T> terms, int k) {
        List<St> out = new ArrayList<>();
        if (pron && poss == null) {
            // FIX 2.2: `whose` attaches to the noun phrase it follows (not to any earlier thing, as a pronoun would)
            int anc = fix && terms.get(k).firstPre.contains("whose") ? anchor(terms, k) : -1;
            for (int c : anc >= 0 ? anchorThings(s0, terms, anc) : pronounCands(s0)) { St s = s0.copy(); s.termTh[k] = c; out.add(s); }
            return out;
        }
        List<T> one = new ArrayList<>(terms);
        one.set(k, poss);
        out.addAll(resolveTerm(s0, one, k));
        return out;
    }

    /** a thing of `type` related to `owner`, once per relation of the model between the types. */
    private List<St> related(St s0, int owner, T t, int k, String type, boolean possessed, List<A> mods) {
        List<St> out = new ArrayList<>();
        Th o = s0.t(owner);
        if (o.mode == COLL) return out;
        Set<String> vias = new LinkedHashSet<>();
        boolean relOnly = t.head.k() == K.NOUN && relOnly(t.head.a());
        if (relOnly) for (Tgt tg : t.head.a().t()) vias.add(tg.phrase());
        for (List<Rel> group : relations(o.type, type)) {
            Rel named = null;
            for (Rel r : group) if (vias.contains(r.key())) named = r;
            if (relOnly && named == null) continue;
            St s = s0.copy();
            Th x = relate(s, owner, group, named, type, t.label, possessed);
            if (x == null) continue;
            s.termTh[k] = x.id;
            out.addAll(withMods(s, x.id, mods, null));
        }
        return out;
    }

    /**
     * write one relation between an existing thing and a new thing of `type`: `<owner> has a <x>` (a list property of the
     * owner, or the new thing's property pointing at the owner), `<owner>'s <p>` (a single-valued property of the owner), or,
     * for a list property of the new thing, the new thing becomes the owner (`a flight has a passenger`). For an inverse pair
     * the list side is used, except `X's <single-valued p>`. Null if the relation cannot be written.
     */
    private Th relate(St s, int owner, List<Rel> group, Rel named, String type, String label, boolean possessed) {
        Th o = s.t(owner);
        if (o.type.equals(type)) return null;
        Rel listOnOwner = null, entityOnOwner = null, entityOnNew = null, listOnNew = null;
        for (Rel r : group) {
            if (named != null && r != named) continue;
            boolean onOwner = r.owner().equals(o.type);
            if (onOwner && r.kind().equals("LIST")) listOnOwner = r;
            else if (onOwner) entityOnOwner = r;
            else if (r.kind().equals("LIST")) listOnNew = r;
            else entityOnNew = r;
        }
        if (entityOnOwner != null && (possessed || (listOnOwner == null && listOnNew == null))) {
            Th x = s.add(type);
            if (label != null) throw new Fail("!a label on a related thing (`" + label + "`)");
            x.mode = PATH; x.owner = owner; x.word = entityOnOwner.prop(); x.block = o.block;
            return x;
        }
        if (listOnOwner != null) {
            Th x = newThing(s, type, label);
            x.mode = HAS; x.owner = owner; x.word = B.singular(listOnOwner.prop()); x.block = o.block;
            return x;
        }
        if (listOnNew != null) {
            if (o.mode != ROOT || o.owner >= 0 || o.occurs || o.event != null || s.negThing(o)) {
                if (entityOnOwner != null) {
                    Th x = s.add(type);
                    x.mode = PATH; x.owner = owner; x.word = entityOnOwner.prop(); x.block = o.block;
                    return x;
                }
                throw new Fail("!a relation that cannot be written as canonical lines (" + listOnNew.key() + ")");
            }
            Th x = newThing(s, type, label);
            x.mode = ROOT; x.block = o.block;
            o.mode = HAS; o.owner = x.id; o.word = B.singular(listOnNew.prop());
            return x;
        }
        if (entityOnNew != null) {
            Th x = newThing(s, type, label);
            x.mode = HAS; x.owner = owner; x.word = word(type); x.block = o.block;
            return x;
        }
        return null;
    }

    private String collWord(A head, String ownerType, String type) {
        String w = head.surface().toLowerCase();
        if (w.equals(pluralWord(type))) return w;
        Map<String, String[]> ps = m.props.get(ownerType);
        if (ps != null && ps.containsKey(w) && "LIST".equals(ps.get(w)[0])) return w;
        for (Tgt tg : head.a().t()) if (tg.phrase() != null && tg.phrase().startsWith(ownerType + ".")) {
            String ph = tg.phrase().substring(ownerType.length() + 1);
            if ("LIST".equals(m.props.get(ownerType).get(ph)[0])) return ph;
        }
        return pluralWord(type);
    }

    /** a counted (at least N) or negated (no) thing owned by one of `owners`, once per relation. */
    private List<St> collOrNeg(St s0, T t, int k, String type, List<Integer> owners, List<A> mods) {
        List<St> out = new ArrayList<>();
        boolean relOnly = t.head.k() == K.NOUN && relOnly(t.head.a());
        Set<String> vias = new LinkedHashSet<>();
        if (relOnly) for (Tgt tg : t.head.a().t()) vias.add(tg.phrase());
        for (int ow : owners) {
            Th o = s0.t(ow);
            if (o.mode == COLL) continue;
            for (List<Rel> group : relations(o.type, type)) {
                Rel named = null;
                for (Rel r : group) if (vias.contains(r.key())) named = r;
                if (relOnly && named == null) continue;
                // `<owner> has no <xs>` / `has at least N <xs>`: the checker resolves the relation from the owner; a list on the counted side cannot be counted from the owner
                boolean countable = false;
                for (Rel r : group) if (named == null || r == named) {
                    if (r.owner().equals(o.type) && r.kind().equals("LIST")) countable = true;
                    if (r.owner().equals(type) && r.kind().equals("ENTITY")) countable = true;
                }
                if (!countable) throw new Fail("!a count over a relation that cannot be written from its owner");
                St s = s0.copy();
                Th x = s.add(type);
                x.owner = ow; x.plural = true;
                x.word = collWord(t.head.k() == K.NOUN ? t.head : null, o.type, type);
                if (t.quantOp != null) { x.mode = COLL; x.quantOp = t.quantOp; x.quantN = t.quantN; x.block = o.block; }
                else {
                    int b = s.blocks.size();
                    x.mode = HAS; x.block = b;
                    s.blocks.add(new Blk(b, o.block, x.id));
                }
                s.termTh[k] = x.id;
                out.addAll(withMods(s, x.id, mods, null));
            }
        }
        return out;
    }

    private List<St> negRoot(St s0, T t, int k, String type, List<A> mods) {
        St s = s0.copy();
        int b = s.blocks.size();
        Th x = s.add(type);
        x.mode = ROOT; x.block = b; x.plural = true;
        s.blocks.add(new Blk(b, -1, x.id));
        s.termTh[k] = x.id;
        return withMods(s, x.id, mods, null);
    }

    // ------------------------------------------------------------------ state words

    /** apply state words one after another; each may fit several properties of the thing (each a reading). */
    private List<St> withMods(St s, int id, List<A> mods, Boolean neg) {
        List<St> cur = new ArrayList<>();
        cur.add(s);
        for (A md : mods) {
            List<St> next = new ArrayList<>();
            for (St x : cur) next.addAll(withState(x, id, md, neg != null && neg));
            cur = next;
        }
        return cur;
    }

    /** a state word said of a thing: a modifier of a counted / negated / selected thing, otherwise a state line; one reading per property that takes it. */
    private List<St> withState(St s, int id, A v, boolean neg) {
        List<St> out = new ArrayList<>();
        Th x0 = s.t(id);
        for (Tgt tg : v.a().t()) {
            if (!tg.type().equals(x0.type)) continue;
            boolean n = neg ^ tg.neg();
            St c = s.copy();
            Th x = c.t(id);
            if (x.mode == COLL || x.mode == SEL || c.negThing(x)) {
                if (n) continue;   // a negated state word cannot be written before the noun
                if (sameProp(x, tg)) continue;
                x.mods.add("yes".equals(tg.value()) ? tg.phrase() : tg.value());
                x.filters.add("#" + tg.phrase());
            } else {
                c.lines.add(new Ln(x.block, "yes".equals(tg.value()) ? "{" + id + "} is " + (n ? "not " : "") + tg.phrase() : "{" + id + "}'s " + tg.phrase() + " is " + (n ? "not " : "") + tg.value()));
            }
            out.add(c);
        }
        return out;
    }

    private static boolean sameProp(Th x, Tgt tg) { return x.filters.contains("#" + tg.phrase()) && !"yes".equals(tg.value()); }

    // ------------------------------------------------------------------ properties

    private List<St> resolveProp(St s0, List<T> terms, int k) {
        T t = terms.get(k);
        List<St> owners = new ArrayList<>();
        int anc = fix && t.poss == null && (!t.pronPoss || t.firstPre.contains("whose")) ? anchor(terms, k) : -1;
        if (t.poss != null) owners.addAll(ownerCands(s0, t.poss, false, terms, k));
        else if (anc >= 0) for (int c : anchorThings(s0, terms, anc)) { St s = s0.copy(); s.termTh[k] = c; owners.add(s); }
        else if (t.pronPoss) for (int c : pronounCands(s0)) { St s = s0.copy(); s.termTh[k] = c; owners.add(s); }
        else for (int c : conjThings(s0, terms.size())) { St s = s0.copy(); s.termTh[k] = c; owners.add(s); }
        List<St> out = new ArrayList<>();
        for (St s : owners) {
            int ow = s.termTh[k];
            s.termTh[k] = -1;
            if (ow < 0) continue;
            Th o = s.t(ow);
            for (Tgt tg : t.head.a().t()) {
                if (!tg.type().equals(o.type)) continue;
                if (o.mode == COLL && o.aggOp != null && !o.aggOp.equals("COUNT")) continue;   // a filter of a count, not of a sum
                St s2 = s.copy();
                s2.termOwner[k] = ow;
                s2.termPropT[k] = tg;
                out.add(s2);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ predicates

    static final Map<String, String> OPW = Map.of("GT", "is over", "LT", "is under", "GE", "is at least", "LE", "is at most", "EQ", "is", "NE", "is not",
            "BEFORE", "is before", "AFTER", "is after", "ONBEFORE", "is on or before", "ONAFTER", "is on or after");
    static final Map<String, String> NOTOP = Map.of("GT", "LE", "LT", "GE", "GE", "LT", "LE", "GT", "EQ", "NE", "NE", "EQ", "BEFORE", "ONAFTER", "AFTER", "ONBEFORE", "ONBEFORE", "AFTER", "ONAFTER", "BEFORE");
    static final Map<String, String> FILTERW = Map.of("GT", "over", "LT", "under", "GE", "at least", "LE", "at most", "EQ", "equal to");

    private boolean isOp(T t, K k) { return t.tk == TK.OP && t.head.k() == k; }

    private List<St> predicate(St s0, List<T> terms) {
        St s = s0.copy();
        int n = terms.size();
        boolean[] used = new boolean[n], negated = new boolean[n];
        for (int k = 0; k < n; k++) {
            T t = terms.get(k);
            if (t.tk == TK.NP || t.tk == TK.SEL) used[k] = true;
            if (t.tk == TK.OP && t.head.k() == K.JUST) used[k] = true;
        }
        // predicate negation: `not` before a state word, a comparison, a value or a thing after the copula
        for (int k = 0; k < n; k++) {
            if (!isOp(terms.get(k), K.NEG)) continue;
            if (k + 1 >= n) throw new Fail("!`not` at the end");
            T nx = terms.get(k + 1);
            if (nx.tk == TK.VAL || isOp(nx, K.CMP) || isOp(nx, K.TIME) || nx.tk == TK.LIT || (nx.tk == TK.NP && !nx.det.equals("INDEF")) || nx.tk == TK.PROP || isOp(nx, K.SAMEP)) {
                negated[k + 1] = true;
                used[k] = true;
            } else throw new Fail("!`not` before " + nx);
        }
        // `has had`: the thing after it is counted over a window
        for (int k = 0; k < n; k++) {
            if (!isOp(terms.get(k), K.HASHAD)) continue;
            if (k + 1 >= n || terms.get(k + 1).tk != TK.NP || s.termTh[k + 1] < 0) throw new Fail("!`has had` without a thing");
            Th x = s.t(s.termTh[k + 1]);
            if (!s.negThing(x)) {
                if (x.mode != HAS) throw new Fail("!`has had` form");
                x.mode = COLL; x.quantOp = "HAD"; x.plural = true; x.word = B.plural(x.word);
            }
            x.window = "?";
            used[k] = true;
        }
        // windows (`in the last 30 days`) and filters (`with an amount over $1,000`) of counted / negated / aggregated things
        for (int k = 0; k + 1 < n; k++) {
            T w = terms.get(k), d = terms.get(k + 1);
            if (!isOp(w, K.TIME) || !w.head.op().equals("LAST") || d.tk != TK.LIT || !"dur".equals(d.head.a().lk())) continue;
            Th coll = null;
            for (int q = 0; q < n; q++) if ((terms.get(q).tk == TK.NP || terms.get(q).tk == TK.AGG) && s.termTh[q] >= 0) {
                Th x = s.t(s.termTh[q]);
                if (x.mode == COLL || s.negThing(x)) { if (coll != null && coll != x) throw new Fail("!a window with two counted things"); coll = x; }
            }
            if (coll == null) continue;
            // a date property right before the window: of the counted thing and its only date -> part of the window; of another thing -> a comparison, not a window
            boolean datePart = false;
            if (k > 0 && terms.get(k - 1).tk == TK.PROP && !used[k - 1]) {
                int ow = s.termOwner[k - 1];
                if (ow != coll.id) continue;
                if (!"DATE".equals(propKind(coll.type, s.termPropT[k - 1].phrase())) || !oneDate(coll.type)) throw new Fail("a window on a date that is not the counted thing's only date");
                datePart = true;
            }
            if (coll.window != null && !coll.window.equals("?")) throw new Fail("!two windows");
            coll.window = d.head.a().lv();
            used[k] = used[k + 1] = true;
            if (datePart) used[k - 1] = true;
        }
        for (Th x : s.th) if ("?".equals(x.window)) throw new Fail("`has had` without a window");
        for (int k = 0; k + 2 < n; k++) {
            T p = terms.get(k), c = terms.get(k + 1), v = terms.get(k + 2);
            if (p.tk != TK.PROP || !isOp(c, K.CMP) || v.tk != TK.LIT) continue;
            int ow = s.termOwner[k];
            if (ow < 0) continue;
            Th x = s.t(ow);
            if (!(x.mode == COLL || s.negThing(x))) continue;
            if (negated[k + 1]) throw new Fail("!a negated filter");
            String fw = FILTERW.get(c.head.op());
            if (fw == null) throw new Fail("!a filter with `" + c.head.surface() + "`");
            x.filters.add("with " + s.termPropT[k].phrase() + " " + fw + " " + v.head.a().lv());
            x.filterLines.add("{" + x.id + "}'s " + s.termPropT[k].phrase() + " " + OPW.get(c.head.op()) + " " + v.head.a().lv());
            used[k] = used[k + 1] = used[k + 2] = true;
        }
        // the main predicate
        int main = -1;
        for (int k = 0; k < n; k++) {
            if (used[k] || terms.get(k).tk != TK.OP) continue;
            K kk = terms.get(k).head.k();
            boolean timeMain = kk == K.TIME && !List.of("AGO", "AWAY").contains(terms.get(k).head.op());
            if (kk == K.CMP || kk == K.CMPPROP || kk == K.BETWEEN || kk == K.CHG || kk == K.SAMEP || timeMain) {
                if (main >= 0) throw new Fail("!two comparisons in one clause");
                main = k;
            }
        }
        // relation words in verb position first (`Mark works for a company whose size is over 100`)
        List<St> base = new ArrayList<>();
        base.add(s);
        for (int k = 0; k < n; k++) {
            if (!terms.get(k).relVerb) continue;
            List<St> nb = new ArrayList<>();
            for (St b : base) relVerb(b, terms, negated, k, nb);
            base = nb;
            used[k] = true;
        }
        List<St> out = new ArrayList<>();
        if (main >= 0) {
            used[main] = true;
            for (St b : base) switch (terms.get(main).head.k()) {
                case CMP, BETWEEN, TIME -> comparison(b, terms, used, negated, main, out);
                case CMPPROP -> cmpProp(b, terms, used, negated, main, out);
                case CHG -> change(b, terms, used, negated, main, out);
                case SAMEP -> sameDiff(b, terms, used, negated, main, out);
                default -> throw new Fail("!predicate " + terms.get(main).head.k());
            }
        } else out.addAll(base);
        // what is left: state words, properties with a value, things after the copula, events
        List<St> res = new ArrayList<>();
        for (St x : out) res.addAll(rest(x, terms, used.clone(), negated));
        boolean just = false, past = false, chg = false;
        for (T t : terms) if (t.tk == TK.OP) { if (t.head.k() == K.JUST) just = true; if (t.head.k() == K.CHG) { chg = true; past |= t.head.a().past(); } }
        if (just && !chg) throw new Fail("!`just` without a change");
        if (past && !just) throw new Fail("!a past change form without `just` (tense)");
        // every negation must have been written into the reading
        for (St x : res) for (int k = 0; k < n; k++) if (negated[k] && !x.negUsed.contains(k)) throw new Fail("!a negation that no reading writes (before `" + terms.get(k) + "`)");
        return res;
    }

    /** read a negation flag, recording that the reading wrote it. */
    private static boolean neg(St s, boolean[] negated, int k) {
        if (k < 0 || k >= negated.length || !negated[k]) return false;
        s.negUsed.add(k);
        return true;
    }

    /** an operand: a property path, an aggregate, a selected thing or a thing, or a literal. */
    private record Opd(String text, String kind, int thing, int block) {}

    private Opd operand(St s, List<T> terms, int k) {
        T t = terms.get(k);
        if (t.tk == TK.PROP) {
            int ow = s.termOwner[k];
            if (ow < 0) return null;
            Tgt tg = s.termPropT[k];
            Th o = s.t(ow);
            if (o.mode == COLL || s.negThing(o)) return null;
            return new Opd(o.mode == SEL ? "the " + tg.phrase() + " of {" + ow + "}" : "{" + ow + "}'s " + tg.phrase(), propKind(o.type, tg.phrase()), ow, o.block);
        }
        if (t.tk == TK.AGG) {
            int id = s.termTh[k];
            if (id < 0) return null;
            Th x = s.t(id);
            return new Opd("{" + id + "}", "AGG", id, x.block);
        }
        if (t.tk == TK.NP || t.tk == TK.SEL) {
            int id = s.termTh[k];
            if (id < 0) return null;
            Th x = s.t(id);
            if (x.mode == COLL || s.negThing(x)) return null;
            return new Opd("{" + id + "}", "THING", id, x.block);
        }
        if (t.tk == TK.LIT) return new Opd(t.head.a().lv(), "LIT", -1, -1);
        return null;
    }

    private static int join(int a, int b) {
        if (a >= 0 && b >= 0 && a != b) throw new Fail("!a comparison across two negations");
        return a >= 0 ? a : b;
    }

    private void comparison(St s, List<T> terms, boolean[] used, boolean[] negated, int main, List<St> out) {
        int n = terms.size();
        T op = terms.get(main);
        // the left operand: the nearest property / aggregate before the comparison word, else the nearest thing
        int li = -1;
        for (int k = main - 1; k >= 0; k--) {
            T t = terms.get(k);
            if (t.tk == TK.PROP && used[k]) continue;   // a filter of a counted thing
            if (t.tk == TK.PROP || t.tk == TK.AGG) { li = k; break; }
            if (t.tk == TK.NP || t.tk == TK.SEL) { li = k; break; }
        }
        if (li < 0) throw new Fail("no left operand before `" + op.head.surface() + "`");
        Opd l = operand(s, terms, li);
        if (l == null) throw new Fail("the left operand of `" + op.head.surface() + "` is not a value");
        used[li] = true;
        // `not` before the comparison word, or before its property (`does not have a total over $500`)
        if (negated[main] && negated[li]) throw new Fail("!two negations on one comparison");
        boolean neg = neg(s, negated, main) | neg(s, negated, li);
        String line;
        int block = l.block();
        if (op.head.k() == K.BETWEEN) {
            if (main + 3 >= n || terms.get(main + 1).tk != TK.LIT || !isOp(terms.get(main + 2), K.CONN) || terms.get(main + 3).tk != TK.LIT) throw new Fail("`between` needs two values");
            if (neg) throw new Fail("!`not between`");
            if (l.kind().equals("THING")) throw new Fail("a thing between two values");
            line = l.text() + " is between " + terms.get(main + 1).head.a().lv() + " and " + terms.get(main + 3).head.a().lv();
            used[main + 1] = used[main + 2] = used[main + 3] = true;
        } else if (op.head.k() == K.TIME) {
            String to = op.head.op();
            if (!to.equals("LAST") && !to.equals("NEXT")) throw new Fail("!`" + op.head.surface() + "` (only `within the last / next <duration>` is assembled)");
            if (main + 1 >= n || terms.get(main + 1).tk != TK.LIT || !"dur".equals(terms.get(main + 1).head.a().lk())) throw new Fail("a time phrase without a duration");
            if (neg) throw new Fail("!a negated time phrase");
            if (l.kind().equals("THING") || l.kind().equals("AGG")) throw new Fail("a thing in a time phrase");
            line = l.text() + " is within the " + (to.equals("LAST") ? "last " : "next ") + terms.get(main + 1).head.a().lv();
            used[main + 1] = true;
        } else if (main + 1 < n && terms.get(main + 1).tk == TK.LIT && "dur".equals(terms.get(main + 1).head.a().lk())) {
            // <date> is more than <duration> ago / away
            if (main + 2 >= n || !isOp(terms.get(main + 2), K.TIME) || !List.of("AGO", "AWAY").contains(terms.get(main + 2).head.op()))
                throw new Fail("a duration without ago / away");
            if (!op.head.op().equals("GT")) throw new Fail("!`" + op.head.surface() + " <duration> " + terms.get(main + 2).head.surface() + "`");
            if (neg) throw new Fail("!a negated time phrase");
            if (l.kind().equals("THING") || l.kind().equals("AGG")) throw new Fail("a thing in a time phrase");
            line = l.text() + " is more than " + terms.get(main + 1).head.a().lv() + (terms.get(main + 2).head.op().equals("AGO") ? " ago" : " away");
            used[main + 1] = used[main + 2] = true;
        } else {
            if (main + 1 >= n) throw new Fail("nothing after `" + op.head.surface() + "`");
            T r = terms.get(main + 1);
            String o = neg ? NOTOP.get(op.head.op()) : op.head.op();
            if (r.tk == TK.VAL) {
                if (!o.equals("EQ") && !o.equals("NE")) throw new Fail("a state word after `" + op.head.surface() + "`");
                used[main + 1] = true;
                if (l.kind().equals("THING")) {
                    for (St x : withState(s, l.thing(), r.head, o.equals("NE"))) out.add(x);
                    markUsed(out, used);
                    return;
                }
                Tgt pt = s.termPropT[li];
                if (pt == null) throw new Fail("a state word compared with an aggregate");
                for (Tgt vt : r.head.a().t()) {
                    if (!vt.type().equals(pt.type()) || !vt.phrase().equals(pt.phrase())) continue;
                    St x = s.copy();
                    x.lines.add(new Ln(l.block(), l.text() + " is " + ((o.equals("NE") ^ vt.neg()) ? "not " : "") + vt.value()));
                    out.add(x);
                }
                return;
            }
            Opd rv = operand(s, terms, main + 1);
            if (rv == null) throw new Fail("the right operand of `" + op.head.surface() + "` is not a value");
            used[main + 1] = true;
            block = join(block, rv.block());
            boolean dateOp = List.of("BEFORE", "AFTER", "ONBEFORE", "ONAFTER").contains(o);
            if (l.kind().equals("THING") != rv.kind().equals("THING")) {
                // schema: a thing with exactly one date or time property may stand for that date (`the payment is after the invoice's due date`)
                Opd th = l.kind().equals("THING") ? l : rv, ot = th == l ? rv : l;
                if (!dateOp || !ot.kind().equals("DATE") || !oneDate(s.t(th.thing()).type)) throw new Fail("a thing compared with a value");
            }
            if (l.kind().equals("THING") && !List.of("EQ", "NE", "BEFORE", "AFTER", "ONBEFORE", "ONAFTER").contains(o)) throw new Fail("things compared with `" + op.head.surface() + "`");
            line = l.text() + " " + OPW.get(o) + " " + rv.text();
        }
        s.lines.add(new Ln(block, line));
        out.add(s);
    }

    private static void markUsed(List<St> out, boolean[] used) { }

    private void cmpProp(St s, List<T> terms, boolean[] used, boolean[] negated, int main, List<St> out) {
        T op = terms.get(main);
        if (negated[main]) throw new Fail("!a negated comparison alias");
        int li = -1;
        for (int k = main - 1; k >= 0; k--) if (terms.get(k).tk == TK.NP && s.termTh[k] >= 0) { li = k; break; }
        if (li < 0 || main + 1 >= terms.size()) throw new Fail("a comparison alias without operands");
        T r = terms.get(main + 1);
        for (Tgt tg : op.head.a().t()) {
            Th a = s.t(s.termTh[li]);
            if (!a.type.equals(tg.type())) continue;
            String rhs;
            int rb = -1;
            if (r.tk == TK.LIT) rhs = r.head.a().lv();
            else if (r.tk == TK.NP && s.termTh[main + 1] >= 0 && s.t(s.termTh[main + 1]).type.equals(tg.type())) { rhs = "{" + s.termTh[main + 1] + "}'s " + tg.phrase(); rb = s.t(s.termTh[main + 1]).block; }
            else continue;
            St x = s.copy();
            x.lines.add(new Ln(join(a.block, rb), "{" + a.id + "}'s " + tg.phrase() + " " + OPW.get(op.head.op()) + " " + rhs));
            out.add(x);
        }
        used[li] = used[main + 1] = true;
    }

    private void change(St s, List<T> terms, boolean[] used, boolean[] negated, int main, List<St> out) {
        T op = terms.get(main);
        if (negated[main]) throw new Fail("!a negated change");
        String dir = op.head.op();
        int n = terms.size();
        if (main + 1 >= n) throw new Fail("a change without a value");
        T r = terms.get(main + 1);
        int li = -1;
        for (int k = main - 1; k >= 0; k--) { T t = terms.get(k); if (t.tk == TK.PROP || t.tk == TK.NP) { li = k; break; } }
        if (li < 0) throw new Fail("a change without a subject");
        used[li] = used[main + 1] = true;
        if (dir.equals("TO")) {
            if (r.tk != TK.VAL) throw new Fail("`becomes` without a state word");
            T l = terms.get(li);
            int id;
            List<Tgt> fit = new ArrayList<>();
            if (l.tk == TK.PROP) {
                id = s.termOwner[li];
                if (id < 0) throw new Fail("no owner");
                Tgt pt = s.termPropT[li];
                for (Tgt tg : r.head.a().t()) if (tg.type().equals(pt.type()) && tg.phrase().equals(pt.phrase())) fit.add(tg);
            } else {
                id = s.termTh[li];
                for (Tgt tg : r.head.a().t()) if (tg.type().equals(s.t(id).type)) fit.add(tg);
            }
            Th x = s.t(id);
            if (x.mode == COLL || s.negThing(x)) throw new Fail("a change of a counted thing");
            for (Tgt vt : fit) {
                if (vt.neg()) throw new Fail("!`becomes` with a negative state word");
                St c = s.copy();
                c.lines.add(new Ln(x.block, "{" + id + "} becomes " + ("yes".equals(vt.value()) ? vt.phrase() : vt.value())));
                out.add(c);
            }
            return;
        }
        if (r.tk != TK.LIT) throw new Fail("a rise / drop without a value");
        Opd l = operand(s, terms, li);
        if (l == null || l.kind().equals("THING")) throw new Fail("a rise / drop of a thing");
        s.lines.add(new Ln(l.block(), l.text() + (dir.equals("UP") ? " rises above " : " drops below ") + r.head.a().lv()));
        out.add(s);
    }

    /**
     * `<subject> <relation word> <object>` (`Mark works for Acme`): the object is the subject's related thing by that property
     * (one reading per property the word names whose owner is the subject's type and target the object's type). Already
     * related that way: nothing to add; a new object: written as the subject's related thing; otherwise `X's p is Y` (single-valued)
     * or, for a list property, the object becomes the subject's (`X has a <p>`) when it has no owner yet.
     */
    private void relVerb(St s, List<T> terms, boolean[] negated, int main, List<St> out) {
        int si = -1, oi = main + 1 < terms.size() && terms.get(main + 1).tk == TK.NP ? main + 1 : -1;
        for (int k = main - 1; k >= 0; k--) if (terms.get(k).tk == TK.NP) { si = k; break; }
        if (si < 0 || oi < 0 || s.termTh[si] < 0 || s.termTh[oi] < 0) throw new Fail("a relation word without two things");
        boolean ng = neg(s, negated, main);
        int a = s.termTh[si], b = s.termTh[oi];
        for (Tgt tg : terms.get(main).head.a().t()) {
            String[] r = lx.rel.get(tg.phrase());
            St c = s.copy();
            Th x = c.t(a), y = c.t(b);
            if (!r[0].equals(x.type) || !r[1].equals(y.type) || x.id == y.id) continue;
            String prop = tg.phrase().substring(tg.phrase().indexOf('.') + 1);
            boolean linked = (y.owner == x.id && (prop.equals(y.word) || B.singular(prop).equals(y.word))) || (x.owner == y.id && inversePair(x.type, y.type, tg.phrase(), x.word));
            if (ng) {
                if (!r[2].equals("ENTITY") || linked) throw new Fail("!a negated relation word that cannot be written");
                c.lines.add(new Ln(join(x.block, y.block), "{" + x.id + "}'s " + prop + " is not {" + y.id + "}"));
                out.add(c);
                continue;
            }
            if (linked) { out.add(c); continue; }
            boolean fresh = y.mode == ROOT && y.owner < 0 && y.name == null && y.label == null && y.event == null && !y.occurs && !c.negThing(y) && y.id >= c.conjStart;
            if (r[2].equals("ENTITY")) {
                if (fresh) { y.mode = PATH; y.owner = x.id; y.word = prop; y.block = x.block; }
                else c.lines.add(new Ln(join(x.block, y.block), "{" + x.id + "}'s " + prop + " is {" + y.id + "}"));
            } else {
                if (y.mode != ROOT || y.owner >= 0 || y.event != null || y.occurs || c.negThing(y) || x.owner == y.id) throw new Fail("!a list relation to a thing that already has an owner");
                y.mode = HAS; y.owner = x.id; y.word = B.singular(prop); y.block = x.block;
            }
            out.add(c);
        }
    }

    /** `x.word` is the word of the property that, with `via`, makes one inverse pair between the two types. */
    private boolean inversePair(String xt, String yt, String via, String word) {
        for (List<Rel> g : relations(xt, yt)) {
            boolean has = false;
            for (Rel r : g) if (r.key().equals(via)) has = true;
            if (!has || g.size() < 2) continue;
            for (Rel r : g) if (r.prop().equals(word) || B.singular(r.prop()).equals(word)) return true;
        }
        return false;
    }

    private void sameDiff(St s, List<T> terms, boolean[] used, boolean[] negated, int main, List<St> out) {
        T op = terms.get(main);
        List<Integer> things = new ArrayList<>();
        for (int k = 0; k < main; k++) if (terms.get(k).tk == TK.NP && s.termTh[k] >= 0) things.add(k);
        if (things.size() != 2 || main + 1 >= terms.size() || terms.get(main + 1).tk != TK.PROP) throw new Fail("!`same` / `different` outside `X and Y have the same P`");
        if (negated[main]) throw new Fail("!negated same / different");
        int pk = main + 1;
        Th a = s.t(s.termTh[things.get(0)]), b = s.t(s.termTh[things.get(1)]);
        if (a.id == b.id) throw new Fail("the same thing twice");
        for (int k = things.get(0) + 1; k < things.get(1); k++) if (isOp(terms.get(k), K.CONN)) used[k] = true;
        for (Tgt tg : terms.get(pk).head.a().t()) {
            if (!tg.type().equals(a.type) || !hasProp(b.type, tg.phrase())) continue;
            St c = s.copy();
            c.lines.add(new Ln(join(a.block, b.block), "{" + a.id + "} and {" + b.id + "} have " + (op.head.op().equals("SAME") ? "the same " : "different ") + tg.phrase()));
            out.add(c);
        }
        // the noun-phrase targets (relations: `the same employer`)
        used[pk] = true;
    }

    /** the terms not used by the main predicate: state words, properties with a value / literal / property, things after the copula, events. */
    private List<St> rest(St s0, List<T> terms, boolean[] used, boolean[] negated) {
        int n = terms.size();
        List<St> sts = new ArrayList<>();
        sts.add(s0);
        for (int k = 0; k < n; k++) {
            if (used[k]) continue;
            T t = terms.get(k);
            List<St> next = new ArrayList<>();
            if (t.tk == TK.PROP && t.pairVal != null) {
                // `has brown hair`: the state word before the property is its value
                for (St x : sts) {
                    boolean ng = neg(x, negated, k);
                    Opd l = operand(x, terms, k);
                    if (l == null) continue;
                    Tgt pt = x.termPropT[k];
                    for (Tgt vt : t.pairVal.a().t()) {
                        if (!vt.type().equals(pt.type()) || !vt.phrase().equals(pt.phrase())) continue;
                        St y = x.copy();
                        y.lines.add(new Ln(l.block(), l.text() + " is " + ((ng ^ vt.neg()) ? "not " : "") + vt.value()));
                        next.add(y);
                    }
                }
                used[k] = true;
                sts = next;
                continue;
            }
            if (t.tk == TK.PROP) {
                int ri = k + 1;
                if (ri < n && isOp(terms.get(ri), K.NEG)) ri++;
                if (ri >= n || (used[ri] && !(terms.get(ri).tk == TK.NP && terms.get(ri).afterCopula))) throw new Fail("a property with nothing said of it (`" + t.head.surface() + "`)");
                T r = terms.get(ri);
                if (negated[k] && negated[ri]) throw new Fail("!two negations on one property");
                final int rk = ri;
                for (St x : sts) {
                    // `does not have a status of overdue` (negation before the property) = `the status is not overdue`
                    boolean neg = neg(x, negated, k) | neg(x, negated, ri);
                    int ow = x.termOwner[k];
                    if (ow >= 0 && r.tk == TK.VAL && (x.t(ow).mode == COLL || x.negThing(x.t(ow)))) {
                        // `at least 3 invoices with status overdue`, `no invoice with status pending`: a state word of the counted things
                        Tgt pt = x.termPropT[k];
                        for (Tgt vt : r.head.a().t()) {
                            if (!vt.type().equals(pt.type()) || !vt.phrase().equals(pt.phrase()) || (neg ^ vt.neg())) continue;
                            St y = x.copy();
                            Th c = y.t(ow);
                            if (sameProp(c, vt)) continue;
                            c.mods.add(vt.value());
                            c.filters.add("#" + vt.phrase());
                            next.add(y);
                        }
                        continue;
                    }
                    Opd l = operand(x, terms, k);
                    if (l == null) continue;
                    if (r.tk == TK.VAL) {
                        Tgt pt = x.termPropT[k];
                        for (Tgt vt : r.head.a().t()) {
                            if (!vt.type().equals(pt.type()) || !vt.phrase().equals(pt.phrase())) continue;
                            St y = x.copy();
                            y.lines.add(new Ln(l.block(), l.text() + " is " + ((neg ^ vt.neg()) ? "not " : "") + vt.value()));
                            next.add(y);
                        }
                    } else if (r.tk == TK.LIT || ((r.tk == TK.PROP || r.tk == TK.NP || r.tk == TK.SEL) && r.afterCopula)) {
                        Opd rv = operand(x, terms, rk);
                        if (rv == null || rv.kind().equals("THING")) continue;
                        St y = x.copy();
                        y.lines.add(new Ln(join(l.block(), rv.block()), l.text() + (neg ? " is not " : " is ") + rv.text()));
                        next.add(y);
                    }
                }
                used[k] = used[rk] = true;
                sts = next;
                continue;
            }
            if (t.tk == TK.VAL) {
                int anc = fix ? anchor(terms, k) : -1;
                for (St x : sts) { boolean ng = neg(x, negated, k); for (int c : anc >= 0 ? anchorThings(x, terms, anc) : conjThings(x, n)) next.addAll(withState(x, c, t.head, ng)); }
                used[k] = true;
                sts = next;
                continue;
            }
            if (t.tk == TK.OP && t.head.k() == K.OCCURS) {
                for (St x : sts) {
                    int ev = -1;
                    for (int q = k - 1; q >= 0; q--) if (x.termTh[q] >= 0) { ev = x.termTh[q]; break; }
                    if (ev < 0 || !isEvent(x.t(ev).type) || x.t(ev).mode != ROOT || x.t(ev).occurs || x.negThing(x.t(ev))) continue;
                    St y = x.copy();
                    y.t(ev).occurs = true;
                    next.add(y);
                }
                used[k] = true;
                sts = next;
                continue;
            }
            if (t.tk == TK.OP && t.head.k() == K.EVENT) {
                if (!t.firstPre.contains("a") && !t.firstPre.contains("an")) throw new Fail("an event clause without `a`");
                Tgt tg = t.head.a().t().get(0);
                for (St x : sts) {
                    St y = x.copy();
                    Th e = newThing(y, tg.type(), null);
                    e.mode = ROOT; e.event = tg.phrase();
                    y.termTh[k] = e.id;
                    next.add(y);
                }
                used[k] = true;
                sts = next;
                continue;
            }
            if (t.tk == TK.LIT) throw new Fail("a value with nothing it is said of (`" + t.head.surface() + "`)");
            if (t.tk == TK.AGG) {
                // `the number of pets of Nina is 0` (after the count's own filter and window, if any)
                int ri = k + 1;
                while (ri < n && used[ri] && !isOp(terms.get(ri), K.NEG)) ri++;
                if (ri < n && isOp(terms.get(ri), K.NEG)) ri++;
                if (ri >= n || used[ri] || terms.get(ri).tk != TK.LIT || !terms.get(ri).afterCopula) throw new Fail("an aggregate with no comparison");
                for (St x : sts) {
                    boolean ng = neg(x, negated, ri);
                    Opd l = operand(x, terms, k);
                    if (l == null) continue;
                    St y = x.copy();
                    y.lines.add(new Ln(l.block(), l.text() + (ng ? " is not " : " is ") + terms.get(ri).head.a().lv()));
                    next.add(y);
                }
                used[k] = used[ri] = true;
                sts = next;
                continue;
            }
            throw new Fail("not every piece is used: " + t);
        }
        // things after the copula: `the destination of flight A is the origin of flight B` (definite: identity of two things)
        List<St> fin = new ArrayList<>();
        for (St x : sts) {
            St y = x;
            boolean ok = true;
            for (int k = 1; k < n && ok; k++) {
                T t = terms.get(k);
                if (!(t.tk == TK.NP || t.tk == TK.SEL) || !t.afterCopula || t.det.equals("INDEF") || t.neg || t.quantOp != null) continue;
                int j = -1;
                for (int q = k - 1; q >= 0; q--) if ((terms.get(q).tk == TK.NP || terms.get(q).tk == TK.SEL) && !terms.get(q).afterCopula) { j = q; break; }
                if (j < 0) { ok = false; break; }
                Opd a = operand(y, terms, j), b = operand(y, terms, k);
                if (a == null || b == null || a.thing() == b.thing()) { ok = false; break; }
                y = y.copy();
                y.lines.add(new Ln(join(a.block(), b.block()), a.text() + (neg(y, negated, k) ? " is not " : " is ") + b.text()));
            }
            if (ok) fin.add(y);
        }
        return fin;
    }

    // ------------------------------------------------------------------ rendering a reading as canonical lines

    List<String> render(St s) {
        Set<String> labels = new LinkedHashSet<>();
        for (Th x : s.th) if (x.label != null) labels.add(x.label);
        for (Th x : s.th) if (x.name != null && x.label == null) {
            String l = x.name.substring(0, 1).toUpperCase();
            if (labels.contains(l)) for (char c = 'A'; c <= 'Z'; c++) if (!labels.contains(String.valueOf(c))) { l = String.valueOf(c); break; }
            x.label = l;
            labels.add(l);
        }
        Map<String, Integer> plain = new LinkedHashMap<>();
        for (Th x : s.th) if ((x.mode == ROOT || x.mode == HAS) && x.label == null && !s.negThing(x) && x.mode != COLL) plain.merge(x.type, 1, Integer::sum);
        for (var e : plain.entrySet()) if (e.getValue() > 1) throw new Fail("!two things of one type without labels (" + word(e.getKey()) + ")");
        Map<Integer, List<String>> byBlock = new LinkedHashMap<>();
        byBlock.put(-1, new ArrayList<>());
        for (Blk b : s.blocks) byBlock.put(b.id(), new ArrayList<>());
        List<Integer> order = new ArrayList<>();
        Set<Integer> placed = new LinkedHashSet<>();
        for (int guard = 0; guard <= s.th.size() && placed.size() < s.th.size(); guard++)
            for (Th x : s.th) if (!placed.contains(x.id) && (x.owner < 0 || placed.contains(x.owner))) { placed.add(x.id); order.add(x.id); }
        if (placed.size() < s.th.size()) throw new Fail("!cyclic relations");
        // a related thing written as a path but never mentioned again still has to exist: `<owner> has a <type>`
        Set<Integer> mentioned = new LinkedHashSet<>();
        for (Ln l : s.lines) for (int id : ids(l.tpl())) mentioned.add(id);
        for (Th x : s.th) if (x.owner >= 0) mentioned.add(x.owner);
        for (int id : order) {
            Th x = s.t(id);
            List<String> bl = byBlock.get(x.block);
            boolean neg = s.negThing(x);
            String mods = x.mods.isEmpty() ? "" : String.join(" ", x.mods) + " ";
            if (neg) {
                String w = x.mode == ROOT ? word(x.type) : B.singular(x.word);
                bl.add(0, x.mode == ROOT ? "there is " + art(mods + w) + " " + mods + w : ref(s, s.t(x.owner)) + " has " + art(mods + w) + " " + mods + w);
                continue;
            }
            switch (x.mode) {
                case ROOT -> {
                    if (x.event != null) bl.add(x.event);
                    else if (x.occurs) bl.add(art(word(x.type)) + " " + word(x.type) + lab(x) + " occurs");
                    else bl.add("there is " + art(word(x.type)) + " " + word(x.type) + lab(x));
                    if (x.name != null) bl.add(ref(s, x) + "'s name is \"" + x.name + "\"");
                }
                case HAS -> bl.add(ref(s, s.t(x.owner)) + " has " + art(x.word) + " " + x.word + lab(x));
                case PATH -> { if (!mentioned.contains(x.id)) bl.add(ref(s, s.t(x.owner)) + " has " + art(word(x.type)) + " " + word(x.type)); }
                case COLL -> { if (x.aggOp == null) bl.add(countLine(s, x)); }
                default -> { }
            }
        }
        for (Ln l : s.lines) byBlock.get(l.block()).add(fill(s, l.tpl()));
        for (int bi = s.blocks.size() - 1; bi >= 0; bi--) {
            Blk b = s.blocks.get(bi);
            Th x = s.t(b.neg());
            List<String> inner = byBlock.get(b.id());
            String one = negLine(s, x, inner.subList(1, inner.size()));
            List<String> target = byBlock.get(b.parent());
            if (one != null) target.add(one);
            else {
                target.add("none of:");
                target.add(">all of:");
                if (x.window != null) throw new Fail("!a negated thing with a window and further conditions");
                for (String l : inner) target.add(">>" + l);
                for (String l : x.filterLines) target.add(">>" + fill(s, l));
            }
        }
        return byBlock.get(-1);
    }

    private static List<Integer> ids(String tpl) {
        List<Integer> out = new ArrayList<>();
        int i = tpl.indexOf('{');
        while (i >= 0) { int j = tpl.indexOf('}', i); out.add(Integer.parseInt(tpl.substring(i + 1, j))); i = tpl.indexOf('{', j); }
        return out;
    }

    private static List<String> realFilters(Th x) { List<String> o = new ArrayList<>(); for (String f : x.filters) if (!f.startsWith("#")) o.add(f); return o; }

    /** the one-line forms of a negation: `X has no pending invoices`, `there is no suspended customer`, `X has had no payment in the last 60 days`, a count of 0. */
    private String negLine(St s, Th x, List<String> rest) {
        if (!rest.isEmpty()) return null;
        String mods = x.mods.isEmpty() ? "" : String.join(" ", x.mods) + " ";
        List<String> f = realFilters(x);
        if (x.mode == ROOT) return f.isEmpty() && x.window == null ? "there is no " + mods + word(x.type) : null;
        String owner = ref(s, s.t(x.owner));
        if (f.isEmpty() && x.window == null) return owner + " has no " + mods + x.word;
        if (f.isEmpty() && x.mods.isEmpty()) return owner + " has had no " + B.singular(x.word) + " in the last " + x.window;
        if (f.size() > 1) return null;
        return "the number of " + mods + x.word + " of " + owner + (f.isEmpty() ? "" : " " + f.get(0)) + (x.window == null ? "" : " in the last " + x.window) + " is 0";
    }

    private String countLine(St s, Th x) {
        String mods = x.mods.isEmpty() ? "" : String.join(" ", x.mods) + " ";
        String owner = ref(s, s.t(x.owner));
        List<String> f = realFilters(x);
        if (f.size() > 1) throw new Fail("!a count with two filters");
        String filt = f.isEmpty() ? "" : " " + f.get(0);
        if ("HAD".equals(x.quantOp)) {
            String sing = B.singular(x.word);
            if (f.isEmpty() && x.mods.isEmpty()) return owner + " has had " + art(sing) + " " + sing + " in the last " + x.window;
            return "the number of " + mods + x.word + " of " + owner + filt + " in the last " + x.window + " is at least 1";
        }
        String q = x.quantOp.equals("GE") ? "at least" : x.quantOp.equals("LE") ? "at most" : "exactly";
        if (f.isEmpty() && x.window == null) return owner + " has " + q + " " + x.quantN + " " + mods + x.word;
        String cmp = x.quantOp.equals("GE") ? "is at least " : x.quantOp.equals("LE") ? "is at most " : "is ";
        return "the number of " + mods + x.word + " of " + owner + filt + (x.window == null ? "" : " in the last " + x.window) + " " + cmp + x.quantN;
    }

    private String lab(Th x) { return x.label == null ? "" : " " + x.label; }

    static String art(String w) { return w.matches("(?i)^[aeiou].*") ? "an" : "a"; }

    String ref(St s, Th x) {
        String mods = x.mods.isEmpty() ? "" : String.join(" ", x.mods) + " ";
        switch (x.mode) {
            case PATH -> { return ref(s, s.t(x.owner)) + "'s " + x.word; }
            case SEL -> { return "the " + (x.selOp.equals("LATEST") ? "most recent" : "earliest") + " " + mods + word(x.type) + " of " + ref(s, s.t(x.owner)); }
            case COLL -> {
                if (x.aggOp == null) throw new Fail("!a count used as a value");
                String owner = ref(s, s.t(x.owner));
                List<String> f = realFilters(x);
                if (x.aggOp.equals("COUNT")) {
                    if (f.size() > 1) throw new Fail("!a count with two filters");
                    return "the number of " + mods + x.word + " of " + owner + (f.isEmpty() ? "" : " " + f.get(0)) + (x.window == null ? "" : " in the last " + x.window);
                }
                if (!f.isEmpty() || x.window != null) throw new Fail("!an aggregate with a filter or window");
                return switch (x.aggOp) {
                    case "SUM" -> "the sum of the " + mods + word(x.type) + " " + Lx.pluralPhrase(x.aggProp) + " of " + owner;
                    case "AVG" -> "the average " + mods + word(x.type) + " " + x.aggProp + " of " + owner;
                    case "MAX" -> "the highest " + mods + word(x.type) + " " + x.aggProp + " of " + owner;
                    default -> "the lowest " + mods + word(x.type) + " " + x.aggProp + " of " + owner;
                };
            }
            default -> { return x.label != null ? word(x.type) + " " + x.label : "the " + word(x.type); }
        }
    }

    private String fill(St s, String tpl) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < tpl.length()) {
            char c = tpl.charAt(i);
            if (c == '{') { int j = tpl.indexOf('}', i); sb.append(ref(s, s.t(Integer.parseInt(tpl.substring(i + 1, j))))); i = j + 1; }
            else { sb.append(c); i++; }
        }
        return sb.toString();
    }
}
