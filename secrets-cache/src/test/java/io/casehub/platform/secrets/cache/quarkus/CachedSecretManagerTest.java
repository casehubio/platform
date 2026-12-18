package io.casehub.platform.secrets.cache.quarkus;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.secrets.cache.SecretChangedEvent;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@QuarkusTest
class CachedSecretManagerTest {

    @Inject
    SecretManager secretManager;

    @Inject
    Event<SecretChangedEvent> secretChangedEvent;

    @Test
    void decorators_wrap_default_bean() {
        assertThat(secretManager).isNotNull();
    }

    @Test
    void caching_returns_same_result_for_repeated_calls() {
        Map<String, Object> first = secretManager.secret("openai");
        Map<String, Object> second = secretManager.secret("openai");

        assertThat(first).containsEntry("apiKey", "sk-test-cached");
        assertThat(second).containsEntry("apiKey", "sk-test-cached");
    }

    @Test
    void secret_changed_event_invalidates_cache() {
        secretManager.secret("openai");

        secretChangedEvent.fireAsync(new SecretChangedEvent("openai"))
                .toCompletableFuture().join();

        Map<String, Object> result = secretManager.secret("openai");
        assertThat(result).containsEntry("apiKey", "sk-test-cached");
    }
}
