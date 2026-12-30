package io.casehub.platform.generator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class AbstractGeneratorMojoCleanTest {

    @Test
    void cleanOutputDirectoryRemovesStaleFilesButKeepsTheDirectory(@TempDir Path dir) throws Exception {
        Path stale = dir.resolve("io/casehub/old/spring/StaleController.java");
        Files.createDirectories(stale.getParent());
        Files.writeString(stale, "class StaleController {}");

        new TestMojo(dir.toFile()).cleanOutputDirectory();

        assertThat(dir).isEmptyDirectory();
    }

    @Test
    void cleanOutputDirectoryIgnoresMissingDirectory(@TempDir Path dir) throws Exception {
        Path missing = dir.resolve("not-yet-generated");

        new TestMojo(missing.toFile()).cleanOutputDirectory();

        assertThat(missing).doesNotExist();
    }

    static class TestMojo extends AbstractGeneratorMojo {
        private final File out;

        TestMojo(File out) { this.out = out; }

        @Override protected File getOutputDirectory() { return out; }
        @Override protected String getGeneratorName() { return "test"; }
        @Override public void execute() {}
    }
}
