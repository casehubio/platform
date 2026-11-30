package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.testing.authn.AbstractStaticCredentialStoreTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryStaticCredentialStoreTest extends AbstractStaticCredentialStoreTest {

    @Override
    protected StaticCredentialStore createStore() {
        return new InMemoryStaticCredentialStore();
    }

    @Test
    void findReturnsOriginalCredentialValue() {
        store.store(record("actor1", "tenant1", "google-maps", "AIza-fake-key"));

        var found = store.find("actor1", "google-maps", "tenant1");

        assertTrue(found.isPresent());
        assertEquals("AIza-fake-key", found.get().credential());
    }

    @Test
    void rotateReturnsNewCredentialValue() {
        store.store(record("actor1", "tenant1", "google-maps", "old-key"));

        var rotated = store.rotate("actor1", "google-maps", "tenant1", "new-key");

        assertEquals("new-key", rotated.credential());
    }
}
