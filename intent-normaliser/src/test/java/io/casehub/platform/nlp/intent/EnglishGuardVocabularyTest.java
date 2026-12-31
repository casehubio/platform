package io.casehub.platform.nlp.intent;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class EnglishGuardVocabularyTest {

    @Test
    void languageIsEnglish() {
        var vocab = new EnglishGuardVocabulary();
        assertThat(vocab.language()).isEqualTo("en");
    }

    @Test
    void providesGuardPatterns() {
        var vocab = new EnglishGuardVocabulary();
        assertThat(vocab.guardPatterns()).isNotEmpty();
        assertThat(vocab.guardPatterns().stream()
                .map(p -> p.pattern())
                .toList()).contains("\\s+if\\s+");
    }
}
