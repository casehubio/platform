package io.casehub.platform.generator;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;
import org.jboss.jandex.CompositeIndex;
import org.jboss.jandex.Index;
import org.jboss.jandex.IndexReader;
import org.jboss.jandex.IndexView;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;

public abstract class AbstractGeneratorMojo extends AbstractMojo {
    @Parameter(property = "casehub.generators.skip", defaultValue = "false")
    protected boolean skip;


    @Parameter
    protected File quarkusModule;

    @Parameter
    protected List<File> quarkusModules;
    @Parameter(property = "casehub.generators.source-package-suffix", defaultValue = "quarkus")
    protected String     sourcePackageSuffix;

    @Parameter(property = "casehub.generators.target-package-suffix", defaultValue = "spring")
    protected String targetPackageSuffix;


    @Parameter(defaultValue = "${project}")
    protected MavenProject project;

    protected abstract File getOutputDirectory();

    protected abstract String getGeneratorName();

    protected String deriveTargetPackage(String fqcn) {
        return GeneratorUtils.deriveTargetPackage(fqcn, sourcePackageSuffix, targetPackageSuffix);
    }


    protected IndexView loadJandexIndex() throws MojoExecutionException {
        List<File> modules = resolveModules();
        if (modules.size() == 1) {
            return loadSingleIndex(modules.get(0));
        }
        List<IndexView> indexes = new ArrayList<>();
        for (File module : modules) {
            indexes.add(loadSingleIndex(module));
        }
        return CompositeIndex.create(indexes);
    }

    protected List<File> resolveModules() throws MojoExecutionException {
        if (quarkusModules != null && !quarkusModules.isEmpty()) {
            return quarkusModules;
        }
        if (quarkusModule != null) {
            return List.of(quarkusModule);
        }
        throw new MojoExecutionException(
                "Either <quarkusModule> or <quarkusModules> must be configured.");
    }

    protected Index loadSingleIndex(File module) throws MojoExecutionException {
        File jandexIdx = new File(module, "target/classes/META-INF/jandex.idx");
        if (!jandexIdx.exists()) {
            throw new MojoExecutionException(
                    "Jandex index not found at " + jandexIdx.getAbsolutePath()
                    + ". Build the Quarkus module first.");
        }
        try (var fis = new FileInputStream(jandexIdx)) {
            return new IndexReader(fis).read();
        } catch (IOException e) {
            throw new MojoExecutionException("Failed to read Jandex index", e);
        }
    }

    protected IndexView loadCompositeIndex() throws MojoExecutionException {
        List<IndexView> indexes = new ArrayList<>();
        indexes.add(loadJandexIndex());
        for (Object obj : project.getArtifacts()) {
            Artifact artifact = (Artifact) obj;
            File file = artifact.getFile();
            if (file == null) continue;
            if (file.getName().endsWith(".jar")) {
                try (JarFile jar = new JarFile(file)) {
                    var entry = jar.getEntry("META-INF/jandex.idx");
                    if (entry != null) {
                        try (var is = jar.getInputStream(entry)) {
                            indexes.add(new IndexReader(is).read());
                        }
                    }
                } catch (IOException ignored) {
                }
            } else if (file.isDirectory()) {
                File jandexIdx = new File(file, "META-INF/jandex.idx");
                if (jandexIdx.exists()) {
                    try (var fis = new FileInputStream(jandexIdx)) {
                        indexes.add(new IndexReader(fis).read());
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        return CompositeIndex.create(indexes);
    }

    /**
     * Empties this generator's output directory so classes for deleted source types do not
     * survive an incremental build (no {@code mvn clean}) and break compilation.
     */
    protected void cleanOutputDirectory() throws MojoExecutionException {
        Path dir = getOutputDirectory().toPath();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (var walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).filter(p -> !p.equals(dir)).toList()) {
                Files.delete(p);
            }
        } catch (IOException e) {
            throw new MojoExecutionException("Failed to clean " + dir, e);
        }
    }

    protected void registerSourceRoot() {
        project.addCompileSourceRoot(getOutputDirectory().getAbsolutePath());
        org.apache.maven.model.Resource resource = new org.apache.maven.model.Resource();
        resource.setDirectory(getOutputDirectory().getAbsolutePath());
        resource.addInclude("META-INF/**");
        project.getResources().add(resource);
    }
}
