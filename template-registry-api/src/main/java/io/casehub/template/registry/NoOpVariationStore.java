package io.casehub.template.registry;

import java.util.List;

final class NoOpVariationStore implements VariationStore {

    static final NoOpVariationStore INSTANCE = new NoOpVariationStore();

    private NoOpVariationStore() {}

    @Override
    public void save(String namespace, String templateName, String pattern) {}

    @Override
    public List<LearnedVariation> loadAll(String namespace) {
        return List.of();
    }

    @Override
    public void delete(String namespace, String templateName, String pattern) {}

    @Override
    public void deleteAll(String namespace) {}
}
