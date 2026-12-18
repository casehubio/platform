package io.casehub.platform.secrets.cache;

import io.casehub.platform.api.expression.SecretManager;
import io.casehub.platform.api.expression.SecretNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class CachingSecretManagerCoreTest {

    @Test
    void cache_hit_does_not_invoke_delegate() {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            return Map.of("apiKey", "sk-test");
        };
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        caching.secret("openai");
        caching.secret("openai");

        assertThat(counter.get()).isEqualTo(1);
    }

    @Test
    void cache_miss_invokes_delegate_and_returns_result() {
        SecretManager delegate = name -> Map.of("apiKey", "sk-" + name);
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        Map<String, Object> result = caching.secret("openai");

        assertThat(result).containsEntry("apiKey", "sk-openai");
    }

    @Test
    void different_secrets_are_cached_independently() {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            return Map.of("name", name);
        };
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        caching.secret("openai");
        caching.secret("database");
        caching.secret("openai");
        caching.secret("database");

        assertThat(counter.get()).isEqualTo(2);
    }

    @Test
    void invalidate_evicts_specific_entry() {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            return Map.of("apiKey", "sk-test");
        };
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        caching.secret("openai");
        assertThat(counter.get()).isEqualTo(1);

        caching.invalidate("openai");
        caching.secret("openai");
        assertThat(counter.get()).isEqualTo(2);
    }

    @Test
    void invalidateAll_clears_entire_cache() {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            return Map.of("name", name);
        };
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        caching.secret("openai");
        caching.secret("database");
        assertThat(counter.get()).isEqualTo(2);

        caching.invalidateAll();
        caching.secret("openai");
        caching.secret("database");
        assertThat(counter.get()).isEqualTo(4);
    }

    @Test
    void cache_expires_after_ttl() throws InterruptedException {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            return Map.of("apiKey", "sk-test");
        };
        var caching = new CachingSecretManagerCore(delegate, 1, 100);

        caching.secret("openai");
        assertThat(counter.get()).isEqualTo(1);

        Thread.sleep(1500);
        caching.secret("openai");
        assertThat(counter.get()).isEqualTo(2);
    }

    @Test
    void delegate_exception_is_not_cached() {
        var counter = new AtomicInteger();
        SecretManager delegate = name -> {
            counter.incrementAndGet();
            throw new SecretNotFoundException(name);
        };
        var caching = new CachingSecretManagerCore(delegate, 300, 100);

        assertThatThrownBy(() -> caching.secret("missing"))
                .isInstanceOf(SecretNotFoundException.class);
        assertThatThrownBy(() -> caching.secret("missing"))
                .isInstanceOf(SecretNotFoundException.class);

        assertThat(counter.get()).isEqualTo(2);
    }
}
