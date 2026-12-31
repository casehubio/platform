package io.casehub.platform.api.nlp;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GuardVocabularyTest {

    @Test
    void guardPatternRejectsNullPattern() {
        assertThatThrownBy(() -> new GuardVocabulary.GuardPattern(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void guardPatternAcceptsValidPattern() {
        var pattern = new GuardVocabulary.GuardPattern("\\s+if\\s+");
        assertThat(pattern.pattern()).isEqualTo("\\s+if\\s+");
    }
}
