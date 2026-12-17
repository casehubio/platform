# HashiCorp Vault SecretManager Integration — Design Spec

**Issue:** casehubio/platform#881
**Date:** 2026-12-17
**Scope:** Core Vault KV v2 read path with Quarkus and Spring parity. Caching, rotation, lease renewal, and audit deferred to #882.

## Overview

Add HashiCorp Vault as a secret backend for the `SecretManager` SPI. When a `casehub-platform-secrets-vault` (Quarkus) or `casehub-platform-secrets-vault-spring` (Spring) module is on the classpath, secrets referenced via `$secret.{name}.{property}` in JQ expressions resolve from Vault KV v2 instead of application properties.

## Module Structure

Three new modules following the established three-layer pattern:

### casehub-platform-secrets-vault-core

Framework-neutral core. No CDI, no Spring — pure Java + platform-api.

**Dependencies:**
- `casehub-platform-api` (SecretManager, SecretNotFoundException)
- `casehub-platform-expression-core` (PropertyMapBuilder)

**Classes:**

`VaultKvReader` — interface abstracting the Vault KV read operation:
```java
public interface VaultKvReader {
    Map<String, String> readSecret(String path);
}
```

Returns `null` or empty map when the path does not exist. The path is fully qualified (mount + secret name).

`VaultSecretManagerCore` — implements `SecretManager`:
```java
public class VaultSecretManagerCore implements SecretManager {

    private final VaultKvReader reader;
    private final String mount;

    public VaultSecretManagerCore(VaultKvReader reader, String mount) { ... }

    @Override
    public Map<String, Object> secret(String secretName) {
        String path = mount + "/" + secretName;
        Map<String, String> raw = reader.readSecret(path);
        if (raw == null || raw.isEmpty()) throw new SecretNotFoundException(secretName);
        Map<String, Object> result = new HashMap<>();
        raw.forEach((k, v) -> PropertyMapBuilder.put(result, k, v));
        return result;
    }
}
```

### casehub-platform-secrets-vault (Quarkus)

Quarkus CDI wiring using Quarkiverse `quarkus-vault`.

**Dependencies:**
- `casehub-platform-secrets-vault-core`
- `casehub-platform-api`
- `io.quarkiverse.vault:quarkus-vault`

**Classes:**

`QuarkusVaultKvReader` — wraps `VaultKVSecretEngine`:
```java
@ApplicationScoped
class QuarkusVaultKvReader implements VaultKvReader {

    @Inject
    VaultKVSecretEngine kvSecretEngine;

    @Override
    public Map<String, String> readSecret(String path) {
        return kvSecretEngine.readSecret(path);
    }
}
```

`VaultSecretManager` — `@ApplicationScoped`, displaces `@DefaultBean` MockSecretManager:
```java
@ApplicationScoped
public class VaultSecretManager implements SecretManager {

    private final VaultSecretManagerCore delegate;

    @Inject
    public VaultSecretManager(
            QuarkusVaultKvReader reader,
            @ConfigProperty(name = "casehub.secrets.vault.mount", defaultValue = "secret") String mount) {
        this.delegate = new VaultSecretManagerCore(reader, mount);
    }

    @Override
    public Map<String, Object> secret(String secretName) {
        return delegate.secret(secretName);
    }
}
```

### casehub-platform-secrets-vault-spring (Spring Boot)

Spring Boot auto-configuration using Spring Cloud Vault.

**Dependencies:**
- `casehub-platform-secrets-vault-core`
- `casehub-platform-api`
- `org.springframework.cloud:spring-cloud-vault-config`
- `org.springframework.vault:spring-vault-core`

**Classes:**

`SpringVaultKvReader` — wraps `VaultKeyValueOperations`:
```java
class SpringVaultKvReader implements VaultKvReader {

    private final VaultKeyValueOperations kvOperations;

    SpringVaultKvReader(VaultKeyValueOperations kvOperations) {
        this.kvOperations = kvOperations;
    }

    @Override
    public Map<String, String> readSecret(String path) {
        // VaultKvReader receives "mount/secretName" but Spring Cloud Vault's
        // VaultKeyValueOperations is already bound to a mount point, so extract
        // just the secret name. The mount is configured via the auto-configuration
        // when creating the VaultKeyValueOperations bean.
        String secretName = path.contains("/")
                ? path.substring(path.indexOf('/') + 1)
                : path;
        VaultResponse response = kvOperations.get(secretName);
        if (response == null || response.getData() == null) return null;
        Map<String, String> result = new HashMap<>();
        response.getData().forEach((k, v) -> result.put(k, v != null ? v.toString() : null));
        return result;
    }
}
```

**Note:** Spring Cloud Vault's `VaultKeyValueOperations` is already bound to a mount point when created via `VaultKeyValueTemplate`. The auto-configuration creates it with the configured `casehub.secrets.vault.mount` value. The `VaultKvReader` interface receives the full `mount/name` path for uniformity with the Quarkus side, so `SpringVaultKvReader` strips the mount prefix. This design may be refined during implementation if a cleaner separation emerges.

`VaultSecretManagerSpringAutoConfiguration`:
```java
@AutoConfiguration
@ConditionalOnProperty(prefix = "casehub.secrets.vault", name = "enabled", havingValue = "true")
@ConditionalOnClass(VaultKeyValueOperations.class)
public class VaultSecretManagerSpringAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecretManager.class)
    public VaultSecretManagerCore vaultSecretManager(
            VaultKeyValueOperations kvOperations,
            @Value("${casehub.secrets.vault.mount:secret}") String mount) {
        return new VaultSecretManagerCore(new SpringVaultKvReader(kvOperations), mount);
    }
}
```

## Configuration

### Quarkus

```properties
# Vault connection
quarkus.vault.url=https://vault.example.com:8200

# Authentication — pick one:
# AppRole (recommended for production)
quarkus.vault.authentication.app-role.role-id=${VAULT_ROLE_ID}
quarkus.vault.authentication.app-role.secret-id=${VAULT_SECRET_ID}
# Kubernetes (for K8s deployments)
quarkus.vault.authentication.kubernetes.role=casehub-app
# Token (for local dev)
quarkus.vault.authentication.client-token=${VAULT_TOKEN}

# CaseHub mount point
casehub.secrets.vault.mount=secret
```

### Spring

```yaml
spring:
  cloud:
    vault:
      uri: https://vault.example.com:8200
      authentication: APPROLE
      app-role:
        role-id: ${VAULT_ROLE_ID}
        secret-id: ${VAULT_SECRET_ID}

casehub:
  secrets:
    vault:
      enabled: true
      mount: secret
```

Auth methods (AppRole, Kubernetes, Token) are handled entirely by the framework Vault extensions.

## Data Flow

```
JQ: $secret.openai.apiKey
  → SecretManager.secret("openai")
  → VaultSecretManagerCore
    → path = mount + "/" + secretName = "secret/openai"
    → VaultKvReader.readSecret("secret/openai")
      → Quarkus: VaultKVSecretEngine.readSecret("secret/openai")
      → Spring:  VaultKeyValueOperations.get("openai").getData()
    → null/empty → SecretNotFoundException
    → PropertyMapBuilder.put() per entry → nested Map
  → {apiKey: "sk-proj-...", model: {name: "gpt-4o"}}
```

## Error Handling

- **Vault unreachable:** Framework exceptions (Quarkiverse / Spring Cloud Vault) propagate. No wrapping — consumers see infrastructure failure, not a silent empty map.
- **Secret path not found:** `VaultKvReader` returns null/empty → `SecretNotFoundException`.
- **Auth failure:** Framework exception propagates.
- **No caching:** Every `secret()` call hits Vault. Acceptable for now — #882 adds caching.

## Testing

### Core — unit tests

`VaultSecretManagerCoreTest`:
- Mock `VaultKvReader`
- Flat properties: `readSecret` returns `{apiKey: "sk-test"}` → `secret("openai")` returns `{apiKey: "sk-test"}`
- Nested map building: `readSecret` returns `{model.name: "gpt-4o", model.temperature: "0.7"}` → nested map
- Missing secret: `readSecret` returns null → `SecretNotFoundException`
- Empty map: `readSecret` returns `{}` → `SecretNotFoundException`

Extend `SecretManagerContractTest` from `platform-api` to verify the contract.

### Quarkus — integration tests

`VaultSecretManagerTest` (`@QuarkusTest`):
- Testcontainers Vault dev server
- Seed test secrets via Vault CLI in test setup
- Verify resolution through full CDI stack
- Verify `@DefaultBean` displacement: `SecretManager` bean is `VaultSecretManager`, not `MockSecretManager`

### Spring — integration tests

`SpringVaultSecretManagerTest` (`@SpringBootTest`):
- Testcontainers Vault dev server
- Same test scenarios as Quarkus
- Verify `@ConditionalOnMissingBean` behaviour
- Verify `@ConditionalOnProperty` — disabled when `casehub.secrets.vault.enabled=false`

## Out of Scope

- Caching / TTL → #882
- Lease renewal / rotation → #882
- Audit logging → #882
- Non-KV secret engines (Transit, PKI, Database) → different SPI if ever needed
- Vault policies / RBAC documentation → operational concern, not code

## References

- `platform-api/src/main/java/io/casehub/platform/api/expression/SecretManager.java` — SPI definition
- `platform-api/src/main/java/io/casehub/platform/api/expression/SecretNotFoundException.java` — exception
- `expression-core/src/main/java/io/casehub/platform/expression/SecretManagerCore.java` — existing core impl pattern
- `expression-core/src/main/java/io/casehub/platform/expression/PropertyMapBuilder.java` — nested map builder (reused)
- `expression/src/main/java/io/casehub/platform/expression/MockSecretManager.java` — `@DefaultBean` to displace
- `expression-spring/src/main/java/io/casehub/platform/expression/spring/ExpressionSpringAutoConfiguration.java` — Spring parity pattern
- `platform-api/src/test/java/io/casehub/platform/api/expression/SecretManagerContractTest.java` — contract test to extend
- casehubio/platform#882 — caching, rotation, audit (deferred scope)
- casehubio/engine#247 — parent issue introducing SecretManager SPI
