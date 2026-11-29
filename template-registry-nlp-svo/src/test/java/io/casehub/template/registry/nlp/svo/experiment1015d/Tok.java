package io.casehub.template.registry.nlp.svo.experiment1015d;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.NlpTokenizer;
import io.casehub.template.registry.nlp.svo.LiteralProtectingTokenizer;
import io.casehub.template.registry.nlp.svo.OpenNlpTokenizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * THROWAWAY experiment (#1015 round 4): tokens come from the REAL tokenizer (OpenNLP) behind the literal pre-tokeniser.
 * The rule layer only normalises what it gets: lower case, and a single capital letter after the first token is a label ("#A").
 * Tokens the real tokenizer leaves glued (possessive, trailing punctuation) are split here and COUNTED, not hidden.
 */
final class Tok {
    static final NlpTokenizer OPEN_NLP = new OpenNlpTokenizer();
    static final NlpTokenizer REAL = new LiteralProtectingTokenizer(OPEN_NLP);

    private static final Map<String, List<AnnotatedToken>> CACHE = new HashMap<>();
    static long nanos;
    static int calls;
    static int gluedPossessive;
    static int gluedPunctuation;

    static String prep(String s) {
        return s.replace('’', '\'').replace('“', '"').replace('”', '"');
    }

    /** raw tokens of the real tokenizer (cached). */
    static List<AnnotatedToken> annotated(String s) {
        String p = prep(s);
        List<AnnotatedToken> hit = CACHE.get(p);
        if (hit != null) return hit;
        long t0 = System.nanoTime();
        List<AnnotatedToken> r = REAL.tokenize(p);
        nanos += System.nanoTime() - t0;
        calls++;
        CACHE.put(p, r);
        return r;
    }

    static List<String> tokens(String s) {
        return normalise(annotated(s));
    }

    static List<String> normalise(List<AnnotatedToken> ts) {
        List<String> out = new ArrayList<>();
        for (AnnotatedToken t : ts) {
            String raw = t.surface();
            if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) { out.add(raw); continue; }
            if (LiteralProtectingTokenizer.LITERAL_POS.equals(t.pos())) { out.add(raw.toLowerCase()); continue; }
            List<String> trail = new ArrayList<>();
            while (raw.length() > 1 && ",.;".indexOf(raw.charAt(raw.length() - 1)) >= 0) {
                trail.add(0, raw.substring(raw.length() - 1));
                raw = raw.substring(0, raw.length() - 1);
                gluedPunctuation++;
            }
            boolean poss = raw.length() > 2 && raw.toLowerCase().endsWith("'s");
            if (poss) gluedPossessive++;
            String base = poss ? raw.substring(0, raw.length() - 2) : raw;
            if (base.matches("[A-Z]") && !out.isEmpty()) out.add("#" + base);
            else out.add(base.toLowerCase());
            if (poss) out.add("'s");
            out.addAll(trail);
        }
        return out;
    }

    /** tokens for the real matcher: surface is the normalised token; lemma and POS are not used on the rule path. */
    static List<AnnotatedToken> toAnnotated(List<String> toks) {
        List<AnnotatedToken> out = new ArrayList<>(toks.size());
        for (String t : toks) out.add(new AnnotatedToken(t, t, "X", 0, 0));
        return out;
    }

    static List<String> surfaces(List<AnnotatedToken> ts) {
        List<String> out = new ArrayList<>(ts.size());
        for (AnnotatedToken t : ts) out.add(t.surface());
        return out;
    }

    static String text(List<String> toks) {
        StringBuilder sb = new StringBuilder();
        for (String t : toks) {
            if (t.equals("'s") || t.equals(",") || t.equals(".") || t.equals(";")) { sb.append(t); continue; }
            if (sb.length() > 0) sb.append(' ');
            sb.append(t.startsWith("#") ? t.substring(1) : t);
        }
        return sb.toString();
    }
}
