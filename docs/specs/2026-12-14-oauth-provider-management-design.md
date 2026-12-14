# OAuth Provider Management — Design Spec

**Epic:** #1162
**Issues:** #1161 (Slack v2 fix), #1159 (ProviderConfigStore SPI), #1160 (Mock OAuth provider)
**Branch:** `issue-1162-oauth-provider-mgmt`

## Overview

Production-ready OAuth provider management for the CaseHub platform. Currently provider credentials are static config properties, Slack v2 has platform-level quirks, and there's no dev-time mock. This epic brings provider configuration to the same SPI level as token/session storage.

Three changes, ordered by dependency:
1. **Slack v2 fix** — generic provider-definition fields replace hardcoded assumptions
2. **ProviderConfigStore SPI** — pluggable credential storage with runtime mutability
3. **Mock OAuth provider** — auto-completing flow for dev/CI

## Part 1: Slack v2 OAuth Fix (#1161)

### Problem

`AbstractOAuthAuthenticationProvider.buildAuthorizationUrl()` hardcodes `"scope"` as the query parameter name. Slack v2 requires identity scopes in `user_scope`, not `scope`. Additionally, `JdkOAuthHttpClient.exchangeCode()` reads `access_token` at the response root, but Slack v2 nests user tokens inside `authed_user.access_token`.

### Solution

Add two generic fields to provider definitions rather than creating a Slack-specific provider class.

#### `scopeParameterName`

New field on `OAuthConfig` and `ProviderDefinition`, defaulting to `"scope"`. Providers that use a non-standard parameter name set it in their JSON definition. `buildAuthorizationUrl()` uses this field instead of the hardcoded string.

**`OAuthConfig` change:**
```java
default String scopeParameterName() {
    return "scope";
}
```

**`ProviderDefinition` change:**
Add `String scopeParameterName` to the record, defaulting to `"scope"` in the loader merge.

**`AbstractOAuthAuthenticationProvider.buildAuthorizationUrl()` change:**
```java
// before
params.put("scope", String.join(" ", scopes));
// after
params.put(config.scopeParameterName(), String.join(" ", scopes));
```

#### `tokenMapping`

New optional field on provider definitions for extracting tokens from non-standard response shapes. A record with path expressions (dot-separated, like `identityMapping`):

```java
public record TokenMapping(
    String accessToken,    // default: "access_token"
    String refreshToken,   // default: "refresh_token"
    String idToken,        // default: "id_token"
    String expiresIn,      // default: "expires_in"
    String tokenType,      // default: "token_type"
    String scope           // default: "scope"
) {}
```

`OAuthHttpClient` gains a new method `exchangeCodeRaw()` returning `Map<String, Object>` (the raw JSON), with a default implementation delegating to the existing `exchangeCode()`. `ConfigurableOAuthAuthenticationProvider` overrides `verify()`: when `tokenMapping` is non-null, it calls `exchangeCodeRaw()` and resolves token fields via path expressions (reusing the same `resolveField`/`resolveRaw` logic already used for identity mapping). When `tokenMapping` is null, the existing `exchangeCode()` path applies unchanged.

#### `slack.json` changes

```json
{
  "method": "slack",
  "displayName": "Slack",
  "authorizationEndpoint": "https://slack.com/oauth/v2/authorize",
  "tokenEndpoint": "https://slack.com/api/oauth.v2.access",
  "identityEndpoint": "https://slack.com/api/users.identity",
  "scopeParameterName": "user_scope",
  "scopes": ["identity.basic", "identity.email"],
  "tokenMapping": {
    "accessToken": "authed_user.access_token"
  },
  "identity": {
    "externalId": "user.id",
    "email": "user.email",
    "name": "user.name"
  }
}
```

#### Files touched

| File | Change |
|------|--------|
| `OAuthConfig` | Add `scopeParameterName()` default method |
| `ProviderDefinition` | Add `scopeParameterName`, `tokenMapping` fields |
| `ProviderDescriptor` | Add `scopeParameterName`, `tokenMapping` fields |
| `OAuthProviderDefinitionLoader` | Parse new fields, merge with defaults |
| `AbstractOAuthAuthenticationProvider` | Use `scopeParameterName` in `buildAuthorizationUrl()` |
| `OAuthHttpClient` | Add `exchangeCodeRaw()` default method returning raw JSON |
| `JdkOAuthHttpClient` | Implement `exchangeCodeRaw()` |
| `ConfigurableOAuthAuthenticationProvider` | Override `verify()` for `tokenMapping`-based extraction |
| `slack.json` | Add `scopeParameterName` and `tokenMapping` |

## Part 2: ProviderConfigStore SPI (#1159)

### Problem

OAuth provider credentials (clientId, clientSecret, redirectUri) live in `AuthnConfig.social()` — Quarkus `@ConfigMapping` properties that are static at startup. No runtime configuration, no admin API, no way to add/remove providers without a restart.

### Solution

A `ProviderConfigStore` SPI in `platform-api` with pluggable storage backends. Config seeds the store on startup; the store is the single source of truth at runtime.

### SPI (`platform-api`)

```java
package io.casehub.platform.api.authn;

public interface ProviderConfigStore {
    Optional<ProviderCredentials> get(String provider);
    void store(String provider, ProviderCredentials credentials);
    void remove(String provider);
    Map<String, ProviderCredentials> all();
    boolean isConfigured(String provider);
}
```

```java
package io.casehub.platform.api.authn;

public record ProviderCredentials(
    String clientId,
    String clientSecret,
    String redirectUri
) {}
```

### `@DefaultBean` implementation

`NoOpProviderConfigStore` in `platform` — returns empty for all reads, following the established `@DefaultBean` pattern for SPIs in this repo.

### Implementations

| Module | Class | Use | Notes |
|--------|-------|-----|-------|
| `authn-inmem` | `InMemoryProviderConfigStore` | Tests | `ConcurrentHashMap`-backed |
| `authn-inmem` | `FileProviderConfigStore` | Dev, examples | `~/.casehub/oauth-providers.json` |
| `authn-social-jpa` | `JdbcProviderConfigStore` | Production | DB table |

### Config seeding

On startup, `AuthnBeans` reads `AuthnConfig.social()` entries and calls `ProviderConfigStore.store()` for each provider whose key is not already present in the store. This is a "seed if absent" operation — existing store entries are never overwritten by config.

### Dynamic auth chain rebuild

When the admin API mutates the store (add/remove/update a provider's credentials), it triggers a rebuild:

1. Admin endpoint calls `ProviderConfigStore.store()` or `remove()`
2. Admin endpoint fires a CDI event (e.g., `ProviderConfigChangedEvent`)
3. `AuthnBeans` (or a dedicated observer) rebuilds the `List<AuthenticationProvider>` from discovered definitions + current store contents
4. The `AuthenticationRouterCore` reference is swapped atomically (new instance replaces old)

The `AuthenticationRouterCore` itself remains immutable — it takes a provider list at construction and doesn't change. The swap happens at the bean level.

### `AuthnBeans` changes

The `authenticationProviders()` producer method currently reads `AuthnConfig.social()` directly. It changes to:

1. Read discovered provider definitions (unchanged — classpath scan)
2. Read credentials from `ProviderConfigStore.all()` instead of `AuthnConfig.social()`
3. For each discovered provider with credentials in the store, create the appropriate `AuthenticationProvider`
4. Provider-specific classes (Google, Apple) are still instantiated based on the provider method name

The seeding logic runs in a `@PostConstruct` or startup observer, before the first provider list is built.

### Files touched

| File | Change |
|------|--------|
| `platform-api` | New `ProviderConfigStore`, `ProviderCredentials` |
| `platform` | New `NoOpProviderConfigStore` `@DefaultBean` |
| `authn-inmem` | New `InMemoryProviderConfigStore`, `FileProviderConfigStore` |
| `authn-social-jpa` | New `JdbcProviderConfigStore` |
| `AuthnBeans` | Inject `ProviderConfigStore`, seed from config, rebuild on change |
| `AuthnConfig` | Unchanged — still the config-time bootstrap source |

## Part 3: Mock OAuth Provider (#1160)

### Problem

No way to test/develop OAuth flows without registering real apps with Google/Slack/GitHub/Discord and providing real credentials.

### Solution

A `MockOAuthAuthenticationProvider` that completes the OAuth flow locally by short-circuiting the authorization redirect.

### How it works

1. Provider definition JSON has `"mock": true` marker
2. `initiate()` returns a callback URL with a fake code pre-embedded: `{redirectUri}?code=mock-{uuid}&state={state}`
3. `verify()` accepts any `mock-*` code and returns a mock identity from the definition
4. No real HTTP calls, no real tokens
5. Token store receives a mock token record so downstream code (connection status, service connections) works unchanged

### Mock identity in definition

```json
{
  "method": "mock-slack",
  "displayName": "Slack (Mock)",
  "mock": true,
  "mockIdentity": {
    "externalId": "mock-user-1",
    "email": "dev@localhost",
    "name": "Dev User",
    "emailVerified": true
  },
  "scopes": ["identity.basic", "identity.email"]
}
```

### Module location

`authn-inmem` — alongside in-memory stores. On classpath only in dev/test. Mock providers do not need credentials in the `ProviderConfigStore` — they're ready out of the box.

### Implementation

`MockOAuthAuthenticationProvider` implements `AuthenticationProvider` directly — it doesn't use `OAuthHttpClient`, real endpoints, or any of the OAuth HTTP machinery, so extending `AbstractOAuthAuthenticationProvider` would pull in unused dependencies and dead code paths.

### Files touched

| File | Change |
|------|--------|
| `authn-inmem` | New `MockOAuthAuthenticationProvider` |
| `OAuthProviderDefinitionLoader` | Detect `"mock": true` and route to mock provider |
| `AuthnBeans` | Create mock providers for definitions with `mock` flag |
| `ProviderDescriptor` | Add `mock` and `mockIdentity` fields |

## Implementation Order

1. **#1161 — Slack v2 fix** (smallest scope, unblocks clean provider definitions)
2. **#1159 — ProviderConfigStore SPI** (foundation for runtime management)
3. **#1160 — Mock provider** (additive, builds on the SPI)

## References

- `AbstractOAuthAuthenticationProvider.java` — current OAuth base class
- `ConfigurableOAuthAuthenticationProvider.java` — JSON-driven provider, `ProviderDefinition` record
- `OAuthProviderDefinitionLoader.java` — classpath discovery of provider definitions
- `AuthnBeans.java` — CDI wiring, provider list construction
- `AuthnConfig.java` — current static config interface
- `JdkOAuthHttpClient.java` — HTTP client for token exchange
- `slack.json` — current Slack provider definition
- `OAuthConfig.java` — provider config interface (clientId, clientSecret, redirectUri, scopes)
- casehub-pages#815 — end-to-end Slack OAuth verification with working workarounds
