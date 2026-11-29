package io.casehub.template.registry;

import io.casehub.yaml.core.resolver.VariableConstraint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorpusLoaderTest {

    @Test
    void loadNamespace_multiPatternTemplate() {
        InputStream is = getClass().getResourceAsStream("/corpus/greetings.corpus.yaml");
        TemplateNamespace ns = CorpusLoader.loadNamespace(is);

        assertThat(ns.name()).isEqualTo("greetings");
        assertThat(ns.language()).isEqualTo("en");
        assertThat(ns.templates()).hasSize(2);

        TemplateDefinition hello = ns.templates().get("hello");
        assertThat(hello.patterns()).containsExactly("hello ${target}", "hi ${target}");
        assertThat(hello.variables()).containsKey("target");

        TemplateDefinition goodbye = ns.templates().get("goodbye");
        assertThat(goodbye.patterns()).containsExactly("goodbye ${target}");
        assertThat(goodbye.variables().get("target").required()).isFalse();
    }

    @Test
    void loadNamespace_singlePatternShorthand() {
        InputStream is = getClass().getResourceAsStream("/corpus/farewells.corpus.yaml");
        TemplateNamespace ns = CorpusLoader.loadNamespace(is);

        assertThat(ns.name()).isEqualTo("farewells");
        assertThat(ns.language()).isEqualTo("en");

        TemplateDefinition bye = ns.templates().get("bye");
        assertThat(bye.patterns()).containsExactly("bye ${name}");
    }

    @Test
    void loadNamespace_fromPath() throws IOException {
        Path file = Path.of("src/test/resources/corpus/greetings.corpus.yaml").toAbsolutePath();
        TemplateNamespace ns = CorpusLoader.loadNamespace(file);
        assertThat(ns.name()).isEqualTo("greetings");
        assertThat(ns.templates()).hasSize(2);
    }

    @Test
    void loadDirectory_loadsAllCorpusFiles(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("a.corpus.yaml"),
                "namespace: alpha\ntemplates:\n  t1:\n    pattern: \"hello ${x}\"\n    variables:\n      x:\n        type: string\n");
        Files.writeString(dir.resolve("b.yaml"),
                "namespace: beta\ntemplates:\n  t2:\n    pattern: \"bye ${y}\"\n    variables:\n      y:\n        type: string\n");
        Files.writeString(dir.resolve("readme.txt"), "not a yaml file");

        List<TemplateNamespace> namespaces = CorpusLoader.loadDirectory(dir);

        assertThat(namespaces).hasSize(2);
        assertThat(namespaces).extracting(TemplateNamespace::name)
                              .containsExactlyInAnyOrder("alpha", "beta");
    }

    @Test
    void loadNamespace_missingNamespaceField_throws() throws IOException {
        InputStream is = new java.io.ByteArrayInputStream(
                "templates:\n  t1:\n    pattern: \"hi ${x}\"\n    variables:\n      x:\n        type: string\n".getBytes());
        assertThatThrownBy(() -> CorpusLoader.loadNamespace(is))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("namespace");
    }

    @Test
    void loadNamespace_enumVariable() throws IOException {
        InputStream is = new java.io.ByteArrayInputStream((
                "namespace: test\ntemplates:\n  t1:\n    pattern: \"set ${level}\"\n    variables:\n      level:\n        type: enum\n        values:\n          - high\n          - low\n"
        ).getBytes());
        TemplateNamespace ns = CorpusLoader.loadNamespace(is);
        VariableConstraint constraint = ns.templates().get("t1").variables().get("level");
        assertThat(constraint).isInstanceOf(VariableConstraint.EnumConstraint.class);
        assertThat(((VariableConstraint.EnumConstraint) constraint).values()).containsExactlyInAnyOrder("high", "low");
    }

    @Test
    void loadNamespace_messageFormat() throws IOException {
        InputStream is = new java.io.ByteArrayInputStream((
                "namespace: mf\ntemplates:\n  t1:\n    pattern: \"hello ${x}\"\n    variables:\n      x:\n        type: string\n    message-format: \".input {$x}\\n{{Hello {$x}}}\"\n"
        ).getBytes());
        TemplateNamespace ns = CorpusLoader.loadNamespace(is);
        assertThat(ns.templates().get("t1").messageFormat()).isEqualTo(".input {$x}\n{{Hello {$x}}}");
    }
}
