package io.casehub.template.registry.nlp.svo.experiment1015d;

import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.TemplateDefinition;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.TemplateSchema;
import io.casehub.template.registry.nlp.svo.SvoMatchingStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 4): the clause shapes as REAL TemplateDefinitions in REAL TemplateNamespaces,
 * indexed by the REAL SvoMatchingStrategy with the REAL tokenizer. Shapes (for diagnostics) are read back from the
 * compiled structure through MatchingStrategy.structuralSummaries.
 */
final class RuleMatcher {

    record Var(String name) {}

    /** elems: String literal token, or Var. */
    record Shape(int ordinal, String template, int patternIndex, String pattern, String display, List<Object> elems, int literals) {}

    static final SvoMatchingStrategy STRATEGY = new SvoMatchingStrategy();
    static final long MAX_STEPS = 5_000_000L;
    static long buildNanos;

    private static final Map<String, Ns> CACHE = new HashMap<>();

    static final class Ns {
        final String name;
        final boolean event;
        final TemplateNamespace namespace;
        final MatchingStrategy.Index index;
        final Map<MatchingStrategy.PatternRef, Shape> shapes = new LinkedHashMap<>();
        final List<String[]> entries;
        Ns(String name, boolean event, TemplateNamespace namespace, MatchingStrategy.Index index, List<String[]> entries) {
            this.name = name; this.event = event; this.namespace = namespace; this.index = index; this.entries = entries;
        }
    }

    /** entries, in registration order: {template name, pattern, display, merged slot "a-b" or null}. */
    static synchronized Ns of(String name, boolean event, List<String[]> entries) {
        StringBuilder key = new StringBuilder(name);
        for (String[] e : entries) key.append('\n').append(e[0]).append('\t').append(e[1]);
        Ns hit = CACHE.get(key.toString());
        if (hit != null) return hit;
        long t0 = System.nanoTime();
        Map<String, List<String>> patterns = new LinkedHashMap<>();
        for (String[] e : entries) patterns.computeIfAbsent(e[0], k -> new ArrayList<>()).add(e[1]);
        Map<String, TemplateDefinition> defs = new LinkedHashMap<>();
        for (var p : patterns.entrySet()) defs.put(p.getKey(), new TemplateDefinition(p.getKey(), p.getValue(), Map.of()));
        TemplateNamespace namespace = new TemplateNamespace(name, defs);
        MatchingStrategy.Index index = STRATEGY.buildIndex(namespace, Tok.REAL);
        Ns ns = new Ns(name, event, namespace, index, List.copyOf(entries));
        Map<String, Integer> seen = new HashMap<>();
        int ordinal = 0;
        for (String[] e : entries) {
            int pi = seen.merge(e[0], 1, Integer::sum) - 1;
            TemplateSchema.StructuralSummary sum = STRATEGY.structuralSummaries(index, e[0]).get(pi);
            List<Object> elems = new ArrayList<>();
            int lit = 0;
            for (TemplateSchema.ElementSummary el : sum.elements()) {
                if (el.kind().equals("LITERAL")) { elems.add(el.surface().toLowerCase()); lit++; }
                else if (e[3] != null && e[3].equals(el.variableName())) for (String part : e[3].split("-")) elems.add(new Var(part));
                else elems.add(new Var(el.variableName()));
            }
            ns.shapes.put(new MatchingStrategy.PatternRef(e[0], pi), new Shape(ordinal++, e[0], pi, e[1], e[2], elems, lit));
        }
        buildNanos += System.nanoTime() - t0;
        CACHE.put(key.toString(), ns);
        return ns;
    }
}
