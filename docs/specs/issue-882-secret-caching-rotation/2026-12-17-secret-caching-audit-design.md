# Secret Caching and Audit Logging — Design Spec

**Issue:** casehubio/platform#882
**Date:** 2026-12-17
**Scope:** Caffeine-backed cache and structured audit logging for `SecretManager` SPI. TTL-based expiry with `SecretChangedEvent` API for future invalidation. No active watchers (K8s, Vault) in this iteration.

## Overview

Add caching and audit logging as `@Decorator` cross-cutting concerns on the `SecretManager` SPI. When `casehub-platform-secrets-cache` (Quarkus) or `casehub-platform-secrets-cache-spring` (Spring) is on the classpath, every `SecretManager` implementation automatically gets Caffeine-backed caching and structured audit logging.

This follows the established platform pattern: `platform-observability` adds instrumentation to SPIs via decorators without modifying the implementations themselves.

## Module Structure

Three new modules following the three-layer model:

### casehub-platform-secrets-cache-core

Framework-neutral core. No CDI, no Spring — pure Java + Caffeine.

**Dependencies:**
- `casehub-platform-api` (SecretManager, SecretNotFoundException)
- `com.github.ben-manes.caffeine:caffeine`

**Classes:**

`CachingSecretManagerCore` — wraps any `SecretManager` with a Caffeine cache:

```java
public class CachingSecretManagerCore implements SecretManager {

    private final SecretManager delegate;
    private final Cache<String, Map<String, Object>> cache;

    public CachingSecretManagerCore(SecretManager delegate, int ttlSeconds, int maxSize) {
        this.delegate = Objects.requireNonNull(delegate);
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(ttlSeconds, TimeUnit.SECONDS)
                .maximumSize(maxSize)
                .build();
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return cache.get(secretName, delegate::secret);
    }

    public void invalidate(String secretName) {
        cache.invalidate(secretName);
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }
}
```

`SecretChangedEvent` — event record for cache invalidation. Backend-specific watchers (K8s, Vault) can fire this event in future iterations:

```java
public record SecretChangedEvent(String secretName) {}
```

`AuditingSecretManagerCore` — wraps any `SecretManager` with structured audit logging:

```java
public class AuditingSecretManagerCore implements SecretManager {

    private static final Logger LOG = Logger.getLogger(AuditingSecretManagerCore.class.getName());

    private final SecretManager delegate;

    public AuditingSecretManagerCore(SecretManager delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        LOG.infof("secret.access: name=%s", secretName);
        return delegate.secret(secretName);
    }
}
```

Audit logs the secret name only — never values. Calling context (user, caseId) is application-layer and not available at the platform SPI level.

### casehub-platform-secrets-cache (Quarkus)

Quarkus CDI wiring using `@Decorator`.

**Dependencies:**
- `casehub-platform-secrets-cache-core`
- `casehub-platform-api`
- `io.quarkus:quarkus-arc`

**Classes:**

`CachedSecretManager` — `@Decorator @Priority(1700)`:

```java
@Decorator
@Priority(1700)
public class CachedSecretManager implements SecretManager {

    private final CachingSecretManagerCore caching;

    @Inject
    CachedSecretManager(
            @Delegate SecretManager delegate,
            @ConfigProperty(name = "casehub.secrets.cache.ttl-seconds",
                            defaultValue = "300") int ttlSeconds,
            @ConfigProperty(name = "casehub.secrets.cache.max-size",
                            defaultValue = "100") int maxSize) {
        this.caching = new CachingSecretManagerCore(delegate, ttlSeconds, maxSize);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return caching.secret(secretName);
    }

    void onSecretChanged(@ObservesAsync SecretChangedEvent event) {
        caching.invalidate(event.secretName());
    }
}
```

`AuditedSecretManager` — `@Decorator @Priority(1800)`:

```java
@Decorator
@Priority(1800)
public class AuditedSecretManager implements SecretManager {

    private final AuditingSecretManagerCore auditing;

    @Inject
    AuditedSecretManager(@Delegate SecretManager delegate) {
        this.auditing = new AuditingSecretManagerCore(delegate);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return auditing.secret(secretName);
    }
}
```

### casehub-platform-secrets-cache-spring (Spring Boot)

Spring Boot auto-configuration wrapping the existing `SecretManager` bean.

**Dependencies:**
- `casehub-platform-secrets-cache-core`
- `casehub-platform-api`
- Spring Boot auto-configuration

**Classes:**

`SecretManagerCacheSpringAutoConfiguration`:

```java
@AutoConfiguration
@ConditionalOnBean(SecretManager.class)
public class SecretManagerCacheSpringAutoConfiguration {

    @Bean
    @Primary
    public SecretManager auditedCachedSecretManager(
            SecretManager delegate,
            @Value("${casehub.secrets.cache.ttl-seconds:300}") int ttlSeconds,
            @Value("${casehub.secrets.cache.max-size:100}") int maxSize) {
        CachingSecretManagerCore cached = new CachingSecretManagerCore(
                delegate, ttlSeconds, maxSize);
        return new AuditingSecretManagerCore(cached);
    }
}
```

Spring does not have CDI decorators, so the auto-configuration composes the wrappers explicitly: audit wraps cache wraps delegate. Order matches the Quarkus decorator chain.

## Priority Ordering

| Priority | Decorator | Role |
|----------|-----------|------|
| 1800 | `AuditedSecretManager` | Logs every access (including cache hits) |
| 1700 | `CachedSecretManager` | Caffeine cache with TTL |
| — | Backend (`VaultSecretManager`, `MockSecretManager`) | Actual secret resolution |

Audit wraps cache so that every `secret()` call is logged for compliance — not just cache misses.

## Configuration

```properties
# Cache TTL in seconds (default: 300 / 5 minutes)
casehub.secrets.cache.ttl-seconds=300

# Max cache entries (default: 100)
casehub.secrets.cache.max-size=100
```

No `cache.enabled` toggle. Adding the module to the classpath enables both caching and audit. Removing it disables them. This follows the platform pattern: module presence is the activation mechanism.

## Data Flow

```
JQ: $secret.openai.apiKey
  → AuditedSecretManager.secret("openai")     [@Priority(1800)]
    → log: "secret.access: name=openai"
    → CachedSecretManager.secret("openai")     [@Priority(1700)]
      → cache hit? return cached Map
      → cache miss? delegate.secret("openai")
        → VaultSecretManager / MockSecretManager
        → result cached with TTL
  → {apiKey: "sk-proj-..."}
```

### Cache Invalidation (future)

```
K8s Secret modified / Vault lease expired (future watcher)
  → Event.fireAsync(new SecretChangedEvent("openai"))
  → CachedSecretManager.onSecretChanged()
  → cache.invalidate("openai")
  → next secret() call fetches fresh from backend
```

## Error Handling

- **`SecretNotFoundException`:** Propagated from delegate. Not cached — a missing secret should be re-checked on next access in case it was added.
- **Delegate exceptions:** Any exception from the delegate propagates through both decorators. Caffeine's `cache.get()` does not cache exceptional results.
- **Audit log failure:** Logging failures do not block secret resolution. SLF4J/JUL handles this internally.

## Testing

### Core unit tests (`secrets-cache-core`)

`CachingSecretManagerCoreTest`:
- Cache hit: second call does not invoke delegate (verify with mock)
- Cache miss: first call invokes delegate, result returned and cached
- TTL expiry: after TTL elapses, next call re-fetches from delegate
- `invalidate(name)`: evicts specific entry, next call re-fetches
- `invalidateAll()`: clears entire cache, all entries re-fetched
- `SecretNotFoundException` propagation: delegate throws, exception not cached, next call retries

`AuditingSecretManagerCoreTest`:
- Logs secret name on access
- Never logs secret values
- Delegates to underlying `SecretManager`

### Quarkus integration tests (`secrets-cache`)

`CachedSecretManagerTest` (`@QuarkusTest`):
- Decorator ordering: audit runs before cache (verify via call order)
- CDI event: firing `SecretChangedEvent` invalidates the cached entry
- Config properties: custom TTL and max-size are respected
- Decorators compose with `@DefaultBean` MockSecretManager

### Spring integration tests (`secrets-cache-spring`)

`SecretManagerCacheSpringAutoConfigurationTest` (`@SpringBootTest`):
- Auto-configuration wraps existing `SecretManager` bean
- Caching and audit applied in correct order
- Configuration properties respected

## Out of Scope

- K8s Secret watcher — `SecretChangedEvent` API is ready; watcher is a follow-up issue
- Vault lease renewal / rotation callbacks — same, follow-up issue
- Micrometer metrics on secret access — follow the observability decorator pattern separately if needed
- Per-backend TTL configuration
- Application-layer audit context (user, caseId) — not available at the platform SPI level
- Audit sink configuration (Elasticsearch, etc.) — standard logging infrastructure concern

## References

- `platform-api/src/main/java/io/casehub/platform/api/expression/SecretManager.java` — SPI definition
- `platform-api/src/main/java/io/casehub/platform/api/expression/SecretNotFoundException.java` — exception
- `platform-observability-core/src/main/java/io/casehub/platform/observability/InstrumentedAgentBackend.java` — core wrapper pattern precedent
- `platform-observability/src/main/java/io/casehub/platform/observability/quarkus/ObservedAgentBackend.java` — `@Decorator @Priority(1900)` precedent
- `secrets-vault-core/src/main/java/io/casehub/platform/secrets/vault/VaultSecretManagerCore.java` — three-layer core pattern
- `secrets-vault/src/main/java/io/casehub/platform/secrets/vault/VaultSecretManager.java` — Quarkus CDI wiring pattern
- `secrets-vault-spring/src/main/java/io/casehub/platform/secrets/vault/spring/VaultSecretManagerSpringAutoConfiguration.java` — Spring auto-config pattern
- `qhorus/cache/pom.xml` — Caffeine usage precedent in casehub
- `docs/specs/issue-881-hashicorp-vault-secret-mgr/2026-12-17-vault-secret-manager-design.md` — predecessor spec, deferred caching/rotation/audit to this issue
- casehubio/platform#881 — Vault SecretManager integration (landed)
- casehubio/platform#882 — this issue
- casehubio/engine#247 — parent issue introducing SecretManager SPI
