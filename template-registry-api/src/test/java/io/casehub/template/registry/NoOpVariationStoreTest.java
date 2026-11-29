package io.casehub.template.registry;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoOpVariationStoreTest {

    @Test
    void noOp_loadAll_returnsEmptyList() {
        VariationStore store = VariationStore.noOp();
        assertThat(store.loadAll("test-ns")).isEmpty();
    }

    @Test
    void noOp_save_doesNotThrow() {
        VariationStore store = VariationStore.noOp();
        store.save("test-ns", "template1", "pattern ${x}");
        assertThat(store.loadAll("test-ns")).isEmpty();
    }

    @Test
    void noOp_delete_doesNotThrow() {
        VariationStore store = VariationStore.noOp();
        store.delete("test-ns", "template1", "pattern ${x}");
    }

    @Test
    void noOp_deleteAll_doesNotThrow() {
        VariationStore store = VariationStore.noOp();
        store.deleteAll("test-ns");
    }

    @Test
    void noOp_returnsSameInstance() {
        assertThat(VariationStore.noOp()).isSameAs(VariationStore.noOp());
    }
}
