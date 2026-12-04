package io.casehub.rule.language.verification;

import io.casehub.rule.language.Lexicon;
import io.casehub.rule.language.api.MatchResult.VerificationFailure;
import io.casehub.rule.language.api.ModelDescriptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class StatementFormCheck {

    private StatementFormCheck() {}

    private static final Set<String> QUESTION_WORDS = Set.of(
            "which", "what", "who", "whom", "whose", "where", "when", "why", "how");

    private static final Set<String> QUESTION_INVERSION_WORDS = Set.of(
            "is", "are", "was", "were", "do", "does", "did",
            "has", "have", "had", "can", "could", "should", "would",
            "will", "shall", "may", "might", "must");

    private static final Set<String> COMMAND_WORDS = Set.of(
            "find", "show", "list", "check", "get", "determine",
            "calculate", "compute", "display", "retrieve", "select",
            "identify", "verify", "confirm", "ensure", "make");

    private static final Set<String> CONDITIONAL_WORDS = Set.of(
            "if", "unless", "when", "whenever", "should",
            "must", "want", "please", "suppose", "assuming",
            "provided", "given");

    private static final Set<String> VERB_INDICATORS = Set.of(
            "is", "are", "was", "were", "has", "have", "had",
            "does", "do", "did", "can", "could", "should", "would",
            "will", "may", "might", "shall", "must",
            "being", "been", "owns", "belongs", "contains",
            "includes", "exceeds", "equals", "reaches",
            "drops", "falls", "rises", "becomes", "changes",
            "employs", "works", "makes", "takes", "gives",
            "gets", "pays", "creates", "sends", "receives");

    private static final Set<String> AUXILIARY_WORDS = Set.of(
            "not", "never", "already", "just");

    private static final Set<String> IRREGULAR_PAST_PARTICIPLES = Set.of(
            "been", "gone", "done", "seen", "taken", "given",
            "broken", "frozen", "chosen", "spoken", "written",
            "driven", "risen", "fallen", "forgotten", "gotten",
            "begun", "run", "come", "become", "overcome",
            "thrown", "grown", "known", "shown", "drawn",
            "blown", "flown", "worn", "torn", "born",
            "sworn", "withdrawn", "arisen", "awoken",
            "departed", "suspended", "arrived", "expired", "submitted");

    private static final Set<String> CHANGE_PHRASES = Set.of(
            "had", "just");

    private static final Pattern PAST_PARTICIPLE_SUFFIX = Pattern.compile(".*(?:ed|en|ied)$");
    private static final Set<String> MODIFIER_STARTERS  = Set.of(
            "with", "whose", "of", "over", "under", "that", "which", "where",
            "above", "below", "exceeding", "worth", "containing", "having");

    private static final Set<String> COORDINATION = Set.of("and", "or");

    private static final Set<String> ARTICLES = Set.of("a", "an", "the", "every", "each", "any", "no");


    public static List<VerificationFailure> check(String originalText, Lexicon lexicon, ModelDescriptor model) {
        List<VerificationFailure> failures = new ArrayList<>();
        if (originalText == null || originalText.isBlank()) {return failures;}

        String   text  = originalText.strip();
        String   lower = text.toLowerCase(Locale.ROOT);
        String[] words = lower.split("\\s+");
        if (words.length == 0) {return failures;}

        checkQuestionForm(text, lower, words, failures);
        checkCommandForm(words, lexicon, failures);
        checkConditionalForm(words, failures);
        checkPastParticiple(words, lexicon, failures);
        checkModifierAttachment(words, lexicon, failures);
        checkVerbPresence(words, lexicon, failures);

        return failures;
    }

    private static void checkQuestionForm(String text, String lower, String[] words,
                                           List<VerificationFailure> failures) {
        if (text.endsWith("?")) {
            failures.add(new VerificationFailure("construction",
                    "Rejected: question (ends with '?')"));
            return;
        }
        if (QUESTION_WORDS.contains(words[0])) {
            failures.add(new VerificationFailure("construction",
                    "Rejected: question word '" + words[0] + "' at start of statement"));
            return;
        }
        if (words.length >= 2 && QUESTION_INVERSION_WORDS.contains(words[0])) {
            if (!isLikelyStatementStart(words)) {
                failures.add(new VerificationFailure("construction",
                        "Rejected: question (inverted word order — '" + words[0] + "' at start)"));
            }
        }
    }

    private static boolean isLikelyStatementStart(String[] words) {
        if (words.length < 2) return false;
        String second = words[1];
        return second.equals("the") || second.equals("a") || second.equals("an")
                || second.equals("not") || second.equals("no") || second.equals("every")
                || second.equals("each") || second.equals("any") || second.equals("all");
    }

    private static void checkCommandForm(String[] words, Lexicon lexicon,
                                          List<VerificationFailure> failures) {
        if (COMMAND_WORDS.contains(words[0]) && !lexicon.isKnown(words[0])) {
            failures.add(new VerificationFailure("construction",
                    "Rejected: command word '" + words[0] + "' at start of statement"));
        }
    }

    private static void checkConditionalForm(String[] words,
                                              List<VerificationFailure> failures) {
        if (CONDITIONAL_WORDS.contains(words[0])) {
            failures.add(new VerificationFailure("construction",
                    "Rejected: conditional/wish word '" + words[0] + "' at start of statement"));
        }
    }

    private static void checkModifierAttachment(String[] words, Lexicon lexicon,
                                                List<VerificationFailure> failures) {
        for (int i = 1; i < words.length - 2; i++) {
            if (!COORDINATION.contains(words[i])) {continue;}

            boolean hasArticleBefore = false;
            boolean hasNounBefore    = false;
            for (int j = Math.max(0, i - 3); j < i; j++) {
                if (ARTICLES.contains(words[j])) {hasArticleBefore = true;}
                if (lexicon.isTypeWord(words[j])) {hasNounBefore = true;}
            }
            if (!hasNounBefore) {continue;}

            boolean hasArticleAfter = false;
            boolean hasNounAfter    = false;
            int     afterNounPos    = -1;
            for (int j = i + 1; j < Math.min(words.length, i + 4); j++) {
                if (ARTICLES.contains(words[j])) {hasArticleAfter = true;}
                if (lexicon.isTypeWord(words[j])) {
                    hasNounAfter = true;
                    afterNounPos = j;
                    break;
                }
            }
            if (!hasNounAfter || afterNounPos + 1 >= words.length) {continue;}

            String afterSecondNoun = words[afterNounPos + 1];
            if (MODIFIER_STARTERS.contains(afterSecondNoun)) {
                failures.add(new VerificationFailure("construction",
                                                     "Rejected: ambiguous modifier attachment — '" + afterSecondNoun +
                                                     "' after coordinated noun phrases could attach to either"));
                return;
            }
        }
    }


    private static void checkPastParticiple(String[] words, Lexicon lexicon,
                                             List<VerificationFailure> failures) {
        for (int i = 0; i < words.length - 1; i++) {
            String w = words[i];
            if (!w.equals("has") && !w.equals("have")) continue;

            int next = i + 1;
            while (next < words.length && AUXILIARY_WORDS.contains(words[next])) {
                if (CHANGE_PHRASES.contains(words[next])) return;
                next++;
            }
            if (next >= words.length) continue;

            String candidate = words[next];

            if (candidate.equals("been") && next + 1 < words.length) {
                String afterBeen = words[next + 1];
                if (!lexicon.isKnown(afterBeen) && isPastParticipleForm(afterBeen)) {
                    failures.add(new VerificationFailure("construction",
                            "Rejected: 'has/have been " + afterBeen +
                                    "' — past participle (present perfect/passive not allowed)"));
                    return;
                }
            }

            if (candidate.equals("had")) return;

            if (!lexicon.isKnown(candidate) && isPastParticipleForm(candidate)) {
                failures.add(new VerificationFailure("construction",
                        "Rejected: 'has/have " + candidate +
                                "' — past participle (present perfect not allowed)"));
                return;
            }
        }
    }

    private static boolean isPastParticipleForm(String word) {
        return IRREGULAR_PAST_PARTICIPLES.contains(word)
                || PAST_PARTICIPLE_SUFFIX.matcher(word).matches();
    }

    private static void checkVerbPresence(String[] words, Lexicon lexicon,
                                           List<VerificationFailure> failures) {
        if (!failures.isEmpty()) return;
        for (String w : words) {
            if (VERB_INDICATORS.contains(w)) return;
            if (w.endsWith("s") && VERB_INDICATORS.contains(w.substring(0, w.length() - 1))) return;
        }
        failures.add(new VerificationFailure("construction",
                "Rejected: no verb found — headline fragment or bare list"));
    }
}
