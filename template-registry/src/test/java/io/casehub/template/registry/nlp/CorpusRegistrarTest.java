package io.casehub.template.registry.nlp;

import io.casehub.template.registry.InMemoryTemplateRegistry;
import io.casehub.template.registry.TemplateMatch;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import io.quarkus.runtime.StartupEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CorpusRegistrarTest {

    @Test
    void onStartup_registersFromClasspath() {
        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry,
                Optional.of("classpath:corpus/greetings.corpus.yaml"));

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).contains("greetings");
        TemplateMatch match = registry.match("greetings", "hello world");
        assertThat(match).isInstanceOf(TemplateMatch.Matched.class);
        assertThat(((TemplateMatch.Matched) match).fields()).containsEntry("target", "world");
    }

    @Test
    void onStartup_registersFromDirectory(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("test.corpus.yaml"),
                "namespace: test-ns\ntemplates:\n  greet:\n    pattern: \"hi ${name}\"\n    variables:\n      name:\n        type: string\n");

        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry,
                Optional.of(dir.toAbsolutePath().toString()));

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).contains("test-ns");
    }

    @Test
    void onStartup_registersFromFile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("single.yaml");
        Files.writeString(file,
                "namespace: single\ntemplates:\n  t1:\n    pattern: \"go ${x}\"\n    variables:\n      x:\n        type: string\n");

        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry,
                Optional.of(file.toAbsolutePath().toString()));

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).contains("single");
    }

    @Test
    void onStartup_multiplePathsSeparatedByComma(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("extra.yaml");
        Files.writeString(file,
                "namespace: extra\ntemplates:\n  t1:\n    pattern: \"run ${x}\"\n    variables:\n      x:\n        type: string\n");

        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry,
                Optional.of("classpath:corpus/greetings.corpus.yaml," + file.toAbsolutePath()));

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).containsExactlyInAnyOrder("greetings", "extra");
    }

    @Test
    void onStartup_emptyConfig_doesNothing() {
        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry, Optional.empty());

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).isEmpty();
    }

    @Test
    void onStartup_missingClasspathResource_logsWarning() {
        UnifiedTemplateRegistry registry = new InMemoryTemplateRegistry();
        CorpusRegistrar registrar = new CorpusRegistrar(registry,
                Optional.of("classpath:nonexistent.yaml"));

        registrar.onStartup(new StartupEvent());

        assertThat(registry.namespaces()).isEmpty();
    }
}
