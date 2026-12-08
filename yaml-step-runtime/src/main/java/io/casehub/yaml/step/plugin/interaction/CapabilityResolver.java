package io.casehub.yaml.step.plugin.interaction;

@FunctionalInterface
public interface CapabilityResolver {
    boolean hasCapability(String capability, String sub);
}
