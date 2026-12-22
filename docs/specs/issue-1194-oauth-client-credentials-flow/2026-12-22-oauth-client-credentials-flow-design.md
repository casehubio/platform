# OAuth Client Credentials Flow — Design Spec

**Issue:** casehubio/platform#1194
**Branch:** issue-1194-oauth-client-credentials-flow
**Date:** 2026-12-22

## Problem

The current OAuth infrastructure only supports the authorization code grant — a user-interactive flow. Some providers (notably Microsoft Graph for Teams) also require the client credentials grant (RFC 6749 S4.4), where the application authenticates directly with client_id + client_secret to get a tenant-level access token without user interaction.

The existing `AbstractOAuthAuthenticationProvider` is tightly coupled to the authorization code flow: challenge-response, redirect, identity extraction, user binding. Client credentials has none of these — it produces application-level tokens, not user-level ones.

## Design Overview

Add a parallel credential path for application tokens. Agents request app tokens through the existing `AgentCredentialResolver.resolve(provider, actorId, tenancyId, "app")` — the `"app"` credential name convention routes to a new `AppCredentialProvider` SPI that acquires and caches tenant-level tokens via the client credentials grant.

### Data Flow

```
Agent
  -> AgentCredentialResolverCore.resolve(provider, actorId, tenancyId, "app")
  -> credentialName == "app"?
     -> AppCredentialProvider.getAppToken(provider, tenancyId)
     -> ClientCredentialsTokenManager (implements AppCredentialProvider)
       -> check in-memory cache for (tenancyId, provider)
       -> if missing or expired (atomic compute):
         -> ProviderConfigStore.get(provider, tenancyId) -> client_id, client_secret, tenantId
         -> ProviderDescriptor.clientCredentials -> token endpoint, scopes
         -> POST token endpoint with grant_type=client_credentials
         -> cache result with expiry buffer + jitter
       -> return ServiceAccessToken
     -> wrap as ResolvedCredential.OAuthCredential
     -> return CredentialResolutionResult.Resolved
```

### Token Ownership

Tenant-level. One application token per provider per CaseHub tenant, shared by all actors in that tenant. Client credentials tokens represent the application's identity, not any user's.

**Limitation:** All agents in a tenant see the same application-level scopes for a given provider. Per-agent application permission differentiation is not supported — if needed in the future, the extension point is agent-level scope filtering on the resolved token, not separate token acquisition.

## Components

### 1. AppCredentialProvider SPI (platform-api)

New SPI in `io.casehub.platform.api.credentials` (not `api.authn` — this is a credential resolution SPI, not an authentication primitive):

```java
public interface AppCredentialProvider {
    Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId);
    List<CredentialAvailability> listAvailable(String tenancyId);
    default void invalidate(String provider, String tenancyId) {}
}
```

- `getAppToken`: Returns a valid application token for the provider in the given tenant. Acquires or refreshes as needed. Throws `OAuthException` on acquisition failure (see §3 error handling).
- `listAvailable`: Returns credential availability entries for all providers that support client credentials in the given tenant.
- `invalidate`: Removes the cached token for the given (provider, tenancyId) pair. Called by the admin layer after credential rotation. Default no-op for the `NoOpAppCredentialProvider`.

### 2. NoOpAppCredentialProvider (platform/)

`@DefaultBean @ApplicationScoped` in `io.casehub.platform.credentials`:

- `getAppToken` returns `Optional.empty()`
- `listAvailable` returns `List.of()`
- `invalidate` is the default no-op

Follows the established `@DefaultBean` displacement pattern. Ensures CDI resolution succeeds in deployments without `authn-social-core`.

### 3. ClientCredentialsTokenManager (authn-social-core)

Implements `AppCredentialProvider`. Lives in `io.casehub.platform.authn.social`.

**Dependencies:**
- `OAuthHttpClient` — reuses the existing HTTP client for token endpoint POST. `JdkOAuthHttpClient` is annotated `@DefaultBean @ApplicationScoped` to become a CDI bean; applications requiring a custom HTTP client displace it with their own `@ApplicationScoped` implementation. This follows the same displacement pattern used by `NoOpAppCredentialProvider`.
- `ProviderConfigStore` — retrieves client_id, client_secret, tenantId
- `List<ProviderDescriptor>` — loaded from `discoverAll()` at startup and injected directly into `ClientCredentialsTokenManager`. These are NOT routed through `ProviderDefinition` — `ProviderDefinition` is an auth code flow class and must not carry client credentials configuration.

**Cache:**
- `ConcurrentHashMap<TenantProviderKey, CompletableFuture<CachedAppToken>>`
- Key: `record TenantProviderKey(String tenancyId, String provider)`
- Value: `record CachedAppToken(String accessToken, Instant expiresAt, Set<String> grantedScopes)`

**Token acquisition:**
- POST to the provider's client credentials token endpoint
- Parameters: `grant_type=client_credentials`, `client_id`, `client_secret`, `scope`
- Uses `OAuthHttpClient.exchangeCode()` (generic form POST)

**Expiry handling:**
- 60-second buffer applied at store time: `expiresAt = Instant.now().plusSeconds(expiresIn).minusSeconds(60)`
- Per-instance jitter on re-acquisition: `expiresAt.minusSeconds(ThreadLocalRandom.current().nextInt(0, 31))`
- The buffer guards against clock drift; the jitter desynchronizes expiry across JVM instances in clustered deployments
- Effective re-acquisition window: 60-90 seconds before actual token expiry

**Thread safety — CompletableFuture sentinel pattern:**
`ConcurrentHashMap.compute()` holds a per-bin lock for the duration of the mapping function. Performing blocking I/O (HTTP POST, 1–5 seconds) inside the callback blocks all keys in the same hash bucket — an anti-pattern the JDK Javadoc explicitly warns against.

The cache stores `CompletableFuture<CachedAppToken>` values. `compute()` runs only the decision logic (microseconds); acquisition runs outside the bin lock:

```java
CompletableFuture<CachedAppToken> future = cache.compute(key, (k, existing) -> {
    if (existing != null && !existing.isDone()) return existing;       // in-flight — coalesce
    if (existing != null && existing.isDone()
            && !existing.isCompletedExceptionally()
            && !existing.join().isExpired()) return existing;          // valid cached entry
    return CompletableFuture.supplyAsync(() -> acquire(key), executor);// new or retry acquisition
});
try {
    return Optional.of(future.join());
} catch (CompletionException e) {
    if (e.getCause() instanceof OAuthException oae) throw oae;        // preserve contract
    throw e;
}
```

This pattern provides:
- **No bin-lock contention:** `compute()` creates or returns a future instantly; the lock is released before any network call
- **Request coalescing:** concurrent callers for the same key share the in-flight future; only one HTTP POST fires
- **TOCTOU prevention:** the check-and-replace is still atomic within `compute()`, but the expensive work happens outside the lock
- **No poisoned entries:** an exceptionally-completed future is detected via `isCompletedExceptionally()` and falls through to the `supplyAsync` path, replacing the failed entry with a fresh acquisition attempt. Without this check, `join()` on a failed future throws inside `compute()`, and per JDK spec `compute()` leaves the mapping unchanged — permanently poisoning the cache entry
- **OAuthException contract preserved:** `future.join()` wraps exceptions in `CompletionException`. `getAppToken()` unwraps `CompletionException` whose cause is `OAuthException` and re-throws the cause directly, preserving the contract documented in §1 ("Throws `OAuthException` on acquisition failure")

The `executor` is a small bounded thread pool (`Executors.newFixedThreadPool(4)`) shared across all acquisitions. Under normal load (non-expired entries), `compute()` returns the completed future immediately with no blocking.

**Re-acquisition (not refresh):**
Client credentials tokens typically have no refresh token. When expired, re-acquire by POSTing the same client_id/secret. This is RFC 6749 S4.4 standard behavior.

**Error handling:**
- Acquisition runs inside `supplyAsync`. When `acquire()` throws `OAuthException`, the future completes exceptionally. `future.join()` wraps the cause in `CompletionException`. `getAppToken()` unwraps it: if the cause is `OAuthException`, re-throw the cause directly; otherwise re-throw the `CompletionException`. This preserves the documented `OAuthException` contract for callers.
- Network error or timeout during acquisition: `OAuthException` propagates out of `getAppToken()`. `AgentCredentialResolverCore` wraps it as `ResolutionFailed`. The exceptionally-completed future is replaced on the next call (via `isCompletedExceptionally()` check).
- 401 Unauthorized: treated as a transient failure (credential may have been rotated). Same propagation path. The caller should invoke `invalidate()` and retry after re-configuring credentials.
- 429 / rate limit: `OAuthException` propagates. No backoff or negative caching is specified in v1. Cross-JVM stampede under failure is accepted as a known limitation; negative caching is deferred to a follow-up issue.
- No distinction between permanent and transient failures in v1 — all acquisition failures surface as `ResolutionFailed` to the caller.

**Cache invalidation on credential rotation:**
`AppCredentialProvider.invalidate(provider, tenancyId)` removes the cache entry for that key. The service layer that calls `ProviderConfigStore.store(provider, tenancyId, credentials)` must also call `appCredentialProvider.invalidate(provider, tenancyId)` immediately after. This prevents the in-memory cache from serving stale tokens after credential rotation. The window between rotation and invalidation is bounded by the in-flight request completing its `compute()` block.

**listAvailable implementation:**
Returns `CredentialAvailability` entries for each provider whose `ProviderDescriptor.clientCredentials()` is non-null and whose credentials are configured in `ProviderConfigStore` for the given tenant. The capability check uses the structural signal (`clientCredentials != null`), not the metadata `grantTypes` field — this avoids a silent misconfiguration where `clientCredentials` is defined but `grantTypes` omits `"client_credentials"`. Each entry carries `credentialType = "client_credentials"`, `name = "app"`, and `isDefault = false`.

### 4. AgentCredentialResolverCore Changes (platform-core)

**Constructor:** Takes `AppCredentialProvider` as a mandatory new fourth parameter alongside existing `ServiceConnectionProvider`, `StaticCredentialStore`, and `Consumer<CredentialResolved>`.

**Breaking change:** This is a compilation break for all existing construction sites:
- `platform/src/.../CredentialResolutionBeans.java` — the **production CDI producer**; must inject `AppCredentialProvider` and pass it as the 4th argument
- `platform-core/src/test/.../AgentCredentialResolverCoreTest.java` — test `setUp()`; must pass `NoOpAppCredentialProvider` or a stub
- `platform-spring/target/generated-sources/.../PlatformAutoConfiguration.java` — **generated** Spring auto-configuration; the Spring generator that produces this class must be updated to include `AppCredentialProvider` in its `resolver()` bean method

The Module Impact table reflects this as a breaking constructor change. No compatibility overload is provided — all callers must be explicit about the credential provider they supply.

**resolve(provider, actorId, tenancyId, credentialName):**
When `credentialName == "app"`:
1. Call `appCredentialProvider.getAppToken(provider, tenancyId)`
2. If present, wrap as `ResolvedCredential.OAuthCredential` and return `Resolved`
3. If `OAuthException` is thrown, return `ResolutionFailed`
4. If `Optional.empty()`, return `NotFound`
5. Skip `ServiceConnectionProvider` and `StaticCredentialStore` entirely

**listAvailable(actorId, tenancyId):**
Merge `appCredentialProvider.listAvailable(tenancyId)` into the result set, keyed by `provider + ":app"`. An agent with both a personal Microsoft OAuth connection and a tenant-level Microsoft app credential sees both: `"microsoft"` (user) and `"microsoft:app"` (app).

### 5. Provider Descriptor Changes (authn-social-core)

**ProviderDescriptor** gains two optional fields:

```java
Set<String> grantTypes              // defaults to Set.of("authorization_code") if null
ClientCredentialsDescriptor clientCredentials  // null if not supported
```

**New record:**

```java
record ClientCredentialsDescriptor(
    String tokenEndpoint,       // may contain ${tenantId} placeholder
    Set<String> defaultScopes
)
```

**Backward compatibility:** Both fields are optional with null defaults. Jackson deserialization with `FAIL_ON_UNKNOWN_PROPERTIES=false` already handles unknown fields. Existing provider JSONs without these fields continue to work unchanged.

**Breaking change in discoverAll():** The `ProviderDescriptor` record gains two new fields (`grantTypes`, `clientCredentials`). The null-method fallback path in `discoverAll()` constructs a `ProviderDescriptor` by passing all fields positionally. Adding two new fields changes the canonical constructor signature — this call **does not compile** until updated. The spec acknowledges this as a compilation break in `authn-social-core`. The null-method fallback must be updated to:

```java
descriptor = new ProviderDescriptor(name, descriptor.displayName(),
        descriptor.authorizationEndpoint(), descriptor.tokenEndpoint(),
        descriptor.identityEndpoint(), descriptor.scopes(),
        descriptor.identity(), descriptor.requireVerifiedEmail(),
        descriptor.scopeParameterName(), descriptor.tokenMapping(),
        descriptor.mock(), descriptor.mockIdentity(),
        descriptor.category(), descriptor.iconUrl(),
        descriptor.grantTypes(), descriptor.clientCredentials());
```

**ProviderDefinition is NOT modified.** `ClientCredentialsTokenManager` receives the descriptors list from `discoverAll()` directly at construction — there is no need to route client credentials metadata through `ProviderDefinition`, which is an auth code flow class. The `merge()` method and `ProviderDefinition` record are unchanged.

**Microsoft provider JSON update:**

```json
{
  "method": "microsoft",
  "displayName": "Microsoft",
  "category": "general",
  "grantTypes": ["authorization_code", "client_credentials"],
  "clientCredentials": {
    "tokenEndpoint": "https://login.microsoftonline.com/${tenantId}/oauth2/v2.0/token",
    "defaultScopes": ["https://graph.microsoft.com/.default"]
  },
  "authorizationEndpoint": "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
  "tokenEndpoint": "https://login.microsoftonline.com/common/oauth2/v2.0/token",
  "identityEndpoint": "https://graph.microsoft.com/v1.0/me",
  "scopes": ["openid", "profile", "email", "offline_access", "User.Read"],
  "identity": {
    "externalId": "id",
    "email": "mail",
    "name": "displayName",
    "nameFallback": "userPrincipalName"
  }
}
```

### 6. ProviderCredentials Extension (platform-api)

`ProviderCredentials` gains an optional `tenantId` field:

```java
public record ProviderCredentials(
    String clientId, String clientSecret, String redirectUri, String tenantId
) {
    public ProviderCredentials(String clientId, String clientSecret, String redirectUri) {
        this(clientId, clientSecret, redirectUri, null);
    }
}
```

Used to resolve `${tenantId}` placeholders in `clientCredentials.tokenEndpoint`. Providers that don't use tenant-specific endpoints ignore this field.

### 7. ProviderConfigStore Tenant-Scoped Overload (platform-api)

```java
default Optional<ProviderCredentials> get(String provider, String tenancyId) {
    return get(provider);  // fallback for single-org deployments
}

default void store(String provider, String tenancyId, ProviderCredentials credentials) {
    store(provider, credentials);  // fallback for single-org deployments
}
```

Both overloads are default methods on `ProviderConfigStore`. `ClientCredentialsTokenManager` calls the tenant-scoped `get` overload. The admin layer calls the tenant-scoped `store` overload for per-tenant credential configuration, then calls `appCredentialProvider.invalidate(provider, tenancyId)` to clear the cache.

**JPA implementation — two-table approach:**

The existing `ProviderConfigEntity` has `provider` as its sole `@Id`. Adding a nullable `tenancy_id` column does not enable composite lookup without restructuring the PK — a destructive migration. Instead, use a separate table for tenant-scoped overrides:

- `authn_provider_config` (existing) — global entries, `provider` PK unchanged
- `authn_provider_config_tenant` (new) — per-tenant overrides, PK `(provider, tenancy_id)`

New `@IdClass` key:
```java
public class ProviderTenantConfigKey implements Serializable {
    String provider;
    String tenancyId;
    // no-arg constructor, equals(), hashCode() — standard JPA @IdClass contract
}
```

New entity:
```java
@Entity @Table(name = "authn_provider_config_tenant")
@IdClass(ProviderTenantConfigKey.class)
public class ProviderTenantConfigEntity {
    @Id @Column(nullable = false, length = 100)
    String provider;

    @Id @Column(name = "tenancy_id", nullable = false, length = 100)
    String tenancyId;

    @Column(name = "client_id", nullable = false, columnDefinition = "TEXT")
    String clientId;

    @Column(name = "client_secret", nullable = false, columnDefinition = "TEXT")
    String clientSecret;

    @Column(name = "redirect_uri", columnDefinition = "TEXT")
    String redirectUri;

    @Column(name = "tenant_id", columnDefinition = "TEXT")
    String tenantId;  // Azure AD tenant ID for ${tenantId} placeholder resolution
}
```

`JpaProviderConfigStore.get(provider, tenancyId)` queries `ProviderTenantConfigEntity` by `(provider, tenancyId)` first, falls back to `em.find(ProviderConfigEntity.class, provider)` for the global entry.

`JpaProviderConfigStore.store(provider, tenancyId, credentials)` merges into `ProviderTenantConfigEntity`.

Flyway migration: V-number to be reserved per PP-20260508-07b9f6 at epic start. The migration lives in `authn-social-jpa/src/main/resources/db/authn-social/migration/` — NOT in `authn-social-jpa-common`, which has no migrations. `authn-social-jpa-common` holds only JPA entity classes and the credential hasher.

**In-memory implementation:** `InMemoryProviderConfigStore` adds a `Map<String, Map<String, ProviderCredentials>>` (outer key: provider, inner key: tenancyId). `get(provider, tenancyId)` checks the per-tenant map first, falls back to the global map.

**NoOpProviderConfigStore:** Inherits the default delegation — no change required.

**Bootstrap — per-tenant admin configuration:**
Operators configure per-tenant credentials by calling `ProviderConfigStore.store(provider, tenancyId, credentials)`. The REST surface for tenant-scoped credential management (a POST endpoint accepting `tenancyId`) is not defined in this spec. This is filed as a follow-up GitHub issue. Deployments in this release configure per-tenant credentials programmatically at startup or via direct database inserts.

### 8. Reserved Name Guard

The `"app"` name is reserved in `OAuthTokenRecord`'s compact constructor, which already validates `actorId`, `tenancyId`, and `provider` as non-null. Adding a name check is consistent with existing validation and is genuinely transitive — any code that creates an `OAuthTokenRecord` with `name = "app"` will fail immediately, before any store call:

```java
public OAuthTokenRecord {
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(tenancyId, "tenancyId");
    Objects.requireNonNull(provider, "provider");
    if ("app".equals(name)) {
        throw new IllegalArgumentException("'app' is reserved for application credentials");
    }
    grantedScopes = grantedScopes != null ? Set.copyOf(grantedScopes) : Set.of();
    if (name == null || name.isBlank()) { name = "default"; }
}
```

The `storeGuarded()` default method approach is **not used**. It is opt-in (callers use `store()` directly), not transitive, and therefore provides no enforcement.

## Module Impact

| Module | Change | Breaking? |
|--------|--------|-----------|
| platform-api | `AppCredentialProvider` SPI in `api.credentials`; `ProviderCredentials` gains `tenantId` with compat constructor; `ProviderConfigStore` gains default `get(provider, tenancyId)` and `store(provider, tenancyId, credentials)`; `OAuthTokenRecord` compact constructor gains `"app"` name guard | No for API additions; compact constructor guard is behavioral (throws on "app" name) |
| platform/ | `NoOpAppCredentialProvider @DefaultBean` in `io.casehub.platform.credentials`; `CredentialResolutionBeans` producer updated to inject and pass `AppCredentialProvider` as 4th arg | **Yes** — `CredentialResolutionBeans.resolver()` compilation break (new constructor param) |
| platform-core | `AgentCredentialResolverCore` takes `AppCredentialProvider` as mandatory 4th constructor parameter, routes `"app"` | **Yes — breaking constructor change**; test `setUp()` and all wiring sites must pass `AppCredentialProvider` |
| authn-social-core | `ClientCredentialsTokenManager` (new class); `ProviderDescriptor` gains `grantTypes` and `clientCredentials` fields; `discoverAll()` null-method fallback updated to 16-arg constructor; `JdkOAuthHttpClient` gains `@DefaultBean @ApplicationScoped` | **Yes — compilation break** in `discoverAll()` null-method fallback |
| authn-social-jpa-common | `ProviderConfigEntity` unchanged; `ProviderTenantConfigEntity` + `ProviderTenantConfigKey` (new entity + IdClass) | No |
| authn-social-jpa | `JpaProviderConfigStore` overrides `get(provider, tenancyId)` and `store(provider, tenancyId, credentials)`; Flyway migration for `authn_provider_config_tenant` table (V-number reserved at epic start per PP-20260508-07b9f6) | No new breaking changes |
| authn-inmem | `InMemoryProviderConfigStore` tenant-scoped overrides; `InMemoryOAuthTokenStore` unaffected (guard is in record constructor) | No — override default method |
| platform-spring | `PlatformAutoConfiguration.resolver()` — generated code; the Spring generator must be updated to include `AppCredentialProvider` as a bean parameter | **Yes** — generated output will not compile until the generator is updated |

## What This Does NOT Change

- `AuthenticationProvider` interface — client credentials is not user authentication
- `AbstractOAuthAuthenticationProvider` — authorization code flow untouched
- `ServiceConnectionProviderCore` — no awareness of client credentials
- `OAuthTokenManagerCore` — user token refresh untouched
- `AuthenticationMethodType` enum — client credentials is not an authentication method type
- `ConfigurableOAuthAuthenticationProvider.ProviderDefinition` — not modified; client credentials metadata does not route through it

## Testing Strategy

- **Unit tests:** `ClientCredentialsTokenManager` — acquisition, caching, expiry, jitter, concurrent access (verify request coalescing — multiple threads for the same key share one future; verify cross-key independence — slow acquisition for key A does not block key B), provider not configured, tenant-scoped config lookup, acquisition failure propagation (CompletionException → OAuthException), `invalidate()` clears cache entry
- **Unit tests:** `AgentCredentialResolverCore` — `"app"` routing to `AppCredentialProvider`, `NoOp` fallback, `listAvailable` merge, `OAuthException` → `ResolutionFailed`
- **Unit tests:** `OAuthTokenRecord` compact constructor — rejects `"app"` name, accepts other names
- **Unit tests:** `ProviderDescriptor` deserialization — with and without `grantTypes`/`clientCredentials` fields
- **Unit tests:** `JpaProviderConfigStore` tenant overrides — per-tenant entry returned first; global entry returned when no tenant entry exists
- **Integration test:** End-to-end resolve with mock token endpoint — configure provider, resolve `"app"`, verify token returned
- **Integration test:** Verify backward compatibility — existing providers without `grantTypes` field continue working
- **Integration test:** Credential rotation — `store()` + `invalidate()` causes next `getAppToken()` to re-acquire

## References

- `platform-api/.../AgentCredentialResolver.java` — existing resolver SPI with credentialName overload
- `platform-core/.../AgentCredentialResolverCore.java` — resolver implementation, routing logic
- `authn-social-core/.../ServiceConnectionProviderCore.java` — connection provider (unchanged)
- `authn-social-core/.../OAuthTokenManagerCore.java` — user token manager (pattern reference)
- `authn-social-core/.../OAuthProviderDefinitionLoader.java` — provider JSON loading
- `authn-social-core/.../microsoft.json` — Microsoft provider descriptor
- `platform-api/.../ProviderCredentials.java` — credentials record
- `platform-api/.../ProviderConfigStore.java` — config store SPI
- `platform-api/.../CredentialAvailability.java` — discovery record
- `platform-api/.../ServiceAccessToken.java` — token record reused for app tokens
- RFC 6749 S4.4 — Client Credentials Grant
- Protocol PP-20260508-07b9f6 — Flyway version range allocation (V-number must be reserved at epic start)
- `decisions.md` — D1-D8 decision log with rationale

SETTLED: AppCredentialProvider in api.credentials, not api.authn (from R1-07)
SETTLED: Compact constructor guard in OAuthTokenRecord; storeGuarded() dropped (from R1-02, R1-16)
SETTLED: CompletableFuture sentinel pattern for cache operations; no blocking I/O inside compute() (from R1-06, R2-01)
SETTLED: ClientCredentialsTokenManager receives List<ProviderDescriptor> directly; ProviderDefinition unchanged (from R1-09)
SETTLED: Two-table JPA approach for per-tenant config; existing PK untouched (from R1-05)
SETTLED: Flyway migration in authn-social-jpa, not authn-social-jpa-common (from R1-13)
SETTLED: JdkOAuthHttpClient annotated @DefaultBean @ApplicationScoped (from R1-08)
SETTLED: AgentCredentialResolverCore constructor break acknowledged; no compat overload (from R1-03)
SETTLED: CredentialResolutionBeans, PlatformAutoConfiguration enumerated as break sites (from R2-02)
SETTLED: JdkOAuthHttpClient annotation attributed to authn-social-core (from R2-03)
SETTLED: NoOpAppCredentialProvider in io.casehub.platform.credentials (from R2-04)
SETTLED: listAvailable uses clientCredentials != null as capability check (from R2-06)
SETTLED: CredentialAvailability.credentialType = "client_credentials" for app tokens (from R2-07)
