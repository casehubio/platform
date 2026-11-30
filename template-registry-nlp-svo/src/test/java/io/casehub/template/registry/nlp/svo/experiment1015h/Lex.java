package io.casehub.template.registry.nlp.svo.experiment1015h;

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
 * THROWAWAY experiment (#1015 round 9): what the pre-pass knows, all of it read from the data model or from closed word
 * lists in this class. Also the simple tokenizer used by the pre-pass (round 4's tokenizer is used by the checker only).
 */
final class Lex {

    /** closed list of function words; a capitalised word whose lower case is here or in the model is never a name. */
    static final Set<String> FUNCTION = new LinkedHashSet<>(List.of("a", "an", "the", "there", "is", "are", "was", "were", "be", "been", "has", "have", "had", "of", "and", "or",
            "not", "no", "none", "some", "any", "one", "two", "both", "each", "every", "all", "another", "other", "its", "their", "his", "her", "he", "she", "it",
            "they", "them", "him", "this", "that", "these", "those", "which", "who", "whose", "where", "when", "with", "without", "for", "from", "in", "on",
            "at", "to", "by", "as", "than", "more", "less", "most", "least", "over", "under", "above", "below", "after", "before", "within", "between",
            "among", "also", "only", "just", "same", "different", "if", "then", "but", "so", "while", "since", "does", "do", "did", "can", "will",
            "at", "this", "moment", "now", "today", "number", "sum", "highest", "lowest", "largest", "latest", "earliest", "most", "recent", "average",
            "into", "per", "such", "what", "whom", "whether", "either", "neither", "nor", "yes", "true", "false", "rule", "when", "for", "let", "suppose"));

    /** closed list of verbs that end a subject noun phrase (used to find the subject of a clause for ellipsis). */
    static final Set<String> VERBS = Set.of("is", "are", "was", "were", "has", "have", "had", "does", "do", "exceeds", "exceed", "equals", "equal",
            "becomes", "become", "rises", "drops", "falls", "owns", "own", "holds", "hold", "contains", "occurs", "changes", "starts", "ends", "lies",
            "works", "work", "belongs", "made", "placed", "totals", "costs", "departs", "arrives", "leaves");

    static final Set<String> UNITS = Set.of("second", "seconds", "minute", "minutes", "hour", "hours", "day", "days", "week", "weeks", "month", "months", "year", "years");

    private static final Map<String, Lex> CACHE = new HashMap<>();

    static synchronized Lex of(R.M m) { return CACHE.computeIfAbsent(m.name, k -> new Lex(m)); }

    final R.M m;
    /** lower-case type word or plural -> type name. */
    final Map<String, String> types = new LinkedHashMap<>();
    final Set<String> plurals = new LinkedHashSet<>();
    /** type -> property phrase -> {kind, cls}. */
    final Map<String, Map<String, String[]>> props;
    /** relation noun (singular of a list property, or an entity property name) -> owner type -> target type. */
    final Map<String, Map<String, String>> rel = new LinkedHashMap<>();
    /** relation noun plural (list property phrase) -> owner type -> target type. */
    final Map<String, Map<String, String>> relPlural = new LinkedHashMap<>();
    /** state word -> list of "Type.property". */
    final Map<String, List<String>> enumVals = new LinkedHashMap<>();
    final Set<String> known = new LinkedHashSet<>();
    final Set<String> allPropPhrases = new LinkedHashSet<>();

    private Lex(R.M m) {
        this.m = m;
        for (var e : m.typeWords.entrySet()) types.put(e.getKey(), e.getValue());
        for (var e : m.typePlurals.entrySet()) { types.put(e.getKey(), e.getValue()); plurals.add(e.getKey()); }
        this.props = m.props;
        for (var t : props.entrySet()) for (var p : t.getValue().entrySet()) {
            String kind = p.getValue()[0], cls = p.getValue()[1];
            allPropPhrases.add(p.getKey());
            if (kind.equals("LIST") && cls != null && props.containsKey(cls)) {
                relPlural.computeIfAbsent(p.getKey(), k -> new LinkedHashMap<>()).put(t.getKey(), cls);
                rel.computeIfAbsent(R.singular(p.getKey()), k -> new LinkedHashMap<>()).put(t.getKey(), cls);
            }
            if (kind.equals("ENTITY") && cls != null) rel.computeIfAbsent(p.getKey(), k -> new LinkedHashMap<>()).put(t.getKey(), cls);
        }
        for (var e : m.enums.entrySet()) for (String v : e.getValue()) enumVals.computeIfAbsent(v, k -> new ArrayList<>()).add(e.getKey());
        for (String w : types.keySet()) known.addAll(List.of(w.split(" ")));
        for (String p : allPropPhrases) known.addAll(List.of(p.split(" ")));
        known.addAll(enumVals.keySet());
        known.addAll(FUNCTION);
        known.addAll(VERBS);
        known.addAll(UNITS);
    }

    boolean naming() { return !m.naming.isEmpty(); }

    /** the type word to write for a type (Customer -> customer). */
    String word(String type) { String w = m.word.get(type); return w == null ? type.toLowerCase() : w; }

    static String article(String next) { return next.matches("(?i)^[aeiou].*") ? "an" : "a"; }

    /** longest type word (singular or plural) at i: {length, type}; null if none. */
    String[] typeAt(List<String> t, int i) {
        for (int len = 3; len >= 1; len--) {
            if (i + len > t.size()) continue;
            String w = lowJoin(t, i, i + len);
            String ty = types.get(w);
            if (ty != null) return new String[] {String.valueOf(len), ty, plurals.contains(w) ? "p" : "s"};
        }
        return null;
    }

    /** longest relation noun at i: {length, ownerType->targetType map as "O>T;..."}; null if none. */
    String[] relAt(List<String> t, int i) {
        for (int len = 3; len >= 1; len--) {
            if (i + len > t.size()) continue;
            String w = lowJoin(t, i, i + len);
            Map<String, String> r = rel.get(w);
            boolean pl = false;
            if (r == null) { r = relPlural.get(w); pl = r != null; }
            if (r != null) {
                Set<String> targets = new LinkedHashSet<>(r.values());
                return new String[] {String.valueOf(len), String.join(";", targets), pl ? "p" : "s"};
            }
        }
        return null;
    }

    /** longest property phrase of any type at i: {length, phrase}. */
    String[] propAt(List<String> t, int i) {
        for (int len = 3; len >= 1; len--) {
            if (i + len > t.size()) continue;
            String w = lowJoin(t, i, i + len);
            if (allPropPhrases.contains(w)) return new String[] {String.valueOf(len), w};
        }
        return null;
    }

    /**
     * a state word used as a noun ("a dog", "a black cat"): the word belongs to state lists of exactly one type, is preceded by a
     * determiner (possibly with other state words between) and is the last word of its noun phrase. Returns that type or null.
     */
    String enumNounType(List<String> t, int i) {
        String w = t.get(i).toLowerCase();
        List<String> owners = enumVals.get(w);
        if (owners == null) return null;
        Set<String> ts = new LinkedHashSet<>();
        for (String o : owners) ts.add(o.substring(0, o.indexOf('.')));
        if (ts.size() != 1) return null;
        int j = i - 1;
        while (j >= 0 && enumVals.containsKey(t.get(j).toLowerCase())) j--;
        if (j < 0 || !List.of("a", "an", "the", "another", "one").contains(t.get(j).toLowerCase())) return null;
        if (i + 1 < t.size() && (enumVals.containsKey(t.get(i + 1).toLowerCase()) || typeAt(t, i + 1) != null || relAt(t, i + 1) != null)) return null;
        return ts.iterator().next();
    }

    boolean hasProp(String type, String phrase) { Map<String, String[]> p = props.get(type); return p != null && p.containsKey(phrase); }

    /** the money properties of a type. */
    List<String> moneyProps(String type) {
        List<String> out = new ArrayList<>();
        Map<String, String[]> p = props.get(type);
        if (p != null) for (var e : p.entrySet()) if (e.getValue()[0].equals("MONEY")) out.add(e.getKey());
        return out;
    }

    /** a proper name: capitalised, not a single letter (labels), not a model or function word; only where a naming property exists. */
    boolean isName(String tok) {
        if (!naming()) return false;
        if (tok.length() < 2 || !Character.isUpperCase(tok.charAt(0)) || !tok.substring(1).chars().allMatch(Character::isLowerCase)) return false;
        return !known.contains(tok.toLowerCase());
    }

    static boolean isLabel(String tok) { return tok.length() == 1 && Character.isUpperCase(tok.charAt(0)); }

    static String lowJoin(List<String> t, int a, int b) {
        StringBuilder sb = new StringBuilder();
        for (int i = a; i < b; i++) { if (i > a) sb.append(' '); sb.append(t.get(i).toLowerCase()); }
        return sb.toString();
    }

    // ---------------------------------------------------------------- CTX: does the item introduce a thing of this type?

    private static final Set<String> NP_STOP = Set.of("the", "of", "'s", "is", "are", "has", "have", "and", "or", "with", "whose", "that", "which", "who",
            "in", "on", "at", "for", "to", "by", "not", "no", "|", ".", ";", ",", ":", "a", "an", "another", "than", "over", "under");

    /**
     * true if the item introduces a thing of type word w (with letter `label` if given) itself: "a/an/another [up to 2 modifiers]
     * &lt;w&gt;", or a relation noun whose target is w's type ("a passenger" introduces a customer). Uses round 4's tokens (labels as #X).
     */
    boolean introduces(String item, String w, String label) {
        List<String> t = R.tokens(item);
        String type = types.get(w);
        for (int k = 0; k < t.size(); k++) {
            if (!List.of("a", "an", "another").contains(t.get(k))) continue;
            for (int j = k + 1; j <= k + 3 && j < t.size(); j++) {
                String[] ty = typeAt(t, j);
                String found = ty != null ? ty[1] : null;
                int len = ty != null ? Integer.parseInt(ty[0]) : 0;
                if (found == null) {
                    String[] r = relAt(t, j);
                    if (r != null && !r[1].contains(";")) { found = r[1]; len = Integer.parseInt(r[0]); }
                }
                if (found != null) {
                    if (found.equals(type)) {
                        if (label == null) return true;
                        if (j + len < t.size() && t.get(j + len).equals("#" + label)) return true;
                    }
                    break;
                }
                if (NP_STOP.contains(t.get(j))) break;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- tokens

    private static final Pattern TOK = Pattern.compile("\"[^\"]*\"|\\d+(?:-[A-Za-z]+)+|\\$?\\d[\\d,]*(?:\\.\\d+)?%?|[A-Za-z]+(?:-[A-Za-z]+)*|'s|[^\\sA-Za-z0-9]");

    static List<String> tok(String s) {
        List<String> out = new ArrayList<>();
        Matcher mm = TOK.matcher(s);
        while (mm.find()) out.add(mm.group());
        // strip a trailing comma from money/number tokens ("$1,000," -> "$1,000" ",")
        List<String> fixed = new ArrayList<>();
        for (String x : out) {
            if (x.length() > 1 && x.endsWith(",") && x.matches("^\\$?\\d.*")) { fixed.add(x.substring(0, x.length() - 1)); fixed.add(","); }
            else fixed.add(x);
        }
        return fixed;
    }

    static String join(List<String> t) {
        StringBuilder sb = new StringBuilder();
        for (String x : t) {
            boolean glue = x.equals("'s") || x.equals(",") || x.equals(".") || x.equals(";") || x.equals(":") || x.equals("?") || x.equals("!");
            if (sb.length() > 0 && !glue) sb.append(' ');
            sb.append(x);
        }
        return sb.toString().trim();
    }
}
