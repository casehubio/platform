package io.casehub.platform.testing.authn;

import io.casehub.platform.api.authn.CredentialState;
import io.casehub.platform.api.authn.CredentialType;
import io.casehub.platform.api.authn.StaticCredentialRecord;
import io.casehub.platform.api.authn.StaticCredentialStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public abstract class AbstractStaticCredentialStoreTest {

    protected StaticCredentialStore store;

    protected abstract StaticCredentialStore createStore();

    @BeforeEach
    protected void setUp() {
        store = createStore();
    }

    @Test
    void storeAndFind() {
        store.store(record("actor1", "tenant1", "google-maps", "key-1"));

        var found = store.find("actor1", "google-maps", "tenant1");

        assertTrue(found.isPresent());
        assertEquals("actor1", found.get().actorId());
        assertEquals("tenant1", found.get().tenancyId());
        assertEquals("google-maps", found.get().provider());
        assertEquals(CredentialType.API_KEY, found.get().type());
    }

    @Test
    void findReturnsEmptyForMissing() {
        assertTrue(store.find("actor1", "google-maps", "tenant1").isEmpty());
    }

    @Test
    void storeOverwritesExistingActiveCredential() {
        store.store(record("actor1", "tenant1", "slack", "old-token"));
        store.store(record("actor1", "tenant1", "slack", "new-token"));

        var all = store.findAll("actor1", "tenant1");
        assertEquals(1, all.size());
    }

    @Test
    void findAllReturnsByActorAndTenant() {
        store.store(record("actor1", "tenant1", "google-maps", "key1"));
        store.store(record("actor1", "tenant1", "github", "ghp_fake"));
        store.store(record("actor2", "tenant1", "github", "ghp_other"));

        var results = store.findAll("actor1", "tenant1");
        assertEquals(2, results.size());
    }

    @Test
    void findAllReturnsEmptyForUnknown() {
        assertTrue(store.findAll("unknown", "tenant1").isEmpty());
    }

    @Test
    void findAllIsolatesByTenant() {
        store.store(record("actor1", "tenant1", "google-maps", "key1"));
        store.store(record("actor1", "tenant2", "google-maps", "key2"));

        var results = store.findAll("actor1", "tenant1");
        assertEquals(1, results.size());
    }

    @Test
    void deleteRemovesRecord() {
        store.store(record("actor1", "tenant1", "slack", "token"));

        store.delete("actor1", "slack", "tenant1");

        assertTrue(store.find("actor1", "slack", "tenant1").isEmpty());
    }

    @Test
    void deleteNonExistentIsNoOp() {
        assertDoesNotThrow(() -> store.delete("actor1", "slack", "tenant1"));
    }

    @Test
    void lookupFindsStoredCredential() {
        store.store(record("actor1", "tenant1", "google-maps", "AIza-fake-key"));

        var found = store.lookup("AIza-fake-key");

        assertTrue(found.isPresent());
        assertEquals("actor1", found.get().actorId());
    }

    @Test
    void lookupReturnsEmptyForUnknown() {
        assertTrue(store.lookup("nonexistent").isEmpty());
    }

    @Test
    void lookupDoesNotReturnRevokedCredentials() {
        store.store(record("actor1", "tenant1", "slack", "token-1"));
        store.revoke("actor1", "slack", "tenant1");

        assertTrue(store.lookup("token-1").isEmpty());
    }

    @Test
    void lookupReturnsBothActiveAndGracePeriodCredentials() {
        store.store(record("actor1", "tenant1", "slack", "old-token"));
        store.rotate("actor1", "slack", "tenant1", "new-token");

        assertTrue(store.lookup("old-token").isPresent());
        assertTrue(store.lookup("new-token").isPresent());
    }

    @Test
    void rotateCreatesNewActive() {
        store.store(record("actor1", "tenant1", "google-maps", "old-key"));

        var newRecord = store.rotate("actor1", "google-maps", "tenant1", "new-key");

        assertEquals("actor1", newRecord.actorId());
        assertEquals(CredentialState.ACTIVE, newRecord.state());
        assertNotNull(newRecord.createdAt());
    }

    @Test
    void findAfterRotateReturnsNewActive() {
        store.store(record("actor1", "tenant1", "google-maps", "old-key"));
        store.rotate("actor1", "google-maps", "tenant1", "new-key");

        var active = store.find("actor1", "google-maps", "tenant1");
        assertTrue(active.isPresent());
        assertEquals(CredentialState.ACTIVE, active.get().state());
    }

    @Test
    void rotateWithExistingGracePeriodRevokesIt() {
        store.store(record("actor1", "tenant1", "slack", "key-v1"));
        store.rotate("actor1", "slack", "tenant1", "key-v2");
        store.rotate("actor1", "slack", "tenant1", "key-v3");

        assertTrue(store.lookup("key-v1").isEmpty());
        assertTrue(store.lookup("key-v2").isPresent());
        assertTrue(store.lookup("key-v3").isPresent());
    }

    @Test
    void revokeMarksAllAsRevoked() {
        store.store(record("actor1", "tenant1", "slack", "key-v1"));
        store.rotate("actor1", "slack", "tenant1", "key-v2");

        store.revoke("actor1", "slack", "tenant1");

        assertTrue(store.lookup("key-v1").isEmpty());
        assertTrue(store.lookup("key-v2").isEmpty());
        assertTrue(store.find("actor1", "slack", "tenant1").isEmpty());
    }

    @Test
    void revokeNonExistentIsNoOp() {
        assertDoesNotThrow(() -> store.revoke("actor1", "slack", "tenant1"));
    }

    @Test
    void findReturnsOnlyActiveCredential() {
        store.store(record("actor1", "tenant1", "slack", "key-v1"));
        store.rotate("actor1", "slack", "tenant1", "key-v2");

        var found = store.find("actor1", "slack", "tenant1");
        assertTrue(found.isPresent());
        assertEquals(CredentialState.ACTIVE, found.get().state());
    }

    @Test
    void findAllReturnsOnlyActiveCredentials() {
        store.store(record("actor1", "tenant1", "google-maps", "key1"));
        store.store(record("actor1", "tenant1", "github", "ghp_fake"));
        store.rotate("actor1", "google-maps", "tenant1", "key2");

        var results = store.findAll("actor1", "tenant1");
        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(r -> r.state() == CredentialState.ACTIVE));
    }

    @Test
    void deleteRemovesAllStatesForTuple() {
        store.store(record("actor1", "tenant1", "slack", "key-v1"));
        store.rotate("actor1", "slack", "tenant1", "key-v2");

        store.delete("actor1", "slack", "tenant1");

        assertTrue(store.find("actor1", "slack", "tenant1").isEmpty());
        assertTrue(store.lookup("key-v1").isEmpty());
        assertTrue(store.lookup("key-v2").isEmpty());
    }


    @Test
    void storeMultipleCredentialsForSameProvider() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        var all = store.findAllForProvider("actor1", "openai", "tenant1");
        assertEquals(2, all.size());
    }

    @Test
    void findReturnsDefaultCredential() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        var found = store.find("actor1", "openai", "tenant1");
        assertTrue(found.isPresent());
        assertEquals("work", found.get().name());
        assertTrue(found.get().isDefault());
    }

    @Test
    void findByNameReturnsSpecificCredential() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        var found = store.findByName("actor1", "openai", "tenant1", "personal");
        assertTrue(found.isPresent());
        assertEquals("personal", found.get().name());
    }

    @Test
    void findByNameReturnsEmptyForMissing() {
        assertTrue(store.findByName("actor1", "openai", "tenant1", "nonexistent").isEmpty());
    }

    @Test
    void deleteByNameRemovesOnlyNamedCredential() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        store.deleteByName("actor1", "openai", "tenant1", "personal");

        assertEquals(1, store.findAllForProvider("actor1", "openai", "tenant1").size());
        assertTrue(store.findByName("actor1", "openai", "tenant1", "work").isPresent());
    }

    @Test
    void deleteByNamePromotesOldestWhenDefaultDeleted() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        store.deleteByName("actor1", "openai", "tenant1", "work");

        var remaining = store.find("actor1", "openai", "tenant1");
        assertTrue(remaining.isPresent());
        assertTrue(remaining.get().isDefault());
    }

    @Test
    void setDefaultChangesWhichIsDefault() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", false));

        store.setDefault("actor1", "openai", "tenant1", "personal");

        var found = store.find("actor1", "openai", "tenant1");
        assertTrue(found.isPresent());
        assertEquals("personal", found.get().name());
    }

    @Test
    void storeWithSameNameUpsertsInsteadOfDuplicate() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "work", true));

        var all = store.findAllForProvider("actor1", "openai", "tenant1");
        assertEquals(1, all.size());
    }

    @Test
    void storeWithIsDefaultTrueClearsSiblingDefaults() {
        store.store(namedRecord("actor1", "tenant1", "openai", "key-1", "work", true));
        store.store(namedRecord("actor1", "tenant1", "openai", "key-2", "personal", true));

        var  allForProvider = store.findAllForProvider("actor1", "openai", "tenant1");
        long defaultCount   = allForProvider.stream().filter(StaticCredentialRecord::isDefault).count();
        assertEquals(1, defaultCount);

        var theDefault = store.find("actor1", "openai", "tenant1");
        assertTrue(theDefault.isPresent());
        assertEquals("personal", theDefault.get().name());
    }

    protected StaticCredentialRecord record(String actorId, String tenancyId,
                                             String provider, String credential) {
        return new StaticCredentialRecord(actorId, tenancyId, provider,
                credential, CredentialType.API_KEY, Instant.now(), Instant.now());
    }

    protected StaticCredentialRecord namedRecord(String actorId, String tenancyId,
                                                 String provider, String credential,
                                                 String name, boolean isDefault) {
        return new StaticCredentialRecord(actorId, tenancyId, provider,
                                          credential, CredentialType.API_KEY, Instant.now(), Instant.now(),
                                          CredentialState.ACTIVE, null, name, isDefault);
    }

}
