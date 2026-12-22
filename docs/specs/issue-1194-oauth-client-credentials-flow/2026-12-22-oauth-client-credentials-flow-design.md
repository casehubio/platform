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
       -> if missing or expired:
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

New SPI in `io.casehub.platform.api.authn`:

```java
public interface AppCredentialProvider {
    Optional<ServiceAccessToken> getAppToken(String provider, String tenancyId);
    List<CredentialAvailability> listAvailable(String tenancyId);
}
```

- `getAppToken`: Returns a valid application token for the provider in the given tenant. Acquires or refreshes as needed.
- `listAvailable`: Returns credential availability entries for all providers that support client credentials in the given tenant.

### 2. NoOpAppCredentialProvider (platform/)

`@DefaultBean @ApplicationScoped` in `io.casehub.platform.authn`:

- `getAppToken` returns `Optional.empty()`
- `listAvailable` returns `List.of()`

Follows the established `@DefaultBean` displacement pattern. Ensures CDI resolution succeeds in deployments without `authn-social-core`.

### 3. ClientCredentialsTokenManager (authn-social-core)

Implements `AppCredentialProvider`. Lives in `io.casehub.platform.authn.social`.

**Dependencies:**
- `OAuthHttpClient` — reuses the existing HTTP client for token endpoint POST
- `ProviderConfigStore` — retrieves client_id, client_secret, tenantId
- Provider configurations — loaded from `ProviderDescriptor.clientCredentials` at startup

**Cache:**
- `ConcurrentHashMap<TenantProviderKey, CachedAppToken>`
- Key: `record TenantProviderKey(String tenancyId, String provider)`
- Value: `record CachedAppToken(String accessToken, Instant expiresAt, Set<String> grantedScopes)`

**Token acquisition:**
- POST to the provider's client credentials token endpoint
- Parameters: `grant_type=client_credentials`, `client_id`, `client_secret`, `scope`
- Uses `OAuthHttpClient.exchangeCode()` (generic form POST)

**Expiry handling:**
- 60-second buffer applied at store time: `expiresAt = Instant.now().plusSeconds(expiresIn).minusSeconds(60)`
- Per-instance jitter on re-acquisition: `expiresAt.minusSeconds(random(0, 30))`
- The buffer guards against clock drift; the jitter desynchronizes expiry across JVM instances in clustered deployments
- Effective re-acquisition window: 60-90 seconds before actual token expiry

**Thread safety:**
- `computeIfAbsent` for initial acquisition
- `compute` for re-acquisition when expired
- No lock contention under normal load — only on cache miss

**Re-acquisition (not refresh):**
Client credentials tokens typically have no refresh token. When expired, re-acquire by POSTing the same client_id/secret. This is RFC 6749 S4.4 standard behavior.

**listAvailable implementation:**
Returns `CredentialAvailability` entries for each provider that has `client_credentials` in its `grantTypes` and is configured in `ProviderConfigStore` for the given tenant. Each entry carries `name = "app"` and `isDefault = false`.

### 4. AgentCredentialResolverCore Changes (platform-core)

**Constructor:** Takes `AppCredentialProvider` as a mandatory parameter (alongside existing `ServiceConnectionProvider` and `StaticCredentialStore`).

**resolve(provider, actorId, tenancyId, credentialName):**
When `credentialName == "app"`:
1. Call `appCredentialProvider.getAppToken(provider, tenancyId)`
2. If present, wrap as `ResolvedCredential.OAuthCredential` and return `Resolved`
3. If empty, return `NotFound`
4. Skip `ServiceConnectionProvider` and `StaticCredentialStore` entirely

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

**OAuthProviderDefinitionLoader changes:**
- `ProviderDescriptor` record gains `grantTypes` and `clientCredentials` fields
- `merge()` passes them through to `ProviderDefinition`
- `ProviderDefinition` stores them for `ClientCredentialsTokenManager` to read at startup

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
```

`ClientCredentialsTokenManager` calls the tenant-scoped overload so that deployments where different CaseHub tenants map to different Azure AD organizations can store per-tenant `ProviderCredentials`. The global overload remains the fallback for single-org deployments.

**JPA implementation:** Adds an optional `tenancy_id` column to `authn_provider_config` with composite lookup (provider + tenancy_id). Falls back to the global entry when no tenant-specific entry exists.

**In-memory implementation:** Adds a composite key (provider + tenancyId). Checks composite key first, falls back to provider-only key.

**NoOpProviderConfigStore:** Inherits the default delegation — no change required.

### 8. Reserved Name Guard

`OAuthTokenStore` gains a default method guard that wraps `store()`:

```java
default void storeGuarded(OAuthTokenRecord record) {
    if ("app".equals(record.name())) {
        throw new IllegalArgumentException("'app' is reserved for application credentials");
    }
    store(record);
}
```

Alternatively, the guard can be placed directly in `OAuthTokenRecord`'s compact constructor (the record already validates `actorId`, `tenancyId`, and `provider` as non-null). Preferred: validate in the record constructor — this is a data invariant, not a store concern.

This is the single enforcement point. Any REST endpoint that accepts user-submitted connection names is protected transitively.

## Module Impact

| Module | Change | Breaking? |
|--------|--------|-----------|
| platform-api | `AppCredentialProvider` SPI, `ProviderCredentials` gains `tenantId`, `ProviderConfigStore` gains default `get(provider, tenancyId)`, `OAuthTokenStore.store()` name guard | No — new SPI, new field with compat constructor, default method |
| platform/ | `NoOpAppCredentialProvider @DefaultBean` | No — new class |
| platform-core | `AgentCredentialResolverCore` takes `AppCredentialProvider`, routes `"app"` | No — constructor change, internal routing |
| authn-social-core | `ClientCredentialsTokenManager`, `ProviderDescriptor` gains fields, `OAuthProviderDefinitionLoader` changes | No — new class, optional fields |
| authn-social-jpa-common | `ProviderConfigEntity` optional `tenancy_id` column | Flyway migration |
| authn-inmem | `InMemoryProviderConfigStore` tenant-scoped overload, `InMemoryOAuthTokenStore` name guard | No — override default method, guard in store() |

## What This Does NOT Change

- `AuthenticationProvider` interface — client credentials is not user authentication
- `AbstractOAuthAuthenticationProvider` — authorization code flow untouched
- `ServiceConnectionProviderCore` — no awareness of client credentials
- `OAuthTokenManagerCore` — user token refresh untouched
- `AuthenticationMethodType` enum — client credentials is not an authentication method type

## Testing Strategy

- **Unit tests:** `ClientCredentialsTokenManager` — acquisition, caching, expiry, jitter, concurrent access, provider not configured, tenant-scoped config lookup
- **Unit tests:** `AgentCredentialResolverCore` — `"app"` routing to `AppCredentialProvider`, `NoOp` fallback, `listAvailable` merge
- **Unit tests:** `OAuthTokenStore` name guard — rejects `"app"`, accepts other names
- **Unit tests:** `ProviderDescriptor` deserialization — with and without `grantTypes`/`clientCredentials` fields
- **Integration test:** End-to-end resolve with mock token endpoint — configure provider, resolve `"app"`, verify token returned
- **Integration test:** Verify backward compatibility — existing providers without `grantTypes` field continue working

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
- `decisions.md` — D1-D7 decision log with rationale
