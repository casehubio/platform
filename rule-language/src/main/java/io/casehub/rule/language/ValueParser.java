package io.casehub.rule.language;

import io.casehub.rule.language.api.tree.Value;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses literal value tokens into typed {@link Value.Literal} instances.
 * <p>
 * Handles: money ({@code $10,000}), numbers ({@code 500}), percentages ({@code 15%}),
 * durations ({@code 90 days}), ISO dates ({@code 2026-01-15}), and quoted text
 * ({@code "Acme Corp"}).
 * <p>
 * The parsed value's Java type determines how it is compared and compiled:
 * <ul>
 *   <li>Money → {@link BigDecimal} with unit "USD"</li>
 *   <li>Whole numbers → {@link Integer} (or {@link Long} if large)</li>
 *   <li>Decimal numbers → {@link BigDecimal}</li>
 *   <li>Durations → {@link Duration}</li>
 *   <li>Dates → {@link LocalDate}</li>
 *   <li>Text → {@link String}</li>
 * </ul>
 */
public final class ValueParser {

    private ValueParser() {}

    private static final Pattern MONEY = Pattern.compile("^[$€£](\\d{1,3}(?:,\\d{3})*|\\d+)(\\.\\d+)?$");
    private static final Pattern NUMBER = Pattern.compile("^(\\d{1,3}(?:,\\d{3})*|\\d+)(\\.\\d+)?(%?)$");
    private static final Pattern DURATION = Pattern.compile("^(\\d+)\\s+(second|seconds|minute|minutes|hour|hours|day|days|week|weeks|month|months|year|years)$");
    private static final Pattern ISO_DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private static final Map<String, Long> UNIT_TO_SECONDS = Map.ofEntries(
            Map.entry("second", 1L), Map.entry("seconds", 1L),
            Map.entry("minute", 60L), Map.entry("minutes", 60L),
            Map.entry("hour", 3600L), Map.entry("hours", 3600L),
            Map.entry("day", 86400L), Map.entry("days", 86400L),
            Map.entry("week", 604800L), Map.entry("weeks", 604800L),
            Map.entry("month", 2592000L), Map.entry("months", 2592000L),  // 30 days
            Map.entry("year", 31536000L), Map.entry("years", 31536000L)   // 365 days
    );

    /**
     * Parse a token or token group into a literal value. Returns null if not a literal.
     *
     * @param text the token text (already normalised by the pre-tokeniser)
     * @return the parsed literal, or null
     */
    public static Value.Literal parse(String text) {
        if (text == null || text.isEmpty()) return null;

        // Quoted text: "Acme Corp"
        if (text.startsWith("\"") && text.endsWith("\"")) {
            String inner = text.substring(1, text.length() - 1);
            return new Value.Literal(inner, text, null);
        }

        // Money: $10,000 or $10,000.50
        Matcher money = MONEY.matcher(text);
        if (money.matches()) {
            String digits = money.group(1).replace(",", "") + (money.group(2) != null ? money.group(2) : "");
            return new Value.Literal(new BigDecimal(digits), text, "USD");
        }

        // Duration: "90 days" (pre-tokeniser merges these)
        Matcher dur = DURATION.matcher(text);
        if (dur.matches()) {
            long n = Long.parseLong(dur.group(1));
            String unit = dur.group(2);
            Long secs = UNIT_TO_SECONDS.get(unit);
            return new Value.Literal(Duration.ofSeconds(n * secs), text, null);
        }

        // ISO date: 2026-01-15
        if (ISO_DATE.matcher(text).matches()) {
            return new Value.Literal(LocalDate.parse(text), text, null);
        }

        // Number or percentage: 500, 10,000, 15%, 3.5
        Matcher num = NUMBER.matcher(text);
        if (num.matches()) {
            String digits = num.group(1).replace(",", "") + (num.group(2) != null ? num.group(2) : "");
            boolean pct = !num.group(3).isEmpty();
            if (pct) {
                return new Value.Literal(new BigDecimal(digits), text, "%");
            }
            if (num.group(2) != null) {
                // Decimal number
                return new Value.Literal(new BigDecimal(digits), text, null);
            }
            // Whole number
            long v = Long.parseLong(digits);
            if (v <= Integer.MAX_VALUE && v >= Integer.MIN_VALUE) {
                return new Value.Literal((int) v, text, null);
            }
            return new Value.Literal(v, text, null);
        }

        return null;
    }
}
