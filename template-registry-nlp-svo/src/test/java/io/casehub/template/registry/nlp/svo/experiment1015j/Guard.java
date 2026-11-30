package io.casehub.template.registry.nlp.svo.experiment1015j;

import io.casehub.template.registry.nlp.svo.experiment1015j.B.M;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Atom;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Item;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.K;
import io.casehub.template.registry.nlp.svo.experiment1015j.Lx.Tgt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * THROWAWAY (#1015 round 11): the parts of stage FIX (exp3/round11/safety-rules.md sections 2–4) that apply to every layer.
 * The earlier layers (L0, L1, L2 and the round 9 stages) are called unchanged; where their behaviour cannot be changed, the rule
 * is applied as a check on the statement (before any layer) or on the final tree (after any layer), and a reading that breaks
 * it is discarded. The assembler (Asm) also implements sections 2 and 4 in its own assembly.
 * <ul>
 * <li>text checks: 3.1 every sentence has a verb; 3.2 no question, command, wish or conditional, a question word is never glue;
 * 3.3 `has` / `have` + past participle only in the fixed change phrases;</li>
 * <li>tree checks: 2.4 no comparison of a value with itself; 2.3 a name followed by a possessive and a kind word is not given
 * that kind; 2.5 an indefinite inside a negated or quantified subject is not introduced outside the negation; 4 a name whose
 * type the statement states has that type.</li>
 * </ul>
 */
final class Guard {

    static final Set<String> WH = Set.of("which", "what", "who", "whom", "whose", "where", "when", "why", "how");
    static final Set<String> AUX_START = Set.of("is", "are", "was", "were", "does", "do", "did", "has", "have", "had", "can", "could", "should", "would", "will", "shall", "may", "might", "must");
    static final Set<String> WISH = Set.of("should", "must", "want", "wants", "wish", "wishes", "hope", "hopes", "need", "needs", "ought", "would", "could", "might", "may", "shall", "will", "let", "please", "ensure", "make");
    static final Set<String> COND = Set.of("if", "unless", "when", "whenever", "provided", "suppose", "assuming");
    static final Set<String> IMPERATIVE = Set.of("find", "show", "list", "check", "tell", "give", "get", "notify", "flag", "suspend", "escalate", "set", "send", "alert", "report", "count", "select", "return", "display", "mark", "add", "remove", "delete", "create", "update", "verify", "look", "see");
    static final Set<String> VERB_GLUE = Set.of("is", "are", "has", "have", "does", "do");
    static final Set<String> IRREGULAR_PP = Set.of("been", "paid", "made", "done", "gone", "given", "taken", "sent", "sold", "bought", "left", "held", "become", "run", "won", "lost",
            "flown", "driven", "seen", "shown", "grown", "known", "risen", "fallen", "begun", "broken", "chosen", "frozen", "spoken", "stolen", "written", "set", "put", "cut", "shut",
            "spent", "built", "kept", "met", "read", "got", "gotten", "come", "lent", "brought", "caught", "taught", "found", "told", "said", "sung", "drawn", "worn", "torn", "eaten", "hidden", "ridden");

    private static List<List<Integer>> sentences(List<Item> items) {
        List<List<Integer>> out = new ArrayList<>();
        List<Integer> cur = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            String s = items.get(i).surface();
            if (List.of(".", ";", "!", "|", "?").contains(s)) { if (!cur.isEmpty()) out.add(cur); cur = new ArrayList<>(); continue; }
            cur.add(i);
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    /** sections 3.1–3.3: null when the statement may be read, else the rule it breaks. */
    static String text(M m, Lx lx, String text) {
        List<Item> items = lx.classify(text);
        List<String> toks = new ArrayList<>();
        for (String t : Lx.tokens(text)) toks.add(t.toLowerCase());
        // 3.2 questions, commands, wishes, conditionals
        if (toks.contains("?")) return "3.2 a question";
        for (Item it : items) {
            if (isName(it)) continue;   // `Mark`, `May`: a name, not the word
            for (String t : it.surface().toLowerCase().split(" ")) {
                if (COND.contains(t)) return "3.2 a conditional (`" + t + "`)";
                if (WISH.contains(t)) return "3.2 a wish or command (`" + t + "`)";
            }
        }
        for (List<Integer> s : sentences(items)) {
            int f = s.get(0);
            String w = items.get(f).surface().toLowerCase();
            if (w.startsWith("all of")) {   // the schema keyword `all of:` before the items
                if (s.size() < 2) continue;
                f = s.get(1);
                w = items.get(f).surface().toLowerCase();
            }
            if (isName(items.get(f))) continue;
            String first = w.split(" ")[0];
            if (WH.contains(first)) return "3.2 a question word (`" + first + "`)";
            if (AUX_START.contains(first)) return "3.2 a question (`" + first + "` first)";
            if (IMPERATIVE.contains(first)) return "3.2 a command (`" + first + "`)";
        }
        // 3.3 has / have + past participle, except the fixed change phrases (`has just become`, `has had`)
        for (int i = 0; i + 1 < toks.size(); i++) {
            if (!toks.get(i).equals("has") && !toks.get(i).equals("have")) continue;
            int j = i + 1;
            while (j < toks.size() && List.of("not", "n't", "never", "already", "also", "recently", "ever").contains(toks.get(j))) j++;
            if (j >= toks.size()) break;
            String p = toks.get(j);
            if (p.equals("just") || p.equals("had")) continue;
            if (participle(lx, p)) return "3.3 `" + toks.get(i) + " " + p + "` (perfect tense)";
        }
        // 3.1 every sentence needs a verb (headline fragments, bare lists)
        for (List<Integer> s : sentences(items)) {
            boolean verb = false;
            for (int i : s) {
                Item it = items.get(i);
                String low = it.surface().toLowerCase();
                for (Atom a : it.alts()) {
                    if (a.k() == K.GLUE && VERB_GLUE.contains(low)) verb = true;
                    if (a.k() == K.CHG || a.k() == K.HASHAD || a.k() == K.OCCURS || a.k() == K.EVENT) verb = true;
                    if (a.k() == K.CMP && List.of("exceeds", "exceed", "equals", "differs from", "equals or exceeds").contains(low)) verb = true;
                    if (a.k() == K.NEG && low.equals("n't")) verb = true;
                    // an alias phrase that is a verb (`works for`, `costs`, `is worth`, `starts`), not a noun of the model
                    if ((a.k() == K.NOUN || a.k() == K.PROP || a.k() == K.CMPPROP || a.k() == K.VALUE) && !modelNoun(m, lx, low) && verbForm(low)) verb = true;
                    if ((a.k() == K.PROP || a.k() == K.CMPPROP || a.k() == K.NOUN || a.k() == K.VALUE) && List.of(low.split(" ")).stream().anyMatch(VERB_GLUE::contains)) verb = true;
                }
            }
            if (!verb) return "3.1 a part without a verb";
        }
        // 2.2 a modifier after two coordinated noun phrases (`an invoice and a payment over $1,000`, `... of $500`, `... with ...`) may
        // attach to the last one or to both; the earlier layers generate one of them, so the statement is rejected
        String coord = coordinatedModifier(items);
        if (coord != null) return coord;
        // 3.1 a coordinated part without a verb of its own after a negated part (`is not overdue and paid`): its verb is not stated
        // (`is paid` or `is not paid`)
        List<Atom> first = new ArrayList<>();
        for (Item it : items) first.add(it.alts().get(0));
        boolean negPart = false;
        for (int i = 0; i < items.size(); i++) {
            String s = items.get(i).surface().toLowerCase();
            Atom a = first.get(i);
            if (List.of(".", ";", "!", "|").contains(s)) { negPart = false; continue; }
            if (a.k() == K.NEG) negPart = true;
            if (negPart && (s.equals("and") || s.equals(",")) && i + 1 < items.size()) {
                int j = i + 1;
                Atom b = first.get(j);
                boolean verbless = b.k() == K.VALUE || (b.k() == K.NEG && j + 1 < items.size() && first.get(j + 1).k() == K.VALUE);
                if (verbless && !(j + 1 < items.size() && (first.get(j + 1).k() == K.NOUN))) return "3.1 a part without its own verb after a negated part (`" + items.get(j).surface() + "`)";
                negPart = false;
            }
        }
        return null;
    }

    private static boolean art(String s) { return List.of("a", "an", "the", "some").contains(s); }

    /**
     * Section 2.2 for the layers that generate one attachment only: (i) `<noun> and [a] [state words] <noun>` followed by a
     * comparison, `of <amount>` or a modifier marker: the modifier may attach to the last noun or to both; (ii) `<object noun>
     * with <property ...> and [a] <property>`: the coordinated property may continue the with-phrase or be a second object.
     */
    private static String coordinatedModifier(List<Item> items) {
        int n = items.size();
        List<Atom> f = new ArrayList<>();
        for (Item it : items) f.add(it.alts().get(0));
        for (int i = 0; i + 2 < n; i++) {
            if (f.get(i).k() != K.NOUN || !items.get(i + 1).surface().equalsIgnoreCase("and")) continue;
            int j = i + 2;
            while (j < n && art(items.get(j).surface().toLowerCase())) j++;
            while (j < n && f.get(j).k() == K.VALUE) j++;
            if (j >= n || f.get(j).k() != K.NOUN) continue;
            int k = j + 1;
            if (k >= n) continue;
            String s = items.get(k).surface().toLowerCase();
            Atom b = f.get(k);
            boolean mod = (b.k() == K.CMP && !b.postfix()) || MODMARKS.contains(s) || (s.equals("of") && k + 1 < n && f.get(k + 1).k() == K.LIT);
            if (mod) return "2.2 a modifier after two coordinated noun phrases (`" + items.get(i).surface() + " and ... " + items.get(j).surface() + " " + items.get(k).surface() + "`): the last or both";
        }
        for (int i = 1; i + 1 < n; i++) {
            if (!items.get(i).surface().equalsIgnoreCase("with") || (f.get(i - 1).k() != K.NOUN && f.get(i - 1).k() != K.VALUE)) continue;
            // the noun before `with` is an object (`has a dog with ...`), not the subject
            boolean object = false;
            for (int q = i - 2; q >= 0 && q >= i - 4; q--) { String s = items.get(q).surface().toLowerCase(); if (s.equals("has") || s.equals("have")) object = true; if (f.get(q).k() == K.NOUN) break; }
            if (!object) continue;
            for (int k = i + 1; k + 1 < n; k++) {
                String s = items.get(k).surface().toLowerCase();
                if (List.of(".", ";", "!", "|").contains(s)) break;
                if (!s.equals("and")) continue;
                int j = k + 1;
                while (j < n && art(items.get(j).surface().toLowerCase())) j++;
                if (j < n && f.get(j).k() == K.PROP) return "2.2 `with ... and " + items.get(j).surface() + "`: a property of the with-noun or of the subject";
                break;
            }
        }
        return null;
    }

    static final Set<String> MODMARKS = Set.of("with", "whose", "that", "which", "who");

    /** a phrase that is a type word, a property phrase or a plural of one in the model (not an alias). */
    private static boolean modelNoun(M m, Lx lx, String phrase) {
        if (m.typeWords.containsKey(phrase) || m.typePlurals.containsKey(phrase)) return true;
        for (var ps : m.props.values()) for (String p : ps.keySet()) if (p.equals(phrase)) return true;
        for (List<String> vs : m.enums.values()) if (vs.contains(phrase)) return true;
        return false;
    }

    private static boolean isName(Item it) {
        for (Atom a : it.alts()) if (a.k() == K.LIT && "name".equals(a.lk())) return true;
        return false;
    }

    /** a relation alias in verb position (`works for`, `owns`, `employs`): its first word is an -s verb form or a participle. */
    private static boolean verbForm(String phrase) {
        String w = phrase.split(" ")[0];
        return (w.endsWith("s") && !w.endsWith("ss")) || w.endsWith("ed") || IRREGULAR_PP.contains(w) || phrase.contains(" by") || phrase.contains(" for") || phrase.contains(" at") || phrase.contains(" from") || phrase.contains(" to");
    }

    static boolean participle(Lx lx, String w) {
        if (IRREGULAR_PP.contains(w)) return true;
        if (w.length() <= 4 || !w.endsWith("ed")) return false;
        List<Atom> as = lx.model.get(w);
        if (as != null) for (Atom a : as) if (a.k() == K.NOUN || a.k() == K.PROP) return false;
        return true;
    }

    // ------------------------------------------------------------------ tree checks

    /** sections 2.3, 2.4, 2.5, 4 on a final tree: null when the reading is kept, else why it is discarded. */
    static String tree(M m, Lx lx, String text, String norm) {
        TreeFacts tf = TreeFacts.of(m, norm);
        // 2.4 a comparison of a value with itself
        for (TreeFacts.Cmp c : tf.cmps) if (c.args().size() == 2 && c.args().get(0).equals(c.args().get(1))) return "2.4 a comparison of `" + c.args().get(0) + "` with itself";
        List<Item> items = lx.classify(text);
        List<Atom> first = new ArrayList<>();
        for (Item it : items) first.add(it.alts().get(0));
        // 2.3 `Mark's dog`, `Mark has a dog`, `Mark has the dog`: the kind word is a new thing, never Mark's own kind
        for (int i = 0; i < items.size(); i++) {
            Atom a = first.get(i);
            if (a.k() != K.LIT || !"name".equals(a.lk())) continue;
            String name = items.get(i).surface();
            int j = i + 1;
            boolean poss = false;
            if (j < items.size() && items.get(j).surface().equals("'s")) { poss = true; j++; }
            else if (j < items.size() && List.of("has", "have").contains(items.get(j).surface().toLowerCase())) {
                poss = true;
                j++;
                if (j < items.size() && List.of("a", "an", "the", "one").contains(items.get(j).surface().toLowerCase())) j++;
            }
            if (!poss) continue;
            // `has a kind dog`: a property word directly before the kind word
            if (j + 1 < items.size() && first.get(j).k() == K.PROP && first.get(j + 1).k() == K.VALUE) j++;
            for (int q = j; q < items.size() && q <= j + 3; q++) {
                // only the state words directly after the possessive (`Mark's black dog`); a property word (`Lucy's eye colour`,
                // `has red hair`) or anything else (`Leo's is red`) ends the search
                if (first.get(q).k() != K.VALUE) break;
                if (q + 1 < items.size() && first.get(q + 1).k() == K.PROP) break;
                for (Atom v : items.get(q).alts()) {
                    if (v.k() != K.VALUE) continue;
                    String vn = valueNoun(v);
                    if (vn == null) continue;
                    for (var e : tf.varName.entrySet()) {
                        if (!e.getValue().equals(name)) continue;
                        Set<String> vals = tf.varValues.getOrDefault(e.getKey(), Set.of());
                        for (Tgt t : v.t()) if (vals.contains(t.value())) return "2.3 `" + name + " ... " + items.get(q).surface() + "` read as " + name + " being a " + items.get(q).surface();
                    }
                }
                if (List.of("and", ",", ".", ";").contains(items.get(q).surface().toLowerCase())) break;
            }
        }
        // 2.5 an indefinite inside a negated or quantified subject stays inside the negation
        String neg = negatedSubjectIndefinite(items, first);
        if (neg != null) {
            for (var e : tf.varType.entrySet()) if (tf.topVars.contains(e.getKey()) && neg.equals(e.getValue()))
                return "2.5 the indefinite " + neg + " of a negated or quantified subject is outside the negation";
        }
        // 4 a stated type of a name
        for (var st : statedNames(m, items, first).entrySet()) {
            for (var e : tf.varName.entrySet()) if (e.getValue().equals(st.getKey()) && !st.getValue().equals(tf.varType.get(e.getKey())))
                return "4 " + st.getKey() + " is stated to be a " + st.getValue() + " but is read as a " + tf.varType.get(e.getKey());
        }
        return null;
    }

    private static String valueNoun(Atom a) {
        Set<String> ts = new LinkedHashSet<>();
        for (Tgt t : a.t()) if (!t.neg() && !"yes".equals(t.value())) ts.add(t.type());
        return ts.size() == 1 ? ts.iterator().next() : null;
    }

    /** `No <noun> of / with / that has a <T> ...` before the verb of its clause: T, else null. */
    private static String negatedSubjectIndefinite(List<Item> items, List<Atom> first) {
        for (int i = 0; i < items.size(); i++) {
            Atom a = first.get(i);
            boolean q = (a.k() == K.NEG && List.of("no", "none").contains(a.op())) || (a.k() == K.QW && List.of("every", "each", "all", "any").contains(a.op()));
            if (!q) continue;
            boolean start = i == 0 || List.of(".", ";", "!", "|", "there", "is", "are", ":").contains(items.get(i - 1).surface().toLowerCase());
            if (!start) continue;
            boolean noun = false;
            for (int j = i + 1; j < items.size(); j++) {
                String s = items.get(j).surface().toLowerCase();
                Atom b = first.get(j);
                if (List.of(".", ";", "!", "|").contains(s)) break;
                if (noun && b.k() == K.GLUE && VERB_GLUE.contains(s) && !List.of("that", "which", "who").contains(items.get(j - 1).surface().toLowerCase())) break;
                if (b.k() == K.NOUN) {
                    if (noun && j > 0 && List.of("a", "an").contains(items.get(j - 1).surface().toLowerCase())) return b.t().get(0).type();
                    noun = true;
                }
                if (b.k() == K.VALUE && noun && j > 0 && List.of("a", "an").contains(items.get(j - 1).surface().toLowerCase())) {
                    // `of an open rental`: the noun follows the state word
                    int k = j + 1;
                    while (k < items.size() && first.get(k).k() == K.VALUE) k++;
                    if (k < items.size() && first.get(k).k() == K.NOUN) return first.get(k).t().get(0).type();
                }
            }
        }
        return null;
    }

    /** section 4: names whose type the statement states. */
    static Map<String, String> statedNames(M m, List<Item> items, List<Atom> first) {
        Map<String, String> out = new LinkedHashMap<>();
        int n = items.size();
        for (int i = 0; i < n; i++) {
            Atom a = first.get(i);
            if (a.k() == K.LIT && "name".equals(a.lk())) {
                String name = items.get(i).surface();
                if (i + 3 < n && items.get(i + 1).surface().equals(",")) {
                    int j = i + 2;
                    if (List.of("a", "an", "the").contains(items.get(j).surface().toLowerCase())) j++;
                    String ty = j < n ? namingType(m, first.get(j)) : null;
                    if (ty != null) { out.putIfAbsent(name, ty); continue; }
                }
                if (i + 3 < n && items.get(i + 1).surface().equalsIgnoreCase("is") && List.of("a", "an").contains(items.get(i + 2).surface().toLowerCase())) {
                    String ty = namingType(m, first.get(i + 3));
                    boolean end = i + 4 == n || List.of(".", ";", "!", "|").contains(items.get(i + 4).surface());
                    if (ty != null && end) out.putIfAbsent(name, ty);
                }
                continue;
            }
            String ty = namingType(m, a);
            if (ty == null || i + 1 >= n) continue;
            int ni = i + 1;
            if (List.of("named", "called").contains(items.get(ni).surface().toLowerCase()) && ni + 1 < n) ni++;
            Atom nx = first.get(ni);
            if (nx.k() == K.LIT && "name".equals(nx.lk())) out.putIfAbsent(items.get(ni).surface(), ty);
            else if (nx.k() == K.LIT && "text".equals(nx.lk())) out.putIfAbsent(items.get(ni).surface().replace("\"", ""), ty);
        }
        return out;
    }

    private static String namingType(M m, Atom a) {
        if (a.k() != K.NOUN || a.plural() || Asm.relOnly(a)) return null;
        String ty = a.t().get(0).type();
        return m.naming.containsKey(ty) ? ty : null;
    }
}
