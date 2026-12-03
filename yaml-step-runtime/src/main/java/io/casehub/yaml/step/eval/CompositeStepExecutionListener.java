package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;

import java.util.List;
import java.util.Map;

public final class CompositeStepExecutionListener implements StepExecutionListener {

    private final List<StepExecutionListener> listeners;

    public CompositeStepExecutionListener(StepExecutionListener... listeners) {
        this.listeners = List.of(listeners);
    }

    @Override
    public void beforeStep(ResolvedStep step) {
        for (var listener : listeners) {
            listener.beforeStep(step);
        }
    }

    @Override
    public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
        for (var listener : listeners) {
            listener.afterStep(step, result, detail);
        }
    }

    @Override
    public void onBackgroundFailure(String stepName, Result result) {
        for (var listener : listeners) {
            listener.onBackgroundFailure(stepName, result);
        }
    }
}
