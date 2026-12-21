package io.casehub.platform.authn.inmem;

import io.casehub.platform.api.authn.OAuthTokenRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryOAuthTokenStoreMultiCredentialTest {

    private InMemoryOAuthTokenStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryOAuthTokenStore();
    }

    @Test
    void storeMultipleCredentialsSameProvider() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        assertThat(store.findAllForProvider("actor1", "google", "tenant1")).hasSize(2);
    }

    @Test
    void findByActorIdReturnsDefault() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        var result = store.findByActorId("actor1", "google", "tenant1");
        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("work");
        assertThat(result.get().isDefault()).isTrue();
    }

    @Test
    void findByNameReturnsSpecificCredential() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        var result = store.findByName("actor1", "google", "tenant1", "personal");
        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("personal");
    }

    @Test
    void findByNameReturnsEmptyForNonexistent() {
        store.store(token("google", "work", true));

        assertThat(store.findByName("actor1", "google", "tenant1", "nonexistent")).isEmpty();
    }

    @Test
    void deleteByNameRemovesOnlyNamedCredential() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        store.deleteByName("actor1", "google", "tenant1", "personal");

        assertThat(store.findAllForProvider("actor1", "google", "tenant1")).hasSize(1);
        assertThat(store.findByName("actor1", "google", "tenant1", "work")).isPresent();
        assertThat(store.findByName("actor1", "google", "tenant1", "personal")).isEmpty();
    }

    @Test
    void deleteRemovesAllForProvider() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        store.delete("actor1", "google", "tenant1");

        assertThat(store.findAllForProvider("actor1", "google", "tenant1")).isEmpty();
    }

    @Test
    void setDefaultSwitchesDefaultFlag() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        store.setDefault("actor1", "google", "tenant1", "personal");

        var work = store.findByName("actor1", "google", "tenant1", "work").orElseThrow();
        var personal = store.findByName("actor1", "google", "tenant1", "personal").orElseThrow();
        assertThat(work.isDefault()).isFalse();
        assertThat(personal.isDefault()).isTrue();
    }

    @Test
    void findByActorIdReturnsNewDefaultAfterSwitch() {
        store.store(token("google", "work", true));
        store.store(token("google", "personal", false));

        store.setDefault("actor1", "google", "tenant1", "personal");

        var result = store.findByActorId("actor1", "google", "tenant1");
        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("personal");
    }

    @Test
    void credentialsDontLeakAcrossProviders() {
        store.store(token("google", "work", true));
        store.store(token("github", "work", true));

        assertThat(store.findAllForProvider("actor1", "google", "tenant1")).hasSize(1);
        assertThat(store.findAllForProvider("actor1", "github", "tenant1")).hasSize(1);
    }

    private static OAuthTokenRecord token(String provider, String name, boolean isDefault) {
        return new OAuthTokenRecord("actor1", "tenant1", provider,
                "access-" + name, "refresh-" + name, Set.of("openid"),
                Instant.now().plusSeconds(3600), Instant.now(), name, isDefault, null);
    }
}
