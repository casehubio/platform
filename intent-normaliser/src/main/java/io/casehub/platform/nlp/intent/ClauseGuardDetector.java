package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.GuardVocabulary;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class ClauseGuardDetector {

    private static final Pattern EXPLICIT_OPERATOR =
            Pattern.compile(".*\\s*(>=|<=|!=|==|>|<)\\s*.*");

    record DetectionResult(String strippedText, String conditionText) {
        DetectionResult {
            Objects.requireNonNull(strippedText, "strippedText");
            Objects.requireNonNull(conditionText, "conditionText");
        }
    }

    private final Map<String, List<Pattern>> patternsByLanguage;

    @Inject
    ClauseGuardDetector(final Instance<GuardVocabulary> vocabularies) {
        this(toList(vocabularies));
    }

    public ClauseGuardDetector(final List<GuardVocabulary> vocabularies) {
        var map = new HashMap<String, List<Pattern>>();
        for (GuardVocabulary vocab : vocabularies) {
            map.put(vocab.language(), vocab.guardPatterns().stream()
                    .map(gp -> Pattern.compile(gp.pattern(),
                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE))
                    .toList());
        }
        this.patternsByLanguage = Map.copyOf(map);
    }

    public Optional<DetectionResult> detect(final String clauseText,
                                             final String language) {
        if (clauseText == null || clauseText.isBlank() || language == null)
            return Optional.empty();

        List<Pattern> patterns = patternsByLanguage.get(language);
        if (patterns == null || patterns.isEmpty()) return Optional.empty();

        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(clauseText);
            if (matcher.find()) {
                int matchStart = matcher.start();
                if (matchStart == 0) continue;

                String stripped = clauseText.substring(0, matchStart).strip();
                String condition = clauseText.substring(matcher.end()).strip();

                if (stripped.isEmpty() || condition.isEmpty()) continue;
                if (!EXPLICIT_OPERATOR.matcher(condition).matches()) continue;

                return Optional.of(new DetectionResult(stripped, condition));
            }
        }

        return Optional.empty();
    }

    private static List<GuardVocabulary> toList(final Instance<GuardVocabulary> instance) {
        var list = new ArrayList<GuardVocabulary>();
        instance.forEach(list::add);
        return list;
    }
}
