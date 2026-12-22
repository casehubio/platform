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

**JwtClientSecret** — generates a fresh ES256-signed JWT on each call. Constructor takes `clientId`, `teamId`, `keyId`, `PrivateKey` (parsed from PEM at construction), `audience` (required — no default; Apple providers use `"https://appleid.apple.com"`), and `expirySeconds` (default 180 days). The JWT structure:

- Header: `{"alg": "ES256", "kid": keyId}`
- Claims: `{"iss": teamId, "sub": clientId, "aud": audience, "iat": now, "exp": now + expirySeconds}`

**Signing:** Each call to `resolve()` creates a fresh `Signature` instance:
```java
Signature sig = Signature.getInstance("SHA256withECDSA");
sig.initSign(privateKey);
sig.update(headerAndPayload.getBytes(StandardCharsets.UTF_8));
byte[] derBytes = sig.sign();
byte[] p1363 = derToP1363(derBytes);
```

`java.security.Signature` is not thread-safe — a shared instance would corrupt under concurrent requests. A fresh instance per call is required.

**DER→P1363 conversion:** RFC 7518 §3.4 mandates P1363 format (raw 64 bytes: r ∥ s, each zero-padded to 32 bytes). `java.security.Signature` with `SHA256withECDSA` produces DER (variable-length ASN.1). The conversion:

```java
static byte[] derToP1363(byte[] der) {
    // DER: 0x30 <total-len> 0x02 <r-len> <r-bytes> 0x02 <s-len> <s-bytes>
    int offset = 2; // skip 0x30 and total length
    int rLen = der[offset + 1] & 0xFF;
    int rOffset = offset + 2;
    int sLen = der[rOffset + rLen + 1] & 0xFF;
    int sOffset = rOffset + rLen + 2;

    byte[] result = new byte[64];
    // r: skip leading zero byte if present (DER sign-padding), right-align in 32 bytes
    int rStart = (rLen == 33) ? 1 : 0;
    int rCopy = rLen - rStart;
    System.arraycopy(der, rOffset + rStart, result, 32 - rCopy, rCopy);
    // s: same
    int sStart = (sLen == 33) ? 1 : 0;
    int sCopy = sLen - sStart;
    System.arraycopy(der, sOffset + sStart, result, 64 - sCopy, sCopy);
    return result;
}
```

No external library required.

**PEM format support:** Apple distributes private keys as `.p8` files in SEC1 format (`-----BEGIN EC PRIVATE KEY-----`). Java's `KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(...))` only handles PKCS#8 format (`-----BEGIN PRIVATE KEY-----`). The implementation detects the PEM header and handles both:

```java
static PrivateKey loadPrivateKey(String pem) {
    byte[] der = Base64.getMimeDecoder().decode(stripPemHeaders(pem));
    KeyFactory kf = KeyFactory.getInstance("EC");
    if (pem.contains("BEGIN EC PRIVATE KEY")) {
        // SEC1 → PKCS#8: prepend known AlgorithmIdentifier for secp256r1 (prime256v1)
        // OID 1.2.840.10045.2.1 (EC) + 1.2.840.10045.3.1.7 (P-256)
        byte[] pkcs8Header = new byte[]{
            0x30, (byte)(der.length + 20),
            0x02, 0x01, 0x00,
            0x30, 0x13,
              0x06, 0x07, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x02, 0x01,
              0x06, 0x08, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x03, 0x01, 0x07,
            0x04, (byte)der.length
        };
        // concatenate pkcs8Header + der and wrap in PKCS8EncodedKeySpec
        byte[] pkcs8 = concat(pkcs8Header, der);
        return kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }
    return kf.generatePrivate(new PKCS8EncodedKeySpec(der));
}
```

Operators may supply either Apple's raw `.p8` SEC1 format or a PKCS#8-converted key — both work.

**Algorithm validation:** `JwtClientSecretDescriptor.algorithm` must be `"ES256"` — the only supported algorithm. If a different value is configured, `JwtClientSecret` construction throws `IllegalArgumentException` immediately (fail-fast, not at first use).

**Startup validation:** If `clientSecretStrategy.type = "jwt"` is configured but `privateKey` is null or blank in external config, construction of `JwtClientSecret` throws `IllegalArgumentException` at startup. This aligns with the platform's fail-fast configuration principle (consistent with endpoint loader behaviour on unresolved vars).

### ProviderDefinition changes

`ProviderDefinition` replaces the `clientSecret` stored component with a `ClientSecretStrategy clientSecretStrategy` component. The existing `clientSecret()` accessor method is explicitly overridden in the record body to delegate to the strategy:

```java
public record ProviderDefinition(
    String method,
    String displayName,
    String clientId,
    ClientSecretStrategy clientSecretStrategy,  // replaces clientSecret String
    String redirectUri,
    String authorizationEndpoint,
    String tokenEndpoint,
    String identityEndpoint,
    Set<String> scopes,
    IdentityMapping identityMapping,
    boolean requireVerifiedEmail,
    String scopeParameterName,
    TokenMapping tokenMapping,
    String category,
    String iconUrl
) implements OAuthConfig {
    @Override
    public String clientSecret() {
        return clientSecretStrategy.resolve();  // transparent to all callers
    }
    ...
}
```

Java record component accessors can be overridden by providing an explicit method with the same name in the record body. This is standard Java language behaviour (JLS 8.10.3).

The two existing compact constructors (11-arg and 12-arg) are updated to accept a `String clientSecret` parameter and wrap it in `StaticClientSecret`:

```java
public ProviderDefinition(String method, String displayName,
                          String clientId, String clientSecret, String redirectUri,
                          ...) {
    this(method, displayName, clientId, new StaticClientSecret(clientSecret), redirectUri, ...);
}
```

All existing call sites that pass a raw `clientSecret` string continue to compile by using these updated compact constructors. The 15-arg canonical constructor call sites (`OAuthProviderDefinitionLoader.merge()`, etc.) pass the constructed strategy directly.

**Effect:** `clientSecret()` now returns the correct value for all callers — `AbstractOAuthAuthenticationProvider.verify()`, `HttpTokenRefreshClient`, `seedProviderConfig`, and any future consumer that reads `clientSecret()` directly. No `exchangeToken()` override is needed in `ConfigurableOAuthAuthenticationProvider`.

### Token exchange wiring

`AbstractOAuthAuthenticationProvider.verify()` already calls `config.clientSecret()` when building token params. With `ProviderDefinition.clientSecret()` delegating to the strategy, no override in `ConfigurableOAuthAuthenticationProvider` is needed. The token exchange is correct by default.

**Token refresh path — fix for `ProviderRefreshConfig`:**

`HttpTokenRefreshClient.ProviderRefreshConfig` changes from holding a `String clientSecret` to holding a `ClientSecretStrategy clientSecretStrategy`:

```java
public record ProviderRefreshConfig(
    String tokenEndpoint,
    String clientId,
    ClientSecretStrategy clientSecretStrategy
) {}
```

`HttpTokenRefreshClient.refresh()` calls `config.clientSecretStrategy().resolve()` for each refresh request (not cached — a new JWT is generated per refresh call for JWT-based providers).

`AuthnBeans.oAuthTokenManagerCore()` and `AuthnSpringAutoConfiguration.oAuthTokenManagerCore()` construct `ProviderRefreshConfig` with:
- For discovered providers with JWT strategy: `definition.clientSecretStrategy()` from the merged `ProviderDefinition`
- For config-only social providers with static secret: `new StaticClientSecret(sc.clientSecret())`
- For Apple (legacy path with `sc.privateKey()` fallback): `new StaticClientSecret(sc.privateKey().orElse(sc.clientSecret()))` — but once Apple migrates to a JSON definition via #1187, this path becomes unused

The `ProviderRefreshConfig` canonical constructor requires the strategy to be non-null; it will throw at construction time if null is passed.

### JSON schema

`ProviderDescriptor` gains a `JwtClientSecretDescriptor` record:

```java
public record JwtClientSecretDescriptor(
    String type,           // "jwt" — required
    String algorithm,      // required; must be "ES256" — others throw at construction
    String teamId,         // required
    String keyId,          // required
    String audience        // required — no default; Apple uses "https://appleid.apple.com"
    Long expirySeconds     // optional, default 15552000 (180 days)
) {}
```

`audience` has no default. All fields except `expirySeconds` are required; missing or blank values throw at `JwtClientSecret` construction.

`ProviderDescriptor` gains the field:
```java
JwtClientSecretDescriptor clientSecretStrategy
```

The existing manual reconstruction in `discoverAll()` for providers whose JSON omits the `method` field must include the new field:

```java
descriptor = new ProviderDescriptor(name, descriptor.displayName(),
        descriptor.authorizationEndpoint(), descriptor.tokenEndpoint(),
        descriptor.identityEndpoint(), descriptor.scopes(),
        descriptor.identity(), descriptor.requireVerifiedEmail(),
        descriptor.scopeParameterName(), descriptor.tokenMapping(),
        descriptor.mock(), descriptor.mockIdentity(),
        descriptor.category(), descriptor.iconUrl(),
        descriptor.grantTypes(), descriptor.clientCredentials(),
        descriptor.clientSecretStrategy());  // 17th arg — must be forwarded
```

Example JSON (future `apple.json`):

```json
{
  "method": "apple",
  "clientSecretStrategy": {
    "type": "jwt",
    "algorithm": "ES256",
    "teamId": "${teamId}",
    "keyId": "${keyId}",
    "audience": "https://appleid.apple.com"
  }
}
```

The `privateKey` comes from external config (Quarkus/Spring properties), not the JSON file.

### Construction flow

`OAuthProviderDefinitionLoader.merge()`: if `ProviderDescriptor.clientSecretStrategy()` is non-null and type is `"jwt"`, build `JwtClientSecret` from descriptor fields plus `privateKey` from external config. Validation at construction:
- `privateKey` null or blank → `IllegalArgumentException` at startup
- `algorithm` not `"ES256"` → `IllegalArgumentException` at startup
- `audience` null or blank → `IllegalArgumentException` at startup

Otherwise build `StaticClientSecret` from the existing `clientSecret` string.

`AuthnBeans` and `AuthnSpringAutoConfiguration`: same logic at their construction sites.

### Config layer changes

**AuthnConfig.SocialProvider** (Quarkus) — the correct interface name is `SocialProvider`, not `IdentityProvider`. The fields `teamId()`, `keyId()`, and `privateKey()` already exist in the current codebase:

```java
interface SocialProvider {
    Optional<String> teamId();
    Optional<String> keyId();
    Optional<String> privateKey();
    // ... existing fields unchanged
}
```

No config interface changes are required. These fields were already present.

**AuthnSpringProperties.SocialProvider** (Spring) — same: `teamId`, `keyId`, `privateKey` already exist as declared fields with getters/setters. No changes required.

## Testing

- **JwtClientSecret**: generate JWT, parse back with `JwtUtils.parsePayload()`, verify claims. Verify signature: convert the P1363 output back to DER before calling `Signature.verify()` (since `java.security.Signature` with `SHA256withECDSA` expects DER format for verification). Use a known test EC key pair.
- **JwtClientSecret thread safety**: invoke `resolve()` concurrently from multiple threads, verify all produced tokens have valid signatures.
- **JwtClientSecret SEC1 PEM**: construct from an Apple-format `.p8` SEC1 PEM, verify no exception and correct JWT output.
- **JwtClientSecret validation**: verify `IllegalArgumentException` at construction for missing `privateKey`, missing `audience`, and unsupported `algorithm`.
- **StaticClientSecret**: returns input string unchanged.
- **ConfigurableOAuthAuthenticationProviderTest**: test with `JwtClientSecret` strategy, verify token exchange uses generated JWT (not raw `clientSecret`). Use a known test EC key pair.
- **HttpTokenRefreshClientTest**: test refresh with `JwtClientSecret` strategy, verify a fresh JWT is generated per refresh call.
- **OAuthProviderDefinitionLoaderTest**: verify JSON with `clientSecretStrategy` deserializes correctly; verify `discoverAll()` correctly forwards `clientSecretStrategy` in the 17-arg reconstruction.

## Scope

**In scope:**
- `ClientSecretStrategy` interface + `StaticClientSecret` + `JwtClientSecret`
- `JwtClientSecretDescriptor` on `ProviderDescriptor` (17-arg reconstruction in `discoverAll()`)
- `ProviderDefinition` replaces `clientSecret` component with `clientSecretStrategy`; `clientSecret()` delegated
- `ProviderDefinition` compact constructors updated to wrap static secret
- `ProviderRefreshConfig` changes from `String clientSecret` to `ClientSecretStrategy`
- `HttpTokenRefreshClient.refresh()` calls `strategy.resolve()`
- `AuthnBeans` and Spring auto-config wire the strategy for both initial providers and refresh configs
- DER→P1363 conversion in `JwtClientSecret`
- SEC1 and PKCS#8 PEM format detection and loading
- Startup validation for missing/invalid JWT config fields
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
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/HttpTokenRefreshClient.java` — ProviderRefreshConfig, refresh() method
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnBeans.java` — Quarkus provider construction
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnConfig.java` — Quarkus config interface (SocialProvider already has teamId/keyId/privateKey)
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringAutoConfiguration.java` — Spring provider construction
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringProperties.java` — Spring config properties (SocialProvider already has teamId/keyId/privateKey)
- GitHub #1198 — feature issue
- GitHub #1187 — Apple OAuth definition (unblocked by this)
- RFC 7518 §3.4 — ES256 P1363 signature format
- RFC 5915 — SEC1 EC private key format
