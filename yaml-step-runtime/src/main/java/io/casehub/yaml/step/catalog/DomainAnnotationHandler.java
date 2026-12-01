package io.casehub.yaml.step.catalog;

@FunctionalInterface
public interface DomainAnnotationHandler {
    void handle(ResolvedStep step, AnnotationContext context);
}
