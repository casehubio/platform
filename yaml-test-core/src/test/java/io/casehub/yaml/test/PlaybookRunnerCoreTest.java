package io.casehub.yaml.test;

import io.casehub.platform.simulation.MapSimulationConfig;
import io.casehub.platform.simulation.SimulationConfig;
import io.casehub.platform.simulation.SimulationCorpus;
import io.casehub.platform.simulation.SimulationOverlay;
import io.casehub.platform.simulation.SimulationRuntime;
import io.casehub.platform.simulation.inmem.InMemorySimulationCorpus;
import io.casehub.yaml.core.error.ParseError;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.CompositePluginRegistry;
import io.casehub.yaml.step.runner.FailureRecoveryHandler;
import io.casehub.yaml.step.runner.FileSystemModuleLoader;
import io.casehub.yaml.step.runner.PlaybookRunConfig;
import io.casehub.yaml.step.runner.PlaybookRunnerCore;
import io.casehub.yaml.step.runner.RecoveryAction;
import io.casehub.yaml.step.runner.RecoveryContext;
import io.casehub.yaml.step.runner.StepOutcome;
import io.casehub.yaml.step.runner.ValidationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlaybookRunnerCoreTest {

    private static final Path PLAYBOOK_ROOT = Path.of("src/test/playbooks");

    private CompositePluginRegistry pluginRegistry;
    private MapServiceRegistry serviceRegistry;

    @BeforeEach
    void setUp() {
        pluginRegistry = new CompositePluginRegistry();
        pluginRegistry.register(Definition.of("agent-invoke")
                .execute((params, svc) -> Result.of(Map.of("text", String.valueOf(params.get("prompt")))))
                .build());
        serviceRegistry = new MapServiceRegistry();
    }

    @Test
    void runSimplePlaybookSucceeds() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("simple.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.playbookName()).isEqualTo("Simple playbook");
        assertThat(result.trace()).isNotNull();
        assertThat(result.trace().children()).hasSize(2);
        assertThat(result.durationMs()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void runFromYamlStringSucceeds() {
        String yaml = """
                      name: Inline playbook
                      ---
                      - agent-invoke:
                          prompt: "hello"
                        capture: output
                      """;
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(yaml, PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.playbookName()).isEqualTo("Inline playbook");
        assertThat(result.playbookPath()).isEqualTo("<inline>");
        assertThat(result.trace()).isNotNull();
        assertThat(result.trace().children()).hasSize(1);
    }

    @Test
    void runFromYamlStringWithVarsSucceeds() {
        String yaml = """
                      name: Parameterized inline
                      params:
                        greeting:
                          type: STRING
                      ---
                      - agent-invoke:
                          prompt: "${params.greeting} world"
                        capture: output
                      """;
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var config = new PlaybookRunConfig(false, Map.of("greeting", "hi"), null, null);
        var result = runner.run(yaml, config);

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.captures().get("output")).containsEntry("text", "hi world");
    }

    @Test
    void runFromYamlStringWithImportsReturnsError() {
        String yaml = """
                      name: Imports not supported inline
                      imports:
                        - module: some-module
                          as: m
                      ---
                      - agent-invoke:
                          prompt: "hello"
                      """;
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, new FileSystemModuleLoader());
        var result = runner.run(yaml, PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("import");
    }

    @Test
    void runFromYamlStringFallsBackToInlineNameWhenNoNameProvided() {
        String yaml = """
                      ---
                      - agent-invoke:
                          prompt: "hello"
                        capture: output
                      """;
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(yaml, PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.playbookName()).isEqualTo("<inline>");
    }


    @Test
    void capturesAreExposedInRunResult() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("simple.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.captures()).isNotEmpty();
        assertThat(result.captures()).containsKey("output");
        assertThat(result.captures()).containsKey("output2");
        assertThat(result.captures().get("output")).containsEntry("text", "hello");
        assertThat(result.captures().get("output2")).containsEntry("text", "world");
    }

    @Test
    void topLevelCaptureIsVisibleToLaterTopLevelSteps(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("playbook.yaml"), """
                name: Capture chain
                ---
                - agent-invoke:
                    prompt: hello
                  capture: first
                - agent-invoke:
                    prompt: ${first.text} world
                  capture: second
                - agent-invoke:
                    prompt: ${second.text}!
                  capture: third
                """);

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry, tempDir, null);
        var result = runner.run(tempDir.resolve("playbook.yaml"), PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.captures().get("second")).containsEntry("text", "hello world");
        assertThat(result.captures().get("third")).containsEntry("text", "hello world!");
    }


    @Test
    void runPlaybookWithParamsPassesVars() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                PLAYBOOK_ROOT, null);
        var config = new PlaybookRunConfig(false, Map.of("greeting", "hi"), null, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-params.yaml"), config);

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
    }

    @Test
    void validateValidPlaybookReturnsValid() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                PLAYBOOK_ROOT, null);
        var result = runner.validate(PLAYBOOK_ROOT.resolve("simple.yaml"));

        assertThat(result.valid()).isTrue();
        assertThat(result.errors()).isEmpty();
    }

    @Test
    void validateInvalidPlaybookReturnsErrors() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                PLAYBOOK_ROOT, null);
        var result = runner.validate(PLAYBOOK_ROOT.resolve("invalid.yaml"));

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).isNotEmpty();
    }

    @Test
    void runTraceRecordsStepOutcomes() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("simple.yaml"),
                PlaybookRunConfig.defaults());

        var flat = result.trace().flatten();
        assertThat(flat).hasSizeGreaterThanOrEqualTo(3);
        for (var entry : flat) {
            if (!"playbook".equals(entry.node().type())) {
                assertThat(entry.node().outcome()).isEqualTo(StepOutcome.EXECUTED);
            }
        }
    }

    @Test
    void runNonexistentPlaybookReturnsError() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("does-not-exist.yaml"),
                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).isNotNull();
    }

    @Test
    void runPlaybookWithImportsExpandsModuleSteps() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-imports.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace()).isNotNull();
        assertThat(result.trace().children()).hasSize(3);
    }

    @Test
    void runPlaybookWithoutImportsStillWorks() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("simple.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
    }

    @Test
    void runWithNullModuleLoaderAndNoImportsWorks() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("simple.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
    }

    @Test
    void moduleOutputResolvesInVariableReference() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-module-outputs.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
    }

    @Test
    void multipleImportsWithDifferentAliases() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-multiple-imports.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(3);
    }

    @Test
    void validatePlaybookWithImportsSucceeds() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.validate(PLAYBOOK_ROOT.resolve("with-imports.yaml"));

        assertThat(result.valid()).isTrue();
    }

    @Test
    void moduleOutputResolvesToCorrectValue() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-module-outputs.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.output()).containsKey("text");
        assertThat(String.valueOf(result.output().get("text")))
                .contains("claude-3");
    }

    @Test
    void nullModuleLoaderWithImportsThrowsDescriptiveError() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-imports.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("no ModuleLoader is configured");
    }

    @Test
    void importsAndParamsComposeTogether() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var config = new PlaybookRunConfig(false, Map.of("custom-prompt", "hello world"), null, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-imports-and-params.yaml"), config);

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
    }

    @Test
    void moduleParametersResolveInVarScope() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-module-params.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.captures()).containsKey("greeting");
        assertThat(result.captures().get("greeting")).containsEntry("text", "Hello Bob");
    }

    @Test
    void useDirectiveExpandsInsideIfThenBranch() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-use-in-branch.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
    }

    @Test
    void validateImportedStepErrorCarriesModuleFileLocation() {
        pluginRegistry.register(Definition.of("log")
                                          .execute((params, svc) -> Result.of(Map.of()))
                                          .build());
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var ctx    = new ValidationContext(null, null, false);
        var result = runner.validate(PLAYBOOK_ROOT.resolve("with-invalid-import.yaml"), ctx);

        assertThat(result.valid()).isFalse();
        assertThat(result.diagnostics()).isNotEmpty();

        var unknownStepErrors = result.diagnostics().stream()
                                      .filter(d -> d instanceof ParseError.UnknownStepError)
                                      .map(d -> (ParseError.UnknownStepError) d)
                                      .toList();
        assertThat(unknownStepErrors).hasSize(1);

        var error = unknownStepErrors.get(0);
        assertThat(error.referencedAction()).isEqualTo("nonexistent-action");
        assertThat(error.location().isKnown()).isTrue();
        assertThat(error.location().file()).endsWith("with-bad-step.yaml");
        assertThat(error.location().line()).isEqualTo(7);
    }

    @Test
    void conditionalImportWithTruthyOutputIncludesModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-conditional-import-truthy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
    }

    @Test
    void conditionalImportWithFalsyConditionSkipsModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-conditional-import-falsy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(1);
    }

    @Test
    void deferredConditionTruthyIncludesModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-truthy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
    }

    @Test
    void deferredConditionFalsySkipsModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-falsy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(1);
    }

    @Test
    void deferredConditionParamOverrideTruthyIncludesModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-param.yaml"),
                                new PlaybookRunConfig(false, Map.of("feature_enabled", "true"), null, null));

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
    }

    @Test
    void deferredConditionParamDefaultFalsySkipsModule() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-param.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(1);
    }

    @Test
    void deferredConditionFalsySkipsUseInsideBranch() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-in-branch-falsy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
        var ifTrace = result.trace().children().get(1);
        assertThat(ifTrace.children()).isEmpty();
    }

    @Test
    void deferredConditionTruthyIncludesUseInsideBranch() {
        var moduleLoader = new FileSystemModuleLoader();
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, moduleLoader);
        var result = runner.run(PLAYBOOK_ROOT.resolve("with-deferred-condition-in-branch-truthy.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace().children()).hasSize(2);
        var ifTrace = result.trace().children().get(1);
        assertThat(ifTrace.children()).isNotEmpty();
    }


    @Test
    void dryRunDiscoversSiblingSimulationYaml(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("playbook.yaml"),
                          "name: Sim test\n---\n- agent-invoke:\n    prompt: hello\n  capture: output\n");
        Files.writeString(tempDir.resolve("simulation.yaml"),
                          "methods:\n  agent-provider.invoke:\n    strategy: sequential\n");

        var runtime = new RecordingSimulationRuntime();
        var activator = new SimulationRuntimeActivator(runtime, tempDir);
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            tempDir, activator);
        var result = runner.run(tempDir.resolve("playbook.yaml"),
                                PlaybookRunConfig.forDryRun());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(runtime.lastPushedConfig).isNotNull();
        assertThat(runtime.lastPushedConfig.strategyFor("agent-provider.invoke"))
                .as("discovered simulation.yaml should configure strategy")
                .hasValue("sequential");
    }

    @Test
    void dryRunWalksUpDirectoryHierarchyForSimulationYaml(@TempDir Path tempDir) throws IOException {
        Path subdir = tempDir.resolve("nested/playbooks");
        Files.createDirectories(subdir);
        Files.writeString(subdir.resolve("playbook.yaml"),
                          "name: Nested sim test\n---\n- agent-invoke:\n    prompt: hello\n  capture: output\n");
        Files.writeString(tempDir.resolve("simulation.yaml"),
                          "methods:\n  agent-provider.invoke:\n    strategy: key\n");

        var runtime = new RecordingSimulationRuntime();
        var activator = new SimulationRuntimeActivator(runtime, subdir);
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            subdir, activator);
        var result = runner.run(subdir.resolve("playbook.yaml"),
                                PlaybookRunConfig.forDryRun());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(runtime.lastPushedConfig).isNotNull();
        assertThat(runtime.lastPushedConfig.strategyFor("agent-provider.invoke"))
                .as("should walk up to find simulation.yaml in ancestor")
                .hasValue("key");
    }

    @Test
    void dryRunFallsThroughToEmptyOverlayWhenNoSimulationYaml(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("playbook.yaml"),
                          "name: No sim test\n---\n- agent-invoke:\n    prompt: hello\n  capture: output\n");

        var runtime = new RecordingSimulationRuntime();
        var activator = new SimulationRuntimeActivator(runtime, tempDir);
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            tempDir, activator);
        var result = runner.run(tempDir.resolve("playbook.yaml"),
                                PlaybookRunConfig.forDryRun());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(runtime.lastPushedConfig).isNotNull();
        assertThat(runtime.lastPushedConfig.strategyFor("agent-provider.invoke"))
                .as("no simulation.yaml means empty config")
                .isEmpty();
    }

    @Test
    void resolveClasspathRootFindsPlaybooksDirectory() {
        Path resolved = PlaybookRunnerCore.resolveClasspathRoot("playbooks");
        assertThat(resolved).isNotNull();
        assertThat(Files.isDirectory(resolved)).isTrue();
        assertThat(resolved.resolve("simple.yaml")).exists();
    }

    @Test
    void resolveClasspathRootReturnsNullForMissingDirectory() {
        Path resolved = PlaybookRunnerCore.resolveClasspathRoot("nonexistent-dir-xyz");
        assertThat(resolved).isNull();
    }


    static class RecordingSimulationRuntime extends SimulationRuntime {
        SimulationConfig lastPushedConfig;

        RecordingSimulationRuntime() {
            super(MapSimulationConfig.builder().build(), new InMemorySimulationCorpus<>());
        }

        @Override
        public SimulationOverlay pushOverlay(SimulationConfig config, SimulationCorpus corpus) {
            this.lastPushedConfig = config;
            return super.pushOverlay(config, corpus);
        }
    }

    @Test
    void recoveryProducesRecoveredTraceWithSubPlaybook() {
        pluginRegistry.register(Definition.of("missing-capability")
                                          .execute((params, svc) -> Result.failed("capability not found", "missing-capability"))
                                          .build());

        var handler = new FailureRecoveryHandler() {
            private boolean installed = false;

            @Override
            public boolean canRecover(Result.Failure failure) {
                return "missing-capability".equals(failure.category()) && !installed;
            }

            @Override
            public RecoveryAction diagnose(Result.Failure failure, RecoveryContext context) {
                installed = true;
                pluginRegistry.register(Definition.of("missing-capability")
                                                  .execute((params, svc) -> Result.of(Map.of("result", "recovered")))
                                                  .build());
                return new RecoveryAction.RunPlaybook("recovery-fix.yaml", Map.of());
            }
        };

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, new FileSystemModuleLoader(),
                                            java.util.List.of(handler));
        var result = runner.run(PLAYBOOK_ROOT.resolve("recovery-target.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isTrue();
        assertThat(result.trace()).isNotNull();

        var rootChildren = result.trace().children();
        assertThat(rootChildren).hasSize(1)
                                .as("single step, not FAILED + EXECUTED siblings");

        var stepNode = rootChildren.get(0);
        assertThat(stepNode.name()).isEqualTo("failing-step");
        assertThat(stepNode.outcome()).isEqualTo(StepOutcome.RECOVERED);

        assertThat(stepNode.children()).hasSize(1);
        var subPlaybookNode = stepNode.children().get(0);
        assertThat(subPlaybookNode.name()).isEqualTo("Recovery fix");
        assertThat(subPlaybookNode.outcome()).isEqualTo(StepOutcome.EXECUTED);
    }

    @Test
    void awaitInterventionCompletedProducesOutput() {
        io.casehub.yaml.step.runner.WaitProvider provider = request -> {
            assertThat(request.name()).isEqualTo("test-gate");
            assertThat(request.description()).isEqualTo("Test approval");
            assertThat(request.context()).containsEntry("key", "value");
            return new io.casehub.yaml.step.runner.WaitResult.Completed(Map.of("approved", "true", "approver", "agent-1"));
        };

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.of(), null, null, provider);
        var result = runner.run(PLAYBOOK_ROOT.resolve("await-intervention.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(result.trace()).isNotNull();
        assertThat(result.trace().children()).hasSize(1);
        var stepNode = result.trace().children().get(0);
        assertThat(stepNode.name()).isEqualTo("approval-step");
        assertThat(stepNode.type()).isEqualTo("await");
        assertThat(stepNode.outcome()).isEqualTo(StepOutcome.EXECUTED);
        assertThat(result.captures()).containsKey("approval");
        assertThat(result.captures().get("approval")).containsEntry("approved", "true").containsEntry("approver", "agent-1");
    }

    @Test
    void awaitInterventionCancelledFails() {
        io.casehub.yaml.step.runner.WaitProvider provider = request ->
                                                                    new io.casehub.yaml.step.runner.WaitResult.Cancelled(request.name(), "denied by policy");

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.of(), null, null, provider);
        var result = runner.run(PLAYBOOK_ROOT.resolve("await-intervention.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("cancelled");
    }

    @Test
    void awaitInterventionNoProviderFails() {
        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null);
        var result = runner.run(PLAYBOOK_ROOT.resolve("await-intervention.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("WaitProvider");
    }

    @Test
    void awaitInterventionTimedOutFails() {
        io.casehub.yaml.step.runner.WaitProvider provider = request ->
                                                                    new io.casehub.yaml.step.runner.WaitResult.TimedOut(request.name());

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.of(), null, null, provider);
        var result = runner.run(PLAYBOOK_ROOT.resolve("await-intervention.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("timed out");
    }

    @Test
    void awaitInterventionProviderExceptionFails() {
        io.casehub.yaml.step.runner.WaitProvider provider = request -> {
            throw new RuntimeException("connection refused");
        };

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.of(), null, null, provider);
        var result = runner.run(PLAYBOOK_ROOT.resolve("await-intervention.yaml"),
                                PlaybookRunConfig.defaults());

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("provider failed");
        assertThat(result.error()).contains("connection refused");
    }

    @Test
    void domainAnnotationHandlersReceivePlaybookContext(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("annotated.yaml"), """
                                                             name: Annotated playbook
                                                             ---
                                                             #@audit(PII)
                                                             - agent-invoke:
                                                                 prompt: hello
                                                             """);

        var receivedContexts = new java.util.ArrayList<io.casehub.yaml.step.catalog.AnnotationContext>();
        io.casehub.yaml.step.catalog.DomainAnnotationHandler recorder =
                (step, ctx) -> receivedContexts.add(ctx);

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            tempDir, null, null,
                                            java.util.List.<FailureRecoveryHandler>of(), null, null, null,
                                            java.util.List.of(recorder));
        var result = runner.run(tempDir.resolve("annotated.yaml"), PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(receivedContexts).hasSize(1);
        assertThat(receivedContexts.get(0).documentType()).isEqualTo("playbook");
        assertThat(receivedContexts.get(0).metadata()).containsEntry("name", "Annotated playbook");
    }

    @Test
    void domainAnnotationHandlersReceivePlaybookContextFromInlineYaml() {
        String yaml = """
                      name: Inline annotated
                      ---
                      #@audit(PII)
                      - agent-invoke:
                          prompt: hello
                      """;

        var receivedContexts = new java.util.ArrayList<io.casehub.yaml.step.catalog.AnnotationContext>();
        io.casehub.yaml.step.catalog.DomainAnnotationHandler recorder =
                (step, ctx) -> receivedContexts.add(ctx);

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.<FailureRecoveryHandler>of(), null, null, null,
                                            java.util.List.of(recorder));
        var result = runner.run(yaml, PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(receivedContexts).hasSize(1);
        assertThat(receivedContexts.get(0).documentType()).isEqualTo("playbook");
        assertThat(receivedContexts.get(0).metadata()).containsEntry("name", "Inline annotated");
    }

    @Test
    void domainAnnotationHandlersNotCalledWhenNoAnnotations() {
        String yaml = """
                      name: No annotations
                      ---
                      - agent-invoke:
                          prompt: hello
                      """;

        var receivedContexts = new java.util.ArrayList<io.casehub.yaml.step.catalog.AnnotationContext>();
        io.casehub.yaml.step.catalog.DomainAnnotationHandler recorder =
                (step, ctx) -> receivedContexts.add(ctx);

        var runner = new PlaybookRunnerCore(pluginRegistry, serviceRegistry,
                                            PLAYBOOK_ROOT, null, null,
                                            java.util.List.<FailureRecoveryHandler>of(), null, null, null,
                                            java.util.List.of(recorder));
        var result = runner.run(yaml, PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(receivedContexts).isEmpty();
    }
}
