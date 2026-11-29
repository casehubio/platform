package io.casehub.template.registry.nlp.svo.experiment1015c;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THROWAWAY experiment (#1015 round 3): pre-tokeniser. Quoted text, money, percentages and dates stay one token;
 * possessive 's is its own token; a single capital letter after the first token is a label ("#A").
 */
final class Tok {
    private static final Pattern P = Pattern.compile("\"[^\"]*\"|\\S+");

    static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        s = s.replace('’', '\'').replace('“', '"').replace('”', '"');
        Matcher m = P.matcher(s);
        while (m.find()) {
            String raw = m.group();
            if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) { out.add(raw); continue; }
            List<String> trail = new ArrayList<>();
            while (raw.length() > 1 && ",.;".indexOf(raw.charAt(raw.length() - 1)) >= 0) {
                trail.add(0, raw.substring(raw.length() - 1));
                raw = raw.substring(0, raw.length() - 1);
            }
            boolean poss = raw.length() > 2 && raw.toLowerCase().endsWith("'s");
            String base = poss ? raw.substring(0, raw.length() - 2) : raw;
            if (base.matches("[A-Z]") && !out.isEmpty()) out.add("#" + base);
            else out.add(base.toLowerCase());
            if (poss) out.add("'s");
            out.addAll(trail);
        }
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
