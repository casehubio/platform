package io.casehub.template.registry.nlp;

import io.casehub.template.registry.LanguageFamilyRegistry;
import io.casehub.template.registry.MatchingStrategy;
import io.casehub.template.registry.NlpTokenizer;
import io.casehub.template.registry.NlpTokenizerFactory;
import io.casehub.template.registry.TemplateNamespace;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.Test;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LanguageFamilyRegistryProducerTest {

    private final TemplateRegistryBeans beans = new TemplateRegistryBeans();

    @Test
    void singleStrategy_noConfig_registersAllLanguages() {
        var strategy = stubStrategy("svo");
        var factory = stubFactory(Set.of("en", "fr"));

        LanguageFamilyRegistry registry = beans.languageFamilyRegistry(
                instanceOf(List.of(strategy)),
                instanceOf(List.of(factory)),
                Optional.empty());

        assertThat(registry.familyFor("en")).hasValue("svo");
        assertThat(registry.familyFor("fr")).hasValue("svo");
    }

    @Test
    void multipleStrategies_withConfig_registersMapping() {
        var svo = stubStrategy("svo");
        var sov = stubStrategy("sov");

        LanguageFamilyRegistry registry = beans.languageFamilyRegistry(
                instanceOf(List.of(svo, sov)),
                instanceOf(List.of()),
                Optional.of("en=svo,ja=sov"));

        assertThat(registry.familyFor("en")).hasValue("svo");
        assertThat(registry.familyFor("ja")).hasValue("sov");
    }

    @Test
    void multipleStrategies_noConfig_throws() {
        var svo = stubStrategy("svo");
        var sov = stubStrategy("sov");

        assertThatThrownBy(() -> beans.languageFamilyRegistry(
                instanceOf(List.of(svo, sov)),
                instanceOf(List.of()),
                Optional.empty()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Multiple MatchingStrategy beans found");
    }

    @Test
    void multipleStrategies_unknownFamily_throws() {
        var svo = stubStrategy("svo");
        var sov = stubStrategy("sov");

        assertThatThrownBy(() -> beans.languageFamilyRegistry(
                instanceOf(List.of(svo, sov)),
                instanceOf(List.of()),
                Optional.of("en=unknown")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("unknown strategy family 'unknown'");
    }

    private static MatchingStrategy stubStrategy(String familyId) {
        return new MatchingStrategy() {
            @Override public String familyId() { return familyId; }
            @Override public Index buildIndex(TemplateNamespace ns, NlpTokenizer t) { return null; }
            @Override public List<PatternRef> selectCandidates(Index idx, List<io.casehub.template.registry.AnnotatedToken> tokens) { return List.of(); }
            @Override public Optional<MatchResult> match(Index idx, PatternRef ref, List<io.casehub.template.registry.AnnotatedToken> tokens) { return Optional.empty(); }
        };
    }

    private static NlpTokenizerFactory stubFactory(Set<String> langs) {
        return new NlpTokenizerFactory() {
            @Override public NlpTokenizer create(String tag) { return null; }
            @Override public Set<String> supportedLanguages() { return langs; }
        };
    }

    @SuppressWarnings("unchecked")
    private static <T> Instance<T> instanceOf(List<T> items) {
        return new Instance<T>() {
            @Override public Iterator<T> iterator() { return items.iterator(); }
            @Override public Instance<T> select(java.lang.annotation.Annotation... qualifiers) { return this; }
            @Override public <U extends T> Instance<U> select(Class<U> subtype, java.lang.annotation.Annotation... qualifiers) { return (Instance<U>) this; }
            @Override public <U extends T> Instance<U> select(jakarta.enterprise.util.TypeLiteral<U> subtype, java.lang.annotation.Annotation... qualifiers) { return (Instance<U>) this; }
            @Override public boolean isUnsatisfied() { return items.isEmpty(); }
            @Override public boolean isAmbiguous() { return items.size() > 1; }
            @Override public boolean isResolvable() { return items.size() == 1; }
            @Override public T get() { return items.getFirst(); }
            @Override public void destroy(T instance) {}
            @Override public Handle<T> getHandle() { return null; }
            @Override public Iterable<? extends Handle<T>> handles() { return List.of(); }
        };
    }
}
