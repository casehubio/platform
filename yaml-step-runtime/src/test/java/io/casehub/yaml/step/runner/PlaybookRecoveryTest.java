package io.casehub.yaml.step.runner;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class PlaybookRecoveryTest {

    @TempDir Path tempDir;


    @Test
    void recovered_step_produces_single_recovered_trace_node_with_sub_playbook_child() throws IOException {
        var callCount = new AtomicInteger(0);
        Action requireAction = (params, services) -> {
            if (callCount.getAndIncrement() == 0) {
                return Result.failed("sms not ready", "unmet-requirement",
                                     Map.of("capability", "sms", "sub", List.of(),
                                            "options", List.of(
                                                     Map.of("type", "provider", "connector-id", "numbrrs",
                                                            "setup-playbook", "setup.yaml"))));
            }
            return Result.of(Map.of("satisfied", true));
        };

        Files.writeString(tempDir.resolve("setup.yaml"), "name: setup\n---\n- configure:\n    provider: numbrrs\n");

        Action configureAction = (params, services) -> Result.of(Map.of("configured", true));

        var registry = registryWith(
                definition("require-capability", requireAction),
                definition("configure", configureAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                                            tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: main\n---\n- require-capability:\n    capability: sms\n");

        var result = runner.run(mainPlaybook, PlaybookRunConfig.defaults());

        assertThat(result.success()).isTrue();
        assertThat(result.trace()).isNotNull();

        var root = result.trace();
        assertThat(root.type()).isEqualTo("playbook");
        assertThat(root.outcome()).isEqualTo(StepOutcome.EXECUTED);

        // Single child — the recovered step, not two siblings (FAILED + EXECUTED)
        assertThat(root.children()).hasSize(1);

        var recoveredStep = root.children().get(0);
        assertThat(recoveredStep.outcome()).isEqualTo(StepOutcome.RECOVERED);
        assertThat(recoveredStep.action()).isEqualTo("require-capability");

        // Recovery sub-playbook trace attached as child
        assertThat(recoveredStep.children()).hasSize(1);

        var subPlaybookTrace = recoveredStep.children().get(0);
        assertThat(subPlaybookTrace.type()).isEqualTo("playbook");
        assertThat(subPlaybookTrace.name()).isEqualTo("setup");
        assertThat(subPlaybookTrace.outcome()).isEqualTo(StepOutcome.EXECUTED);

        // Sub-playbook contains the configure step
        assertThat(subPlaybookTrace.children()).hasSize(1);
        assertThat(subPlaybookTrace.children().get(0).action()).isEqualTo("configure");
        assertThat(subPlaybookTrace.children().get(0).outcome()).isEqualTo(StepOutcome.EXECUTED);
    }

    @Test
    void failed_recovery_produces_single_failed_trace_node() throws IOException {
        Action requireAction = (params, services) ->
                                       Result.failed("sms not ready", "unmet-requirement",
                                                     Map.of("capability", "sms", "options", List.of(
                                                             Map.of("type", "manual", "capability", "sms"))));

        var registry = registryWith(definition("require-capability", requireAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                                            tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: main\n---\n- require-capability:\n    capability: sms\n");

        var result = runner.run(mainPlaybook, new PlaybookRunConfig(false, Map.of(), null, null));

        assertThat(result.success()).isFalse();
        assertThat(result.trace()).isNotNull();

        var root = result.trace();
        assertThat(root.outcome()).isEqualTo(StepOutcome.FAILED);

        // Single child — one FAILED node, not duplicates
        assertThat(root.children()).hasSize(1);

        var failedStep = root.children().get(0);
        assertThat(failedStep.outcome()).isEqualTo(StepOutcome.FAILED);
        assertThat(failedStep.action()).isEqualTo("require-capability");
        assertThat(failedStep.children()).isEmpty();
    }

    @Test
    void multi_step_playbook_traces_recovered_step_alongside_normal_steps() throws IOException {
        var callCount = new AtomicInteger(0);
        Action requireAction = (params, services) -> {
            if (callCount.getAndIncrement() == 0) {
                return Result.failed("sms not ready", "unmet-requirement",
                                     Map.of("capability", "sms", "sub", List.of(),
                                            "options", List.of(
                                                     Map.of("type", "provider", "connector-id", "numbrrs",
                                                            "setup-playbook", "setup.yaml"))));
            }
            return Result.of(Map.of("satisfied", true));
        };

        Files.writeString(tempDir.resolve("setup.yaml"), "name: setup\n---\n- configure:\n    provider: numbrrs\n");

        Action configureAction = (params, services) -> Result.of(Map.of("configured", true));
        Action sendAction      = (params, services) -> Result.of(Map.of("sent", true));

        var registry = registryWith(
                definition("require-capability", requireAction),
                definition("configure", configureAction),
                definition("send-sms", sendAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                                            tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook,
                          "name: main\n---\n- require-capability:\n    capability: sms\n- send-sms:\n    to: '+1234'\n");

        var result = runner.run(mainPlaybook, PlaybookRunConfig.defaults());

        assertThat(result.success()).isTrue();
        assertThat(result.trace()).isNotNull();

        var root = result.trace();
        assertThat(root.outcome()).isEqualTo(StepOutcome.EXECUTED);

        // Two children: recovered step + normal step
        assertThat(root.children()).hasSize(2);

        assertThat(root.children().get(0).outcome()).isEqualTo(StepOutcome.RECOVERED);
        assertThat(root.children().get(0).action()).isEqualTo("require-capability");

        assertThat(root.children().get(1).outcome()).isEqualTo(StepOutcome.EXECUTED);
        assertThat(root.children().get(1).action()).isEqualTo("send-sms");
    }


    @Test
    void recovers_from_unmet_requirement_via_setup_playbook() throws IOException {
        var callCount = new AtomicInteger(0);
        Action requireAction = (params, services) -> {
            if (callCount.getAndIncrement() == 0) {
                return Result.failed("sms not ready", "unmet-requirement",
                        Map.of("capability", "sms", "sub", List.of(),
                                "options", List.of(
                                        Map.of("type", "provider", "connector-id", "numbrrs",
                                                "setup-playbook", "setup.yaml"))));
            }
            return Result.of(Map.of("satisfied", true));
        };

        Files.writeString(tempDir.resolve("setup.yaml"), "name: setup\n---\n- configure:\n    provider: numbrrs\n");

        Action configureAction = (params, services) -> Result.of(Map.of("configured", true));

        var registry = registryWith(
                definition("require-capability", requireAction),
                definition("configure", configureAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: main\n---\n- require-capability:\n    capability: sms\n");

        var result = runner.run(mainPlaybook, PlaybookRunConfig.defaults());

        assertThat(result.error()).as("run error").isNull();
        assertThat(result.success()).isTrue();
        assertThat(callCount.get()).isEqualTo(2);
    }

    @Test
    void fails_when_no_handler_registered() throws IOException {
        Action requireAction = (params, services) ->
                Result.failed("sms not ready", "unmet-requirement",
                        Map.of("capability", "sms", "options", List.of(
                                Map.of("type", "provider", "setup-playbook", "setup.yaml"))));

        var registry = registryWith(definition("require-capability", requireAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                tempDir, null, null, List.of());

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: test\n---\n- require-capability:\n    capability: sms\n");

        var result = runner.run(mainPlaybook, new PlaybookRunConfig(false, Map.of(), null, null));

        assertThat(result.success()).isFalse();
    }

    @Test
    void stops_at_depth_limit() throws IOException {
        Action alwaysFailAction = (params, services) ->
                Result.failed("not ready", "unmet-requirement",
                        Map.of("capability", "x", "options", List.of(
                                Map.of("type", "provider", "connector-id", "p",
                                        "setup-playbook", "deeper.yaml"))));

        Files.writeString(tempDir.resolve("deeper.yaml"),
                "name: test\n---\n- require-capability:\n    capability: x\n");

        var registry = registryWith(definition("require-capability", alwaysFailAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: test\n---\n- require-capability:\n    capability: x\n");

        var result = runner.run(mainPlaybook, new PlaybookRunConfig(false, Map.of(), null, null));

        assertThat(result.success()).isFalse();
    }

    @Test
    void detects_cycle() throws IOException {
        var callCount = new AtomicInteger(0);
        Action failAction = (params, services) -> {
            String setupPath = callCount.getAndIncrement() == 0 ? "b.yaml" : "main.yaml";
            return Result.failed("not ready", "unmet-requirement",
                    Map.of("capability", "x", "options", List.of(
                            Map.of("type", "provider", "connector-id", "p",
                                    "setup-playbook", setupPath))));
        };

        Files.writeString(tempDir.resolve("b.yaml"),
                "name: test\n---\n- require-capability:\n    capability: x\n");

        var registry = registryWith(definition("require-capability", failAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: test\n---\n- require-capability:\n    capability: x\n");

        var result = runner.run(mainPlaybook, new PlaybookRunConfig(false, Map.of(), null, null));

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("Circular recovery");
    }

    @Test
    void manual_only_returns_enriched_error() throws IOException {
        Action requireAction = (params, services) ->
                Result.failed("sms not ready", "unmet-requirement",
                        Map.of("capability", "sms", "sub", List.of("receive"),
                                "options", List.of(Map.of("type", "manual", "capability", "sms"))));

        var registry = registryWith(definition("require-capability", requireAction));

        var runner = new PlaybookRunnerCore(registry, new MapServiceRegistry(),
                tempDir, null, null, List.of(new UnmetRequirementHandler()));

        var mainPlaybook = tempDir.resolve("main.yaml");
        Files.writeString(mainPlaybook, "name: test\n---\n- require-capability:\n    capability: sms\n");

        var result = runner.run(mainPlaybook, new PlaybookRunConfig(false, Map.of(), null, null));

        assertThat(result.success()).isFalse();
        assertThat(result.error()).contains("manual resolution");
    }

    private static PluginRegistry registryWith(Definition... defs) {
        var registry = new SimplePluginRegistry();
        for (var def : defs) {
            registry.register(def);
        }
        return registry;
    }

    private static Definition definition(String name, Action action) {
        return Definition.of(name).execute(action).absorbSiblings(true).build();
    }

    private static class SimplePluginRegistry implements PluginRegistry {
        private final java.util.concurrent.ConcurrentHashMap<String, Definition> defs = new java.util.concurrent.ConcurrentHashMap<>();
        @Override public void register(Definition definition) { defs.put(definition.name(), definition); }
        @Override public Optional<Definition> unregister(String actionName) { return Optional.ofNullable(defs.remove(actionName)); }
        @Override public Optional<Definition> resolve(String actionName) { return Optional.ofNullable(defs.get(actionName)); }
        @Override public Set<String> availableActions() { return defs.keySet(); }
    }
}
