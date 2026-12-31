package io.casehub.yaml.step.runner;

import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.CompositePluginRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlaybookServiceTest {

    @Test
    void runDelegatesToPlaybookRunnerCore(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("test.yaml"),
                          "name: hello\nsteps:\n  - echo: hi\n");

        CompositePluginRegistry registry = new CompositePluginRegistry();
        registry.register(Definition.of("echo")
                                    .execute((params, svc) -> Result.of(Map.of("message", params.get("echo"))))
                                    .build());

        var service = new PlaybookService(registry, new MapServiceRegistry(),
                                          null, null, new FileSystemModuleLoader());

        var result = service.run(new PlaybookRunRequest(
                tempDir.resolve("test.yaml").toString(), false, Map.of(), null, null));

        assertThat(result).isNotNull();
        assertThat(result.playbookName()).isNotNull();
    }

    @Test
    void validateDelegatesToPlaybookRunnerCore(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("valid.yaml"),
                          "name: valid\nsteps:\n  - echo: hi\n");

        CompositePluginRegistry registry = new CompositePluginRegistry();
        registry.register(Definition.of("echo")
                                    .execute((params, svc) -> Result.of(Map.of()))
                                    .build());

        var service = new PlaybookService(registry, new MapServiceRegistry(),
                                          null, null, new FileSystemModuleLoader());

        var result = service.validate(tempDir.resolve("valid.yaml").toString());

        assertThat(result).isNotNull();
    }

    @Test
    void implementsPlaybookApi() {
        CompositePluginRegistry registry = new CompositePluginRegistry();
        var                     service  = new PlaybookService(registry, new MapServiceRegistry(), null, null);
        assertThat(service).isInstanceOf(PlaybookApi.class);
    }
}
