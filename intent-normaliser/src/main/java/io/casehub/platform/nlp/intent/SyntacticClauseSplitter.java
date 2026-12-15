package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.ConjunctionVocabulary;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class SyntacticClauseSplitter {

    private static final Logger log = Logger.getLogger(SyntacticClauseSplitter.class);
    private static final int MIN_CLAUSE_TOKENS = 2;

    record SplitResult(List<String> clauses, CompositionMode mode) {
        SplitResult {
            clauses = List.copyOf(clauses);
        }
    }

    private record ConjunctionPattern(Pattern pattern, CompositionMode mode) {}

    private Map<String, List<ConjunctionPattern>> patternsByLanguage;

    @Inject
    Instance<ConjunctionVocabulary> vocabularies;

    SyntacticClauseSplitter() {}

    SyntacticClauseSplitter(List<ConjunctionVocabulary> vocabs) {
        this.vocabularies = null;
        this.patternsByLanguage = Map.copyOf(buildPatternMap(vocabs));
    }

    @PostConstruct
    void init() {
        var vocabs = new ArrayList<ConjunctionVocabulary>();
        vocabularies.forEach(vocabs::add);
        patternsByLanguage = Map.copyOf(buildPatternMap(vocabs));
    }

    private static Map<String, List<ConjunctionPattern>> buildPatternMap(
            List<ConjunctionVocabulary> vocabs) {
        var map = new HashMap<String, List<ConjunctionPattern>>();
        for (ConjunctionVocabulary vocab : vocabs) {
            if (map.containsKey(vocab.language())) {
                log.warnf("Duplicate ConjunctionVocabulary for language '%s', replacing with %s",
                        vocab.language(), vocab.getClass().getName());
            }
            map.put(vocab.language(), compilePatterns(vocab));
        }
        return map;
    }

    private static List<ConjunctionPattern> compilePatterns(ConjunctionVocabulary vocab) {
        return vocab.conjunctions().stream()
                .map(e -> new ConjunctionPattern(
                        Pattern.compile(e.pattern(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
                        e.mode()))
                .toList();
    }

    public Optional<SplitResult> split(String text, String language) {
        if (text == null || text.isBlank() || language == null) return Optional.empty();
        List<ConjunctionPattern> patterns = patternsByLanguage.get(language);
        if (patterns == null || patterns.isEmpty()) return Optional.empty();

        List<String> clauses = new ArrayList<>();
        CompositionMode detectedMode = null;
        boolean mixedMode = false;
        String remaining = text;

        while (!remaining.isEmpty()) {
            ConjunctionMatch best = findEarliestConjunction(remaining, patterns);
            if (best == null) {
                clauses.add(remaining.strip());
                break;
            }

            String before = remaining.substring(0, best.start).strip();
            if (!before.isEmpty()) clauses.add(before);

            if (detectedMode == null) {
                detectedMode = best.mode;
            } else if (detectedMode != best.mode) {
                mixedMode = true;
            }

            remaining = remaining.substring(best.end);
        }

        if (mixedMode) return Optional.empty();
        if (clauses.size() < 2) return Optional.empty();
        if (detectedMode == null) return Optional.empty();

        for (String clause : clauses) {
            if (tokenCount(clause) < MIN_CLAUSE_TOKENS) return Optional.empty();
        }

        return Optional.of(new SplitResult(clauses, detectedMode));
    }

    private record ConjunctionMatch(int start, int end, CompositionMode mode) {}

    private ConjunctionMatch findEarliestConjunction(String text,
                                                      List<ConjunctionPattern> patterns) {
        ConjunctionMatch earliest = null;
        for (ConjunctionPattern cp : patterns) {
            Matcher m = cp.pattern.matcher(text);
            if (m.find()) {
                if (earliest == null || m.start() < earliest.start
                        || (m.start() == earliest.start && m.end() > earliest.end)) {
                    earliest = new ConjunctionMatch(m.start(), m.end(), cp.mode);
                }
            }
        }
        return earliest;
    }

    private static int tokenCount(String text) {
        return text.strip().split("\\s+").length;
    }
}
