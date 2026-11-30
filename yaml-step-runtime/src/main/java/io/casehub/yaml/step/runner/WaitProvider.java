package io.casehub.yaml.step.runner;

@FunctionalInterface
public interface WaitProvider {
    WaitResult await(WaitRequest request);
}
