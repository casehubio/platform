package io.casehub.template.registry.nlp;

import io.casehub.template.registry.CorpusLoader;
import io.casehub.template.registry.TemplateNamespace;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import io.quarkus.runtime.StartupEvent;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

@ApplicationScoped
public class CorpusRegistrar {

    private static final Logger LOG = Logger.getLogger(CorpusRegistrar.class.getName());
    private static final String CLASSPATH_PREFIX = "classpath:";

    private final UnifiedTemplateRegistry registry;
    private final Optional<String> corpusPaths;

    CorpusRegistrar(UnifiedTemplateRegistry registry,
                    @ConfigProperty(name = "casehub.template.corpus-paths")
                    Optional<String> corpusPaths) {
        this.registry = registry;
        this.corpusPaths = corpusPaths;
    }

    void onStartup(@Observes StartupEvent event) {
        if (corpusPaths.isEmpty() || corpusPaths.get().isBlank()) {
            return;
        }
        for (String entry : corpusPaths.get().split(",")) {
            String path = entry.strip();
            if (path.isEmpty()) {
                continue;
            }
            if (path.startsWith(CLASSPATH_PREFIX)) {
                loadFromClasspath(path.substring(CLASSPATH_PREFIX.length()));
            } else {
                loadFromFilesystem(Path.of(path));
            }
        }
    }

    private void loadFromClasspath(String resource) {
        InputStream is = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream(resource);
        if (is == null) {
            LOG.log(Level.WARNING, "Corpus classpath resource not found: {0}", resource);
            return;
        }
        try (is) {
            TemplateNamespace ns = CorpusLoader.loadNamespace(is);
            registry.replaceOrRegister(ns);
            LOG.log(Level.INFO, "Registered corpus namespace ''{0}'' from classpath:{1}",
                    new Object[]{ns.name(), resource});
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close classpath resource: " + resource, e);
        }
    }

    private void loadFromFilesystem(Path path) {
        if (Files.isDirectory(path)) {
            List<TemplateNamespace> namespaces = CorpusLoader.loadDirectory(path);
            for (TemplateNamespace ns : namespaces) {
                registry.replaceOrRegister(ns);
                LOG.log(Level.INFO, "Registered corpus namespace ''{0}'' from {1}",
                        new Object[]{ns.name(), path});
            }
        } else if (Files.isRegularFile(path)) {
            TemplateNamespace ns = CorpusLoader.loadNamespace(path);
            registry.replaceOrRegister(ns);
            LOG.log(Level.INFO, "Registered corpus namespace ''{0}'' from {1}",
                    new Object[]{ns.name(), path});
        } else {
            LOG.log(Level.WARNING, "Corpus path not found: {0}", path);
        }
    }
}
