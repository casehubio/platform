package io.casehub.rule.language.api;

/**
 * SPI for building a {@link ModelDescriptor} from a source.
 * The first provider derives it from Java classes by reflection.
 */
@FunctionalInterface
public interface ModelDescriptorProvider {

    /**
     * Build a model descriptor from the given root classes.
     *
     * @param modelName the model name (e.g. "billing")
     * @param roots     the root entity classes to scan
     * @return the built descriptor
     */
    ModelDescriptor build(String modelName, Class<?>... roots);
}
