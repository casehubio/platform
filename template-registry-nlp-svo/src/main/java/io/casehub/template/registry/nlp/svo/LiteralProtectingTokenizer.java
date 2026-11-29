package io.casehub.template.registry.nlp.svo;

import io.casehub.template.registry.AnnotatedToken;
import io.casehub.template.registry.NlpTokenizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * EXPERIMENT #1015 round 4 (additive, new class): pre-tokenisation in front of another tokenizer.
 * Quoted text, money, percentages, numbers, ISO dates and hyphenated terms are cut out of the text before the
 * delegate sees it and come back as ONE token each (surface = lemma = the literal as written, pos = "LIT").
 * The text between the literals is tokenised by the delegate; offsets refer to the original text.
 */
public final class LiteralProtectingTokenizer implements NlpTokenizer {

    public static final String LITERAL_POS = "LIT";

    private static final Pattern PROTECTED = Pattern.compile(
            "\"[^\"]*\""                                                    // quoted text, inner spacing kept
            + "|(?<![\\p{L}\\d])\\d{4}-\\d{2}-\\d{2}(?![\\p{L}\\d])"       // ISO date
            + "|(?<![\\p{L}\\d])[$€£]?(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d+)?%?(?![\\p{L}\\d])" // money, number, percentage
            + "|(?<![\\p{L}\\d-])[\\p{L}\\d]+(?:-[\\p{L}\\d]+)+(?![\\p{L}\\d-])"); // hyphenated term

    private final NlpTokenizer delegate;

    public LiteralProtectingTokenizer(NlpTokenizer delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public List<AnnotatedToken> tokenize(String text) {
        Objects.requireNonNull(text, "text");
        List<AnnotatedToken> out = new ArrayList<>();
        Matcher m = PROTECTED.matcher(text);
        int last = 0;
        while (m.find()) {
            delegateSegment(text, last, m.start(), out);
            out.add(new AnnotatedToken(m.group(), m.group(), LITERAL_POS, m.start(), m.end()));
            last = m.end();
        }
        delegateSegment(text, last, text.length(), out);
        return Collections.unmodifiableList(out);
    }

    private void delegateSegment(String text, int from, int to, List<AnnotatedToken> out) {
        if (from >= to) return;
        String segment = text.substring(from, to);
        if (segment.isBlank()) return;
        for (AnnotatedToken t : delegate.tokenize(segment)) {
            out.add(new AnnotatedToken(t.surface(), t.lemma(), t.pos(), t.start() + from, t.end() + from));
        }
    }
}
