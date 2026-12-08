package io.casehub.yaml.step.plugin;

import io.casehub.platform.api.handler.NamedHandlerRegistry;
import io.casehub.platform.api.nlp.CaseFoldingTextNormaliser;
import io.casehub.platform.api.nlp.TextNormaliser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class MatcherRegistry {

    private static final NamedHandlerRegistry<MatcherContext, MatchResult> REGISTRY =
            new NamedHandlerRegistry<>();

    static {
        REGISTRY.register("contains", (Matcher) MatcherRegistry::matchContains);
        REGISTRY.register("equals", (Matcher) MatcherRegistry::matchEquals);
        REGISTRY.register("matches", (Matcher) MatcherRegistry::matchRegex);
        REGISTRY.register("hasSize", (Matcher) MatcherRegistry::matchHasSize);
        REGISTRY.register("startsWith", (Matcher) MatcherRegistry::matchStartsWith);
        REGISTRY.register("endsWith", (Matcher) MatcherRegistry::matchEndsWith);
        REGISTRY.register("greaterThan", (Matcher) MatcherRegistry::matchGreaterThan);
        REGISTRY.register("greaterThanOrEqual", (Matcher) MatcherRegistry::matchGreaterThanOrEqual);
        REGISTRY.register("lessThan", (Matcher) MatcherRegistry::matchLessThan);
        REGISTRY.register("not-null", (Matcher) (s, e) -> s != null ? MatchResult.pass() : MatchResult.fail("not-null: value is null"));
        REGISTRY.register("not-empty", (Matcher) MatcherRegistry::matchNotEmpty);
        REGISTRY.register("empty", (Matcher) MatcherRegistry::matchEmpty);
        REGISTRY.register("contains-normalised", containsNormalisedMatcher(new CaseFoldingTextNormaliser()));
    }

    private MatcherRegistry() {}

    public static void register(String name, Matcher matcher) {
        REGISTRY.register(name, matcher);
    }

    public static Matcher containsNormalisedMatcher(TextNormaliser normaliser) {
        return (subject, expected) -> matchContainsNormalised(subject, expected, normaliser);
    }

    public static Optional<Matcher> resolve(String name) {
        if (!REGISTRY.contains(name)) return Optional.empty();
        return Optional.of((Matcher) (s, e) -> REGISTRY.dispatch(name, new MatcherContext(s, e)));
    }

    public static boolean isMatcher(String name) {
        return REGISTRY.contains(name);
    }

    private static MatchResult matchContains(Object subject, Object expected) {
        if (subject == null) {
            return MatchResult.fail("contains: subject is null");
        }
        String expectedStr = String.valueOf(expected);
        if (subject instanceof String s) {
            return s.contains(expectedStr)
                    ? MatchResult.pass()
                    : MatchResult.fail("contains: '" + expectedStr + "' — actual value does not contain '" + expectedStr + "'");
        }
        if (subject instanceof Collection<?> c) {
            return c.contains(expected)
                    ? MatchResult.pass()
                    : MatchResult.fail("contains: " + expected + " — collection does not contain element");
        }
        String subjectStr = String.valueOf(subject);
        return subjectStr.contains(expectedStr)
                ? MatchResult.pass()
                : MatchResult.fail("contains: '" + expectedStr + "' — actual value does not contain '" + expectedStr + "'");
    }

    private static MatchResult matchContainsNormalised(Object subject, Object expected, TextNormaliser normaliser) {
        if (subject == null) {
            return MatchResult.fail("contains-normalised: subject is null");
        }
        String expectedStr = String.valueOf(expected);
        String normExpected = normaliser.normalise(expectedStr).canonical();

        if (subject instanceof String s) {
            String normSubject = normaliser.normalise(s).canonical();
            return normSubject.contains(normExpected)
                    ? MatchResult.pass()
                    : MatchResult.fail("contains-normalised: '" + expectedStr + "' — normalised actual does not contain normalised expected");
        }
        if (subject instanceof Collection<?> c) {
            boolean found = c.stream()
                    .map(e -> normaliser.normalise(String.valueOf(e)).canonical())
                    .anyMatch(norm -> norm.equals(normExpected));
            return found
                    ? MatchResult.pass()
                    : MatchResult.fail("contains-normalised: " + expected + " — collection does not contain normalised element");
        }
        String normSubject = normaliser.normalise(String.valueOf(subject)).canonical();
        return normSubject.contains(normExpected)
                ? MatchResult.pass()
                : MatchResult.fail("contains-normalised: '" + expectedStr + "' — normalised actual does not contain normalised expected");
    }

    private static MatchResult matchEquals(Object subject, Object expected) {
        if (subject == null && expected == null) return MatchResult.pass();
        if (subject != null && subject.equals(expected)) return MatchResult.pass();
        if (subject != null && expected != null && String.valueOf(subject).equals(String.valueOf(expected))) {
            return MatchResult.pass();
        }
        return MatchResult.fail("equals: '" + expected + "' — actual was '" + subject + "'");
    }

    @SuppressWarnings("unchecked")
    private static MatchResult matchRegex(Object subject, Object expected) {
        if (subject == null) {return MatchResult.fail("matches: subject is null");}
        if (expected instanceof Map<?, ?> expectedMap) {
            return matchStructural(subject, (Map<String, Object>) expectedMap);
        }
        String pattern = String.valueOf(expected);
        return Pattern.matches(pattern, String.valueOf(subject))
               ? MatchResult.pass()
               : MatchResult.fail("matches: '" + pattern + "' — actual '" + subject + "' does not match");
    }

    @SuppressWarnings("unchecked")
    private static MatchResult matchStructural(Object subject, Map<String, Object> expected) {
        if (!(subject instanceof Map<?, ?> subjectMap)) {
            return MatchResult.fail("matches: structural match requires a map subject, got " + subject.getClass().getSimpleName());
        }
        var failures = new ArrayList<String>();
        for (var entry : expected.entrySet()) {
            String field      = entry.getKey();
            Object constraint = entry.getValue();
            Object actual     = subjectMap.get(field);

            if (constraint instanceof Map<?, ?> constraintMap) {
                for (var ce : ((Map<String, Object>) constraintMap).entrySet()) {
                    String            matcherName     = ce.getKey();
                    Object            matcherExpected = ce.getValue();
                    Optional<Matcher> matcher         = resolve(matcherName);
                    if (matcher.isEmpty()) {
                        failures.add(field + ": unknown matcher '" + matcherName + "'");
                        continue;
                    }
                    MatchResult r = matcher.get().apply(actual, matcherExpected);
                    if (!r.passed()) {
                        failures.add(field + ": " + r.description());
                    }
                }
            } else {
                MatchResult r = matchEquals(actual, constraint);
                if (!r.passed()) {
                    failures.add(field + ": " + r.description());
                }
            }
        }
        if (failures.isEmpty()) {return MatchResult.pass();}
        return MatchResult.fail("matches: structural mismatch —\n  " + String.join("\n  ", failures));
    }


    private static MatchResult matchHasSize(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("hasSize: subject is null");
        int expectedSize = expected instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(expected));
        int actualSize;
        if (subject instanceof Collection<?> c) {
            actualSize = c.size();
        } else if (subject instanceof Map<?, ?> m) {
            actualSize = m.size();
        } else if (subject instanceof String s) {
            actualSize = s.length();
        } else {
            return MatchResult.fail("hasSize: subject is not a collection, map, or string");
        }
        return actualSize == expectedSize
                ? MatchResult.pass()
                : MatchResult.fail("hasSize: " + expectedSize + " — actual size was " + actualSize);
    }

    private static MatchResult matchStartsWith(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("startsWith: subject is null");
        String s = String.valueOf(subject);
        String prefix = String.valueOf(expected);
        return s.startsWith(prefix)
                ? MatchResult.pass()
                : MatchResult.fail("startsWith: '" + prefix + "' — actual value starts with '" + s.substring(0, Math.min(s.length(), prefix.length())) + "'");
    }

    private static MatchResult matchEndsWith(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("endsWith: subject is null");
        String s = String.valueOf(subject);
        String suffix = String.valueOf(expected);
        return s.endsWith(suffix)
                ? MatchResult.pass()
                : MatchResult.fail("endsWith: '" + suffix + "' — actual value ends with '" + s.substring(Math.max(0, s.length() - suffix.length())) + "'");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MatchResult matchGreaterThan(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("greaterThan: subject is null");
        try {
            Comparable s = toComparable(subject);
            Comparable e = toComparable(expected);
            return s.compareTo(e) > 0
                    ? MatchResult.pass()
                    : MatchResult.fail("greaterThan: " + expected + " — actual was " + subject);
        } catch (Exception ex) {
            return MatchResult.fail("greaterThan: cannot compare — " + ex.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MatchResult matchGreaterThanOrEqual(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("greaterThanOrEqual: subject is null");
        try {
            Comparable s = toComparable(subject);
            Comparable e = toComparable(expected);
            return s.compareTo(e) >= 0
                    ? MatchResult.pass()
                    : MatchResult.fail("greaterThanOrEqual: " + expected + " — actual was " + subject);
        } catch (Exception ex) {
            return MatchResult.fail("greaterThanOrEqual: cannot compare — " + ex.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MatchResult matchLessThan(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("lessThan: subject is null");
        try {
            Comparable s = toComparable(subject);
            Comparable e = toComparable(expected);
            return s.compareTo(e) < 0
                    ? MatchResult.pass()
                    : MatchResult.fail("lessThan: " + expected + " — actual was " + subject);
        } catch (Exception ex) {
            return MatchResult.fail("lessThan: cannot compare — " + ex.getMessage());
        }
    }

    private static Comparable<?> toComparable(Object value) {
        if (value instanceof Comparable<?> c) return c;
        if (value instanceof String s) {
            try { return Double.parseDouble(s); } catch (NumberFormatException e) { /* fall through */ }
        }
        throw new IllegalArgumentException("Not comparable: " + value);
    }

    private static MatchResult matchNotEmpty(Object subject, Object expected) {
        if (subject == null) return MatchResult.fail("not-empty: subject is null");
        if (subject instanceof String s && s.isEmpty()) return MatchResult.fail("not-empty: string is empty");
        if (subject instanceof Collection<?> c && c.isEmpty()) return MatchResult.fail("not-empty: collection is empty");
        if (subject instanceof Map<?, ?> m && m.isEmpty()) return MatchResult.fail("not-empty: map is empty");
        return MatchResult.pass();
    }

    private static MatchResult matchEmpty(Object subject, Object expected) {
        if (subject == null) return MatchResult.pass();
        if (subject instanceof String s && s.isEmpty()) return MatchResult.pass();
        if (subject instanceof Collection<?> c && c.isEmpty()) return MatchResult.pass();
        if (subject instanceof Map<?, ?> m && m.isEmpty()) return MatchResult.pass();
        return MatchResult.fail("empty: subject is not empty");
    }
}
