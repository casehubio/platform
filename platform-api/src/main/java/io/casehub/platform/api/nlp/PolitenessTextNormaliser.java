package io.casehub.platform.api.nlp;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strips deferential hedging from input text to produce a canonical
 * direct-request form, and classifies the degree of politeness present.
 *
 * <p>Implements {@link TextNormaliser} for use in a {@link NormalisationChain}.
 * Callers that need the politeness degree use {@link #analyse(String)} directly.
 *
 * <p>Stateless and thread-safe. Patterns are compiled once at construction.
 */
public final class PolitenessTextNormaliser implements TextNormaliser {

    /**
     * A hedging pattern paired with the politeness degree it signals.
     * The regex must include a named capturing group {@code (?<core>...)}
     * that captures the essential request after the hedge is stripped.
     * Patterns are matched case-insensitively against the full input.
     */
    public record HedgePattern(Pattern regex, PolitenesDegree degree) {}

    private static final PolitenessTextNormaliser DEFAULT =
            new PolitenessTextNormaliser(buildDefaultPatterns());

    private final List<HedgePattern> patterns;

    public PolitenessTextNormaliser(List<HedgePattern> patterns) {
        Objects.requireNonNull(patterns, "patterns");
        this.patterns = List.copyOf(patterns);
    }

    /** Returns a shared instance with the built-in English hedging patterns. */
    public static PolitenessTextNormaliser withDefaultPatterns() {
        return DEFAULT;
    }

    /**
     * Strips hedging and returns the canonical direct-request form.
     * The original lowercased phrasing is included as a variant when
     * hedging was detected, so corpus matchers can still hit on it.
     * {@code normalise(text).canonical()} always equals
     * {@code analyse(text).canonical()}.
     *
     * @throws NullPointerException if text is null
     */
    @Override
    public NormalisedText normalise(String text) {
        Objects.requireNonNull(text, "text");
        PolitenessResult result = analyse(text);
        if (result.degree() == PolitenesDegree.DIRECT) {
            return new NormalisedText(result.canonical(), Set.of());
        }
        String loweredOriginal = text.toLowerCase(Locale.ROOT);
        String canonical = result.canonical();
        Set<String> variants = loweredOriginal.equals(canonical) ? Set.of() : Set.of(loweredOriginal);
        return new NormalisedText(canonical, variants);
    }

    /**
     * Classifies the politeness degree and returns the stripped canonical form.
     *
     * @throws NullPointerException if text is null
     */
    public PolitenessResult analyse(String text) {
        Objects.requireNonNull(text, "text");
        for (HedgePattern hp : patterns) {
            Matcher m = hp.regex().matcher(text);
            if (m.matches()) {
                String core = m.group("core").strip().toLowerCase(Locale.ROOT);
                return new PolitenessResult(hp.degree(), core);
            }
        }
        return new PolitenessResult(PolitenesDegree.DIRECT, text.toLowerCase(Locale.ROOT));
    }

    private static List<HedgePattern> buildDefaultPatterns() {
        // Ordered EXCESSIVE → DEFERENTIAL → POLITE so the most specific match wins.
        // Within DEFERENTIAL, "could you possibly" precedes "could you" to prevent
        // the POLITE "could you" pattern from matching before the DEFERENTIAL one.
        return List.of(
            hp("it\\s+would\\s+be\\s+(?:terribly|very|extremely|awfully)\\s+nice\\s+if\\s+you\\s+could\\s+possibly\\s+(?<core>.+)", PolitenesDegree.EXCESSIVE),
            hp("i(?:'d|\\s+would)\\s+be\\s+ever\\s+so\\s+grateful\\s+if\\s+you\\s+could\\s+possibly\\s+(?<core>.+)", PolitenesDegree.EXCESSIVE),
            hp("it\\s+would\\s+be\\s+(?:nice|great|wonderful|helpful)\\s+if\\s+you\\s+could\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("i(?:'d|\\s+would)\\s+be\\s+grateful\\s+if\\s+you\\s+could\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("i(?:'d|\\s+would)\\s+appreciate\\s+it\\s+if\\s+you\\s+could\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("i(?:'d|\\s+would)\\s+appreciate\\s+if\\s+you\\s+could\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("would\\s+you\\s+mind\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("could\\s+you\\s+possibly\\s+(?<core>.+)", PolitenesDegree.DEFERENTIAL),
            hp("could\\s+you\\s+(?<core>.+)", PolitenesDegree.POLITE),
            hp("would\\s+you\\s+(?<core>.+)", PolitenesDegree.POLITE),
            hp("please\\s+(?<core>.+)", PolitenesDegree.POLITE)
        );
    }

    private static HedgePattern hp(String pattern, PolitenesDegree degree) {
        return new HedgePattern(
                Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
                degree);
    }
}
