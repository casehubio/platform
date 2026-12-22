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
        //
        // Byte count for outer SEQUENCE content (after tag+length):
        //   version INTEGER 0:         3 bytes  (02 01 00)
        //   AlgorithmIdentifier:       2 bytes  (30 13)
        //     EC OID:                  9 bytes  (06 07 2a 86 48 ce 3d 02 01)
        //     P-256 OID:             10 bytes  (06 08 2a 86 48 ce 3d 03 01 07)
        //   OCTET STRING tag+length:   2 bytes  (04 <len>)
        //   SEC1 DER payload:    der.length bytes
        //   Total: 26 + der.length
        byte[] pkcs8Header = new byte[]{
            0x30, (byte)(der.length + 26),
            0x02, 0x01, 0x00,
            0x30, 0x13,
              0x06, 0x07, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x02, 0x01,
              0x06, 0x08, 0x2a, (byte)0x86, 0x48, (byte)0xce, 0x3d, 0x03, 0x01, 0x07,
            0x04, (byte)der.length
        };
        byte[] pkcs8 = concat(pkcs8Header, der);
        return kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }
    return kf.generatePrivate(new PKCS8EncodedKeySpec(der));
}
```

Operators may supply either Apple's raw `.p8` SEC1 format or a PKCS#8-converted key — both work.

**Algorithm validation:** `JwtClientSecretDescriptor.algorithm` must be `"ES256"` — the only supported algorithm. If a different value is configured, `JwtClientSecret` construction throws `IllegalArgumentException` immediately (fail-fast, not at first use).

**Startup validation:** `JwtClientSecret` construction validates all required fields (after config merge resolution) and throws `IllegalArgumentException` at startup for any missing or invalid value:
- `privateKey` null or blank
- `teamId` null or blank
- `keyId` null or blank
- `audience` null or blank
- `algorithm` not `"ES256"`

This aligns with the platform's fail-fast configuration principle (consistent with endpoint loader behaviour on unresolved vars).

**Factory method:** A static factory centralises strategy construction and config-merge resolution, so the logic is not duplicated between `merge()` and `oAuthTokenManagerCore()`:

```java
public static ClientSecretStrategy buildStrategy(
        JwtClientSecretDescriptor descriptor,
        String clientId,
        String configPrivateKey,
        String configTeamId,
        String configKeyId) {
    if (configPrivateKey == null || configPrivateKey.isBlank()) {
        throw new IllegalArgumentException(
                "privateKey is required when clientSecretStrategy type is 'jwt'");
    }
    String teamId = descriptor.teamId() != null ? descriptor.teamId() : configTeamId;
    String keyId = descriptor.keyId() != null ? descriptor.keyId() : configKeyId;
    long expiry = descriptor.expirySeconds() != null ? descriptor.expirySeconds() : 15552000L;
    // Constructor validates remaining four required fields — throws IllegalArgumentException at startup
    return new JwtClientSecret(clientId, teamId, keyId,
                               loadPrivateKey(configPrivateKey),
                               descriptor.audience(), expiry);
}
```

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

**Wiring in `oAuthTokenManagerCore()`:**

Both `AuthnBeans.oAuthTokenManagerCore()` and `AuthnSpringAutoConfiguration.oAuthTokenManagerCore()` already have access to `config.social()` (which carries `teamId()`, `keyId()`, `privateKey()`) and `List<ProviderDescriptor>` (which carries `clientSecretStrategy()`). They construct `ProviderRefreshConfig` using the shared factory:

```java
for (var descriptor : discoveredProviders) {
    var sc = social.get(descriptor.method());
    if (sc != null && descriptor.tokenEndpoint() != null) {
        ClientSecretStrategy strategy;
        if (descriptor.clientSecretStrategy() != null
                && "jwt".equals(descriptor.clientSecretStrategy().type())) {
            strategy = JwtClientSecret.buildStrategy(
                    descriptor.clientSecretStrategy(),
                    sc.clientId(),
                    sc.privateKey().orElse(null),
                    sc.teamId().orElse(null),
                    sc.keyId().orElse(null));
        } else {
            strategy = new StaticClientSecret(sc.clientSecret());
        }
        refreshConfigs.put(descriptor.method(),
                new HttpTokenRefreshClient.ProviderRefreshConfig(
                        descriptor.tokenEndpoint(), sc.clientId(), strategy));
    }
}
```

For config-only social providers (not from a JSON definition):
- Static secret: `new StaticClientSecret(sc.clientSecret())`
- Apple legacy path with `sc.privateKey()` fallback: `new StaticClientSecret(sc.privateKey().orElse(sc.clientSecret()))` — this path becomes unused once Apple migrates to a JSON definition via #1187

The `ProviderRefreshConfig` canonical constructor requires the strategy to be non-null; it will throw at construction time if null is passed.

### JSON schema

`ProviderDescriptor` gains a `JwtClientSecretDescriptor` record:

```java
public record JwtClientSecretDescriptor(
    String type,           // "jwt" — required
    String algorithm,      // required; must be "ES256" — others throw at construction
    String teamId,         // optional — resolved from AuthnConfig.SocialProvider.teamId() when absent
    String keyId,          // optional — resolved from AuthnConfig.SocialProvider.keyId() when absent
    String audience,       // required — no default; Apple uses "https://appleid.apple.com"
    Long expirySeconds     // optional, default 15552000 (180 days)
) {}
```

`teamId` and `keyId` are optional on the descriptor because they are deployment-specific credentials. JSON provider definitions are classpath resources that define provider shape (endpoints, scopes, identity mapping). Deployment credentials come from external config (`AuthnConfig.SocialProvider` / `AuthnSpringProperties.SocialProvider`). This follows the established pattern: `clientId`, `clientSecret`, and `redirectUri` also come from config, not JSON.

When present in JSON, descriptor values take precedence over config (for self-contained definitions). When absent, `JwtClientSecret.buildStrategy()` resolves them from config. The final resolved values are validated at construction — `teamId`/`keyId` null or blank after resolution throws `IllegalArgumentException`.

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
    "audience": "https://appleid.apple.com"
  }
}
```

`teamId`, `keyId`, and `privateKey` are all deployment-specific and come from external config:

```properties
# Quarkus
casehub.authn.social.apple.team-id=TEAM123
casehub.authn.social.apple.key-id=KEY456
casehub.authn.social.apple.private-key=<PEM>

# Spring
casehub.authn.social.apple.teamId=TEAM123
casehub.authn.social.apple.keyId=KEY456
casehub.authn.social.apple.privateKey=<PEM>
```

### Construction flow

**`OAuthProviderDefinitionLoader.merge()` — extended signature:**

```java
public static ProviderDefinition merge(ProviderDescriptor descriptor,
                                       String clientId, String clientSecret, String redirectUri,
                                       Set<String> configScopes,
                                       String privateKey, String teamId, String keyId)
```

If `descriptor.clientSecretStrategy()` is non-null and type is `"jwt"`:
- Call `JwtClientSecret.buildStrategy(descriptor.clientSecretStrategy(), clientId, privateKey, teamId, keyId)` — this resolves `teamId`/`keyId` from either descriptor or config and validates all required fields
- Pass the strategy to the canonical `ProviderDefinition` constructor

Otherwise:
- Wrap `clientSecret` in `StaticClientSecret` and pass to the canonical constructor

The existing 4-arg and 5-arg `merge()` overloads delegate to the new 8-arg overload with `null` for the JWT-specific fields. Static-secret providers are unaffected.

**Calling code in `AuthnBeans.authenticationProviders()`:**

```java
var sc = config.social().containsKey(descriptor.method())
         ? config.social().get(descriptor.method()) : null;
var configScopes = sc != null ? sc.scopes().orElse(null) : null;
var definition = OAuthProviderDefinitionLoader.merge(descriptor,
        creds.clientId(), creds.clientSecret(), creds.redirectUri(),
        configScopes,
        sc != null ? sc.privateKey().orElse(null) : null,
        sc != null ? sc.teamId().orElse(null) : null,
        sc != null ? sc.keyId().orElse(null) : null);
```

The same pattern applies in `AuthnSpringAutoConfiguration.authenticationProviders()` using the Spring property accessors.

**Event handler call sites:** `AuthnBeans.onProviderConfigChanged()` (Quarkus) and `ProviderConfigChangeListener` (Spring) rebuild all providers when config changes at runtime. Both call `merge()` with the same pattern and require the same JWT-specific parameters from config. The compiler enforces this — the 8-arg signature change is a compile error at all 4 production call sites.

**Validation at construction (inside `JwtClientSecret` constructor):**

All five fields are validated after merge resolution:
- `privateKey` null or blank → `IllegalArgumentException` at startup
- `teamId` null or blank → `IllegalArgumentException` at startup
- `keyId` null or blank → `IllegalArgumentException` at startup
- `audience` null or blank → `IllegalArgumentException` at startup
- `algorithm` not `"ES256"` → `IllegalArgumentException` at startup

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
- **JwtClientSecret validation**: verify `IllegalArgumentException` at construction for missing `privateKey`, missing `teamId`, missing `keyId`, missing `audience`, and unsupported `algorithm`.
- **JwtClientSecret.buildStrategy() config merge**: verify descriptor `teamId`/`keyId` take precedence over config values; verify config values used when descriptor values are absent.
- **StaticClientSecret**: returns input string unchanged.
- **ConfigurableOAuthAuthenticationProviderTest**: test with `JwtClientSecret` strategy, verify token exchange uses generated JWT (not raw `clientSecret`). Use a known test EC key pair.
- **HttpTokenRefreshClientTest**: test refresh with `JwtClientSecret` strategy, verify a fresh JWT is generated per refresh call.
- **OAuthProviderDefinitionLoaderTest**: verify JSON with `clientSecretStrategy` deserializes correctly; verify `discoverAll()` correctly forwards `clientSecretStrategy` in the 17-arg reconstruction; verify `merge()` with JWT descriptor builds correct strategy from combined descriptor+config fields.

## Scope

**In scope:**
- `ClientSecretStrategy` interface + `StaticClientSecret` + `JwtClientSecret`
- `JwtClientSecret.buildStrategy()` factory method (shared by `merge()` and `oAuthTokenManagerCore()`)
- `JwtClientSecretDescriptor` on `ProviderDescriptor` (17-arg reconstruction in `discoverAll()`)
- `ProviderDefinition` replaces `clientSecret` component with `clientSecretStrategy`; `clientSecret()` delegated
- `ProviderDefinition` compact constructors updated to wrap static secret
- `ProviderRefreshConfig` changes from `String clientSecret` to `ClientSecretStrategy`
- `HttpTokenRefreshClient.refresh()` calls `strategy.resolve()`
- `merge()` extended with `privateKey`, `teamId`, `keyId` parameters; existing overloads delegate with nulls
- `AuthnBeans` and Spring auto-config wire the strategy for both initial providers and refresh configs, reading JWT fields from `SocialProvider` config
- DER→P1363 conversion in `JwtClientSecret`
- SEC1 and PKCS#8 PEM format detection and loading
- Startup validation for all five required JWT config fields (after merge resolution)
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
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnBeans.java` — Quarkus provider construction, oAuthTokenManagerCore()
- `authn/src/main/java/io/casehub/platform/authn/quarkus/AuthnConfig.java` — Quarkus config interface (SocialProvider already has teamId/keyId/privateKey)
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringAutoConfiguration.java` — Spring provider construction, oAuthTokenManagerCore()
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringProperties.java` — Spring config properties (SocialProvider already has teamId/keyId/privateKey)
- `platform-api/src/main/java/io/casehub/platform/api/authn/ProviderCredentials.java` — API-layer record (clientId, clientSecret, redirectUri — no privateKey)
- GitHub #1198 — feature issue
- GitHub #1187 — Apple OAuth definition (unblocked by this)
- RFC 7518 §3.4 — ES256 P1363 signature format
- RFC 5915 — SEC1 EC private key format
