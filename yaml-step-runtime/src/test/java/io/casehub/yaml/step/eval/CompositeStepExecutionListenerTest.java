package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CompositeStepExecutionListenerTest {

    @Test
    void delegatesBeforeStepToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.beforeStep(step);

        assertThat(calls).containsExactly("l1:before", "l2:before");
    }

    @Test
    void delegatesAfterStepToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.afterStep(step, Result.of(Map.of()), Map.of());

        assertThat(calls).containsExactly("l1:after", "l2:after");
    }

    @Test
    void delegatesOnBackgroundFailureToAllListeners() {
        var calls = new ArrayList<String>();
        var l1 = recording("l1", calls);
        var l2 = recording("l2", calls);
        var composite = new CompositeStepExecutionListener(l1, l2);

        composite.onBackgroundFailure("step1", Result.failed("oops"));

        assertThat(calls).containsExactly("l1:bgfail", "l2:bgfail");
    }

    @Test
    void emptyCompositeDoesNothing() {
        var composite = new CompositeStepExecutionListener();
        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.beforeStep(step);
        composite.afterStep(step, Result.of(Map.of()), Map.of());
        composite.onBackgroundFailure("step1", Result.failed("oops"));
    }

    @Test
    void isolatesListenerFailures() {
        var calls = new ArrayList<String>();
        var failing = new StepExecutionListener() {
            @Override
            public void beforeStep(ResolvedStep step) {throw new RuntimeException("boom");}

            @Override
            public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
                throw new RuntimeException("boom");
            }
        };
        var healthy   = recording("ok", calls);
        var composite = new CompositeStepExecutionListener(failing, healthy);

        var step = new ResolvedStep.PluginStep(null, "greet", Map.of(), Map.of());
        composite.beforeStep(step);
        composite.afterStep(step, Result.of(Map.of()), Map.of());

        assertThat(calls).containsExactly("ok:before", "ok:after");
    }


    private static StepExecutionListener recording(String name, List<String> calls) {
        return new StepExecutionListener() {
            @Override
            public void beforeStep(ResolvedStep step) { calls.add(name + ":before"); }
            @Override
            public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
                calls.add(name + ":after");
            }
            @Override
            public void onBackgroundFailure(String stepName, Result result) {
                calls.add(name + ":bgfail");
            }
        };
    }
}
