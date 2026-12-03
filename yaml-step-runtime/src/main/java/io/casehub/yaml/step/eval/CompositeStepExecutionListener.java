package io.casehub.yaml.step.eval;

import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.step.catalog.ResolvedStep;

import java.util.List;
import java.util.Map;

public final class CompositeStepExecutionListener implements StepExecutionListener {

    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(CompositeStepExecutionListener.class.getName());

    private final List<StepExecutionListener> listeners;

    public CompositeStepExecutionListener(StepExecutionListener... listeners) {
        this.listeners = List.of(listeners);
    }

    @Override
    public void beforeStep(ResolvedStep step) {
        for (var listener : listeners) {
            try {
                listener.beforeStep(step);
            } catch (Exception e) {
                LOG.warning(() -> "Listener " + listener.getClass().getSimpleName() + " failed in beforeStep: " + e.getMessage());
            }
        }
    }

    @Override
    public void afterStep(ResolvedStep step, Result result, Map<String, Object> detail) {
        for (var listener : listeners) {
            try {
                listener.afterStep(step, result, detail);
            } catch (Exception e) {
                LOG.warning(() -> "Listener " + listener.getClass().getSimpleName() + " failed in afterStep: " + e.getMessage());
            }
        }
    }

    @Override
    public void onBackgroundFailure(String stepName, Result result) {
        for (var listener : listeners) {
            try {
                listener.onBackgroundFailure(stepName, result);
            } catch (Exception e) {
                LOG.warning(() -> "Listener " + listener.getClass().getSimpleName() + " failed in onBackgroundFailure: " + e.getMessage());
            }
        }
    }
}
