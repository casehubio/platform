package io.casehub.platform.nlp;

import io.casehub.rule.language.api.variation.SlotType;

import java.util.Set;
import java.util.regex.Pattern;

public final class SlotTypeValidator {

    private static final Pattern MONEY_PATTERN = Pattern.compile(
            "^[£$€¥₹]?\\d+([.,]\\d+)?$|^\\d+([.,]\\d+)?\\s*(pounds?|dollars?|euros?|pence|cents?)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+([.,]\\d+)?$");
    private static final Set<String> NUMBER_WORDS = Set.of(
            "zero", "one", "two", "three", "four", "five", "six", "seven",
            "eight", "nine", "ten", "eleven", "twelve");
    private static final Set<SlotType> UNCONSTRAINED = Set.of(
            SlotType.TEXT, SlotType.ANY, SlotType.NAME, SlotType.STATE,
            SlotType.THING, SlotType.PROPERTY, SlotType.VALUE);

    private SlotTypeValidator() {}

    public static boolean validates(SlotType type, String tokenSpan) {
        if (tokenSpan == null || tokenSpan.isBlank()) return false;
        if (UNCONSTRAINED.contains(type)) return true;
        return switch (type) {
            case MONEY -> MONEY_PATTERN.matcher(tokenSpan.trim()).matches();
            case NUMBER -> NUMBER_PATTERN.matcher(tokenSpan.trim()).matches()
                    || NUMBER_WORDS.contains(tokenSpan.trim().toLowerCase());
            case DATE -> isDateLike(tokenSpan.trim());
            case DURATION -> isDurationLike(tokenSpan.trim());
            default -> true;
        };
    }

    private static boolean isDateLike(String s) {
        String lower = s.toLowerCase();
        return lower.matches("\\d{4}-\\d{2}-\\d{2}")
                || lower.matches("\\d{1,2}/\\d{1,2}/\\d{2,4}")
                || Set.of("today", "tomorrow", "yesterday",
                "monday", "tuesday", "wednesday", "thursday",
                "friday", "saturday", "sunday").contains(lower);
    }

    private static boolean isDurationLike(String s) {
        return s.toLowerCase().matches(
                "\\d+\\s*(hours?|minutes?|mins?|seconds?|secs?|days?|weeks?|months?)");
    }
}
