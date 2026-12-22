# JWT Client Secret Support in ConfigurableOAuthAuthenticationProvider

## Problem

`ConfigurableOAuthAuthenticationProvider` expects a static client secret string for OAuth token exchange. Apple Sign In requires a short-lived JWT client secret — an ES256-signed token generated from a private key, team ID, and key ID. This blocks moving Apple from a hardcoded provider (`AppleAuthenticationProvider`) to a JSON-driven definition.

## Design

### ClientSecretStrategy

A functional interface in `authn-social-core`:

```java
@FunctionalInterface
public interface ClientSecretStrategy {
    String resolve();
}
```

Two implementations:

**StaticClientSecret** — wraps a string, returns it unchanged. Default for all existing providers.

**JwtClientSecret** — generates a fresh ES256-signed JWT on each call. Constructor takes `clientId`, `teamId`, `keyId`, `PrivateKey` (parsed from PEM at construction), `audience` (default `"https://appleid.apple.com"`), and `expirySeconds` (default 180 days). The JWT structure:

- Header: `{"alg": "ES256", "kid": keyId}`
- Claims: `{"iss": teamId, "sub": clientId, "aud": audience, "iat": now, "exp": now + expirySeconds}`
- Signed with `SHA256withECDSA` using `java.security.Signature` — no external library

### ProviderDefinition changes

`ProviderDefinition` gains a `ClientSecretStrategy clientSecretStrategy` field. Its existing `clientSecret()` accessor (required by `OAuthConfig`) continues returning the raw string for backward compatibility with `AbstractOAuthAuthenticationProvider.verify()`.

### Token exchange wiring

`ConfigurableOAuthAuthenticationProvider.exchangeToken()` replaces the `client_secret` parameter value with `definition.clientSecretStrategy().resolve()` before making the HTTP call. For `StaticClientSecret`, this returns the same string — no behavior change for existing providers.

### JSON schema

`ProviderDescriptor` gains a `JwtClientSecretDescriptor` record:

```java
public record JwtClientSecretDescriptor(
    String type,       // "jwt"
    String algorithm,  // default "ES256"
    String teamId,
    String keyId,
    String audience,       // default "https://appleid.apple.com"
    Long expirySeconds     // default 15552000 (180 days)
) {}
```

Example JSON (future `apple.json`):

```json
{
  "method": "apple",
  "clientSecretStrategy": {
    "type": "jwt",
    "algorithm": "ES256",
    "teamId": "${teamId}",
    "keyId": "${keyId}"
  }
}
```

The `privateKey` comes from external config (Quarkus/Spring properties), not the JSON file.

### Construction flow

`OAuthProviderDefinitionLoader.merge()`: if `ProviderDescriptor.clientSecretStrategy()` is non-null and type is `"jwt"`, build `JwtClientSecret` from descriptor fields plus `privateKey` from external config. Otherwise build `StaticClientSecret` from the existing `clientSecret`.

`AuthnBeans` and `AuthnSpringAutoConfiguration`: same logic at their construction sites. Quarkus config gains `team-id`, `key-id`, `private-key` optional fields on the provider config interface. Spring properties gain corresponding fields on `ProviderProperties`.

### Config layer changes

**AuthnConfig.IdentityProvider** (Quarkus):
- `Optional<String> teamId()`
- `Optional<String> keyId()`
- `Optional<String> privateKey()`

**AuthnSpringProperties.ProviderProperties** (Spring):
- `String teamId`
- `String keyId`
- `String privateKey`

These fields are only used when `clientSecretStrategy` is `"jwt"`. For static providers they remain empty.

## Testing

- **JwtClientSecret**: generate JWT, parse back with `JwtUtils.parsePayload()`, verify claims. Verify signature with the corresponding public key using `java.security.Signature`.
- **StaticClientSecret**: returns input string unchanged.
- **ConfigurableOAuthAuthenticationProviderTest**: test with `JwtClientSecret` strategy, verify token exchange uses generated JWT (not raw `clientSecret`). Use a known test EC key pair.
- **OAuthProviderDefinitionLoaderTest**: verify JSON with `clientSecretStrategy` deserializes correctly.

## Scope

**In scope:**
- `ClientSecretStrategy` interface + `StaticClientSecret` + `JwtClientSecret`
- `JwtClientSecretDescriptor` on `ProviderDescriptor`
- `ProviderDefinition` gains strategy field
- `ConfigurableOAuth.exchangeToken()` uses strategy
- `AuthnConfig`, `AuthnSpringProperties` gain JWT config fields
- `AuthnBeans` and Spring auto-config wire the strategy
- Tests

**Out of scope:**
- `apple.json` definition file (#1187)
- Removing `AppleAuthenticationProvider` (cleanup after #1187)
- Key rotation or key management
- JWT algorithms beyond ES256

## References

- `authn-social-core/src/main/java/io/casehub/platform/authn/social/ConfigurableOAuthAuthenticationProvider.java` — existing token exchange override, ProviderDefinition record
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/AbstractOAuthAuthenticationProvider.java:118-125` — verify() token param construction
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/AppleAuthenticationProvider.java` — current Apple impl with AppleConfig
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/OAuthConfig.java` — OAuthConfig interface (unchanged)
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/JwtUtils.java` — existing JWT payload parser
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/OAuthProviderDefinitionLoader.java` — merge() and ProviderDescriptor
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnBeans.java` — Quarkus provider construction
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnConfig.java` — Quarkus config interface
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringAutoConfiguration.java` — Spring provider construction
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringProperties.java` — Spring config properties
- GitHub #1198 — feature issue
- GitHub #1187 — Apple OAuth definition (unblocked by this)
