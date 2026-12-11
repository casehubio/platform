# Provider Discovery Brand Metadata

**Issue:** casehubio/platform#1097
**Branch:** issue-1097-provider-discovery-brand

## Problem

`ConnectionEndpointCore.listProviders()` returns `Set<String>` — bare provider IDs. The pages-auth UI needs display names, provider types, and scope information to auto-configure login pages and connection management without hardcoding.

## Solution

Add an `AuthenticationProviderDescriptor` record and `AuthenticationMethodType` enum to `platform-api`. Each `AuthenticationProvider` exposes a `descriptor()` method. `AuthenticationRouter` aggregates these into a `providerDescriptors()` list. `ConnectionEndpointCore.listProviders()` returns `List<AuthenticationProviderDescriptor>` via the router.

## New types in platform-api

```java
// io.casehub.platform.api.authn
public enum AuthenticationMethodType {
    OAUTH, WEBAUTHN, PASSWORD
}

public record AuthenticationProviderDescriptor(
    String providerId,
    String displayName,
    AuthenticationMethodType type,
    Set<String> defaultScopes
) {}
```

Both types are zero-dependency pure Java, consistent with platform-api rules.

## SPI changes

### AuthenticationProvider (platform-api)

Add a default method:

```java
default AuthenticationProviderDescriptor descriptor() {
    return new AuthenticationProviderDescriptor(
        method(), method(), AuthenticationMethodType.OAUTH, Set.of());
}
```

The default assumes OAUTH with no scopes — backward-compatible for any existing implementations outside this repo.

### AuthenticationRouter (platform-api)

Add a default method:

```java
default List<AuthenticationProviderDescriptor> providerDescriptors() {
    return List.of();
}
```

### AuthenticationRouterCore (authn-core)

Override `providerDescriptors()` to iterate the providers map and collect each provider's `descriptor()`.

## Concrete provider overrides

| Provider | providerId | displayName | type | defaultScopes |
|----------|-----------|-------------|------|---------------|
| Google | `google` | `Google` | OAUTH | `openid, email, profile` |
| GitHub | `github` | `GitHub` | OAUTH | `user:email` |
| Apple | `apple` | `Apple` | OAUTH | `openid, email, name` |
| WebAuthn | `webauthn` | `Passkey` | WEBAUTHN | (empty) |

Each concrete provider overrides `descriptor()` to return a descriptor with its display name and default scopes.

## Endpoint change

`ConnectionEndpointCore`:
- Constructor: replace `ScopeRegistry` parameter with `AuthenticationRouter`
- `listProviders()`: return type changes from `Set<String>` to `List<AuthenticationProviderDescriptor>`, delegates to `router.providerDescriptors()`

## Wiring changes

**AuthnBeans (Quarkus):** `connectionEndpointCore()` passes `AuthenticationRouterCore` instead of `ScopeRegistryCore`.

**AuthnSpringAutoConfiguration:** Same change — passes `AuthenticationRouterCore` instead of `ScopeRegistryCore`.

## REST response

Generated from `@PlatformQuery` on the updated `listProviders()`:

```json
[
  {"providerId": "google", "displayName": "Google", "type": "OAUTH",
   "defaultScopes": ["openid", "email", "profile"]},
  {"providerId": "github", "displayName": "GitHub", "type": "OAUTH",
   "defaultScopes": ["user:email"]},
  {"providerId": "webauthn", "displayName": "Passkey", "type": "WEBAUTHN",
   "defaultScopes": []}
]
```

## What doesn't change

- `ScopeRegistry` — untouched; still used by `ServiceConnectionProviderCore` for scope management
- `SocialAuthEndpointCore` — untouched
- `IncrementalConsentHandler` — untouched
- No new modules created

## References

- `platform-api/.../AuthenticationProvider.java` — SPI being enriched
- `platform-api/.../AuthenticationRouter.java` — SPI gaining `providerDescriptors()`
- `platform-api/.../ScopeRegistry.java` — dependency being removed from ConnectionEndpointCore
- `authn-core/.../ConnectionEndpointCore.java` — endpoint being changed
- `authn-core/.../AuthenticationRouterCore.java` — router implementation
- `authn-social-core/.../GoogleAuthenticationProvider.java` — concrete provider
- `authn-social-core/.../GitHubAuthenticationProvider.java` — concrete provider
- `authn-social-core/.../AppleAuthenticationProvider.java` — concrete provider
- `authn/...quarkus/AuthnBeans.java` — Quarkus wiring
- `authn-spring/.../AuthnSpringAutoConfiguration.java` — Spring wiring
