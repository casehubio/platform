package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.SecretChangedEvent;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@QuarkusTest
class CachedSecretManagerTest {

    @Inject
    SecretManager secretManager;

    @Inject
    CountingSecretManager counting;

    @Inject
    Event<SecretChangedEvent> secretChangedEvent;

    @Inject
    SecretCacheRegistry cacheRegistry;

    @BeforeEach
    void resetState() {
        counting.reset();
        cacheRegistry.invalidateAll();
    }

    @Test
    void decorators_are_active() {
        assertThat(secretManager).isNotNull();
        secretManager.secret("openai");
        secretManager.secret("openai");
        // If decorators are active, caching means only 1 delegate call
        assertThat(counting.callCount()).isEqualTo(1);
    }

    @Test
    void caching_avoids_repeated_delegate_calls() {
        secretManager.secret("openai");
        secretManager.secret("openai");

        assertThat(counting.callCount()).isEqualTo(1);
    }

    @Test
    void secret_changed_event_invalidates_cache() {
        secretManager.secret("openai");
        assertThat(counting.callCount()).isEqualTo(1);

        secretChangedEvent.fireAsync(new SecretChangedEvent("openai"))
                .toCompletableFuture().join();

        secretManager.secret("openai");
        assertThat(counting.callCount()).isEqualTo(2);
    }
}
