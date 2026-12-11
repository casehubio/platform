package io.casehub.yaml.step.plugin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.casehub.platform.api.nlp.CaseFoldingTextNormaliser;
import io.casehub.platform.api.nlp.NormalisedText;
import io.casehub.platform.api.nlp.TextNormaliser;
import jakarta.enterprise.inject.Instance;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class NormalisedMatcherRegistrarTest {

    @SuppressWarnings("unchecked")
    private final Instance<TextNormaliser> normaliser = mock(Instance.class);

    @AfterEach
    void restoreDefaultMatcher() {
        MatcherRegistry.register("contains-normalised",
                MatcherRegistry.containsNormalisedMatcher(new CaseFoldingTextNormaliser()));
    }

    @Test
    void keepsDefaultMatcherWithoutNormaliserBean() {
        when(normaliser.isUnsatisfied()).thenReturn(true);

        register();

        assertThat(matches("Hello World", "hello")).isTrue();
        assertThat(matches("TX-7429", "TX7429")).isFalse();
    }

    @Test
    void usesNormaliserBeanWhenAvailable() {
        TextNormaliser stripDashes = text -> new NormalisedText(text.replace("-", ""), Set.of());
        when(normaliser.get()).thenReturn(stripDashes);

        register();

        assertThat(matches("TX-7429", "TX7429")).isTrue();
    }

    private void register() {
        var registrar = new NormalisedMatcherRegistrar();
        registrar.normaliser = normaliser;
        registrar.register(new Object());
    }

    private static boolean matches(String subject, String expected) {
        return MatcherRegistry.resolve("contains-normalised").orElseThrow().apply(subject, expected).passed();
    }
}
