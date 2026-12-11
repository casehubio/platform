# Agent Credential Resolution — Design Spec

**Issue:** casehubio/platform#1104
**Date:** 2026-12-11
**Status:** Draft

## Problem

Agents (MCP connectors, automation backends) need credentials to make API calls on a user's behalf. Users store credentials two ways:

- **OAuth** — click "Connect with Google", platform stores and auto-refreshes tokens
- **Static** — paste an API key into the credential vault, platform stores it

Currently there is no unified resolution interface. An agent that needs a GitHub token has no way to ask platform for one — it would have to know about both `ServiceConnectionProvider` (OAuth) and `StaticCredentialStore` (static), understand their different APIs, and handle resolution priority itself.

## Two-Tier Credential Architecture

This completes a two-tier credential architecture alongside `ProviderCredentialFacade` (#966):

| Scope | Stores | Facade | Purpose |
|-------|--------|--------|---------|
| System | LlmCredentialStore + CredentialResolver | ProviderCredentialFacade | Org-wide API keys (e.g., shared OpenAI key) |
| User | ServiceConnectionProvider + StaticCredentialStore | **AgentCredentialResolver** | Per-user credentials (e.g., personal GitHub PAT) |

These are separate authorization intents, not a fallback chain. An agent either resolves user credentials or has permission to use system credentials — never a cascade across scopes.

**Assumption:** First consumers (MCP connectors, casehubio/casehub-mosaic#328) always operate in a user context. System agents (ActorType.SYSTEM) use ProviderCredentialFacade, not this SPI.

## Decisions

| # | Decision | Choice |
|---|----------|--------|
| D1 | Source scope | User-scoped only (OAuth + static). System credentials are a separate authorization scope via ProviderCredentialFacade |
| D2 | SPI and core location | SPI in platform-api. Core POJO in platform-core (structural symmetry with ProviderCredentialFacadeCore) |
| D3 | Audit | CDI event (CredentialResolved) in platform-api. Fallback structured log in platform/. Ledger integration downstream |
| D4 | REST/MCP | @McpDomain("credential-resolution") on Core endpoint class. graphql-generator APT generates endpoints |
| D5 | Resolution priority | OAuth first, then static. OAuth carries richer metadata and signals stronger user intent |
| D6 | Return type | Sealed interface ResolvedCredential with OAuthCredential and StaticCredential permits |
| D7 | Error model | Sealed result type CredentialResolutionResult: Resolved / NotFound / ResolutionFailed |

## SPI — `AgentCredentialResolver`

**Package:** `io.casehub.platform.api.credentials`
**Module:** `platform-api` (zero dependencies)

```java
public interface AgentCredentialResolver {

    /**
     * Resolve the best available credential for the given provider and actor.
     * Checks OAuth tokens first (auto-refreshing if expired), then static credentials.
     */
    CredentialResolutionResult resolve(String provider, String actorId, String tenancyId);

    /**
     * List all providers with available credentials for this actor.
     */
    List<AvailableProvider> listAvailable(String actorId, String tenancyId);
}
```

**Contract:**
- `resolve()` never throws — all failure modes are captured in the sealed result type
- `resolve()` fires a `CredentialResolved` CDI event on `Resolved` outcomes (async, after resolution)
- Thread-safe — `@ApplicationScoped` beans are shared across request threads
- Implementations must not cache resolved credentials — tokens expire and get refreshed

## Return Types

**Package:** `io.casehub.platform.api.credentials`
**Module:** `platform-api` (zero dependencies)

### `ResolvedCredential` — sealed interface

```java
public sealed interface ResolvedCredential {

    String provider();

    String token();

    Instant expiresAt();

    record OAuthCredential(String provider, String token,
                           Instant expiresAt, Set<String> scopes)
            implements ResolvedCredential {}

    record StaticCredential(String provider, String token,
                            CredentialType credentialType, Instant expiresAt)
            implements ResolvedCredential {}
}
```

`OAuthCredential` carries granted scopes from the OAuth connection. `StaticCredential` carries the `CredentialType` enum (API_KEY, BOT_TOKEN, PERSONAL_ACCESS_TOKEN) from the existing `StaticCredentialStore`.

### `CredentialResolutionResult` — sealed result type

```java
public sealed interface CredentialResolutionResult {

    record Resolved(ResolvedCredential credential)
            implements CredentialResolutionResult {}

    record NotFound(String provider)
            implements CredentialResolutionResult {}

    record ResolutionFailed(String provider, String reason)
            implements CredentialResolutionResult {}
}
```

- `Resolved` — credential found and valid
- `NotFound` — no OAuth connection and no static credential for this provider
- `ResolutionFailed` — credential exists but resolution failed (e.g., OAuth token expired and refresh failed, static credential revoked)

### `AvailableProvider`

```java
public record AvailableProvider(String provider, String credentialType,
                                boolean connected) {}
```

### `CredentialResolved` — CDI event

```java
public record CredentialResolved(String actorId, String provider,
                                 String credentialType, String tenancyId,
                                 Instant timestamp) {}
```

Fired after successful resolution. Carries enough data for ledger audit integration downstream. Does not contain the resolved token — only metadata about the access.

## Core POJO — `AgentCredentialResolverCore`

**Package:** `io.casehub.platform.credentials`
**Module:** `platform-core`

```java
public class AgentCredentialResolverCore implements AgentCredentialResolver {

    private final ServiceConnectionProvider connectionProvider;
    private final StaticCredentialStore staticStore;
    private final Consumer<CredentialResolved> auditEventSink;

    public AgentCredentialResolverCore(ServiceConnectionProvider connectionProvider,
                                       StaticCredentialStore staticStore,
                                       Consumer<CredentialResolved> auditEventSink) {
        this.connectionProvider = connectionProvider;
        this.staticStore = staticStore;
        this.auditEventSink = auditEventSink;
    }

    @Override
    public CredentialResolutionResult resolve(String provider, String actorId,
                                              String tenancyId) {
        // 1. Try OAuth first — getAccessToken() throws ServiceConnectionException
        //    when no connection exists (scope info in exception, no status enum).
        //    OAuthTokenManagerCore handles auto-refresh internally.
        try {
            ServiceAccessToken oauthToken =
                    connectionProvider.getAccessToken(actorId, provider, tenancyId);
            var credential = new ResolvedCredential.OAuthCredential(
                    provider, oauthToken.accessToken(),
                    oauthToken.expiresAt(), oauthToken.grantedScopes());
            fireAuditEvent(actorId, provider, "oauth", tenancyId);
            return new CredentialResolutionResult.Resolved(credential);
        } catch (ServiceConnectionException e) {
            // No OAuth connection for this provider — fall through to static.
            // ServiceConnectionException is thrown for both "no connection" and
            // "token refresh failed" — distinguish via getConnection() status check
            // before attempting getAccessToken() if finer-grained error handling
            // is needed in the future.
        }

        // 2. Fall back to static credentials
        Optional<StaticCredentialRecord> staticCred =
                staticStore.find(actorId, provider, tenancyId);
        if (staticCred.isPresent()) {
            StaticCredentialRecord record = staticCred.get();
            if (record.state() == CredentialState.REVOKED) {
                return new CredentialResolutionResult.ResolutionFailed(
                        provider, "Static credential revoked");
            }
            if (record.isExpired()) {
                return new CredentialResolutionResult.ResolutionFailed(
                        provider, "Static credential expired");
            }
            var credential = new ResolvedCredential.StaticCredential(
                    provider, record.credential(),
                    record.type(), record.expiresAt());
            fireAuditEvent(actorId, provider, record.type().name(), tenancyId);
            return new CredentialResolutionResult.Resolved(credential);
        }

        // 3. Neither source has a credential
        return new CredentialResolutionResult.NotFound(provider);
    }

    @Override
    public List<AvailableProvider> listAvailable(String actorId, String tenancyId) {
        var providers = new LinkedHashMap<String, AvailableProvider>();

        // OAuth connections — connected or partial
        for (ServiceConnection conn : connectionProvider.listConnections(actorId, tenancyId)) {
            if (conn.status() != ServiceConnectionStatus.DISCONNECTED) {
                providers.put(conn.provider(),
                    new AvailableProvider(conn.provider(), "oauth", true));
            }
        }

        // Static credentials — add if not already covered by OAuth
        for (StaticCredentialRecord record : staticStore.findAll(actorId, tenancyId)) {
            if (record.state() != CredentialState.REVOKED && !record.isExpired()) {
                providers.putIfAbsent(record.provider(),
                    new AvailableProvider(record.provider(), record.type().name(), false));
            }
        }

        return List.copyOf(providers.values());
    }

    private void fireAuditEvent(String actorId, String provider,
                                 String credentialType, String tenancyId) {
        auditEventSink.accept(new CredentialResolved(
                actorId, provider, credentialType, tenancyId, Instant.now()));
    }
}
```

## MCP/REST Endpoint — `CredentialResolutionEndpointCore`

**Package:** `io.casehub.platform.credentials`
**Module:** `platform-core`

```java
@McpDomain("credential-resolution")
public class CredentialResolutionEndpointCore {

    private final AgentCredentialResolver resolver;

    public CredentialResolutionEndpointCore(AgentCredentialResolver resolver) {
        this.resolver = resolver;
    }

    @PlatformQuery("Resolve the best available credential for a provider")
    public CredentialResolutionResult resolve(
            @PathParam String provider,
            @ContextParam("actorId") String actorId,
            @ContextParam("tenancyId") String tenancyId) {
        return resolver.resolve(provider, actorId, tenancyId);
    }

    @PlatformQuery("List all providers with available credentials")
    public List<AvailableProvider> listAvailable(
            @ContextParam("actorId") String actorId,
            @ContextParam("tenancyId") String tenancyId) {
        return resolver.listAvailable(actorId, tenancyId);
    }
}
```

Generated endpoints:
- `GET /credential-resolution/{provider}` — resolve credential
- `GET /credential-resolution/available` — list available providers
- MCP tool: `credential_resolution_resolve`, `credential_resolution_list_available`

## Quarkus Wiring — `platform/`

```java
@ApplicationScoped
public class CredentialResolutionBeans {

    @Produces
    @ApplicationScoped
    AgentCredentialResolverCore resolver(ServiceConnectionProvider connectionProvider,
                                         StaticCredentialStore staticStore,
                                         Event<CredentialResolved> auditEvent) {
        return new AgentCredentialResolverCore(
                connectionProvider, staticStore, auditEvent::fireAsync);
    }

    @Produces
    @ApplicationScoped
    CredentialResolutionEndpointCore endpoint(AgentCredentialResolver resolver) {
        return new CredentialResolutionEndpointCore(resolver);
    }
}
```

Fallback audit observer:

```java
@ApplicationScoped
public class CredentialAccessLogger {

    private static final Logger LOG = Logger.getLogger(CredentialAccessLogger.class);

    void onCredentialResolved(@ObservesAsync CredentialResolved event) {
        LOG.infof("credential-access actor=%s provider=%s type=%s tenant=%s",
                event.actorId(), event.provider(),
                event.credentialType(), event.tenancyId());
    }
}
```

## Spring Wiring

Generated via `spring-generator` from the Quarkus `@Produces`:
- `@AutoConfiguration` with `@ConditionalOnMissingBean` on `AgentCredentialResolverCore`
- `@EventListener` for `CredentialResolved` structured logging fallback
- REST controller generated by `rest-spring-generator`
- Included in `spring-boot-starter`

## Security Considerations

- **No token in audit events** — `CredentialResolved` carries metadata only (provider, type, actor), never the resolved token
- **Cache-Control: no-store** — generated REST endpoints must set this header to prevent credential caching by HTTP intermediaries
- **Response logging redaction** — platform HTTP logging must not log response bodies from credential-resolution endpoints
- **Rate limiting** — deferred; no platform-wide rate limiting infrastructure yet. When added, credential resolution endpoints should be among the first to get rate limits to prevent credential enumeration

## Test Plan

**Unit tests for `AgentCredentialResolverCore`:**
- OAuth available → Resolved(OAuthCredential) with scopes
- OAuth disconnected, static available → Resolved(StaticCredential)
- OAuth disconnected, no static → NotFound
- OAuth refresh failed → ResolutionFailed with reason
- Static credential revoked → ResolutionFailed
- Static credential expired → ResolutionFailed
- Both OAuth and static exist → OAuth wins (D5 priority)
- Audit event fired on Resolved outcomes only
- Audit event not fired on NotFound or ResolutionFailed
- Null/blank provider → NotFound (defensive)
- listAvailable merges OAuth + static, deduplicates by provider

**Integration tests (Quarkus @QuarkusTest):**
- CDI wiring resolves correctly
- Generated REST endpoint returns correct HTTP status codes
- Generated MCP tool dispatches correctly
- Fallback structured log observer fires

**Spring integration:**
- Auto-configuration composes correctly
- REST controller delegates to core POJO

## Documentation Updates

- **consumer-guide.md** — new section: "Resolving credentials for API calls" with usage examples for both OAuth and static credentials, explaining when to use AgentCredentialResolver vs ProviderCredentialFacade
- **contributor-guide.md** — new section: "Two-tier credential architecture" explaining the system-scoped vs user-scoped split, how to add new credential sources

## Out of Scope

- **Configurable resolution priority** — OAuth always wins over static for v1. Configurable priority per provider is a natural evolution if needed
- **System agent credential resolution** — system agents (ActorType.SYSTEM) use ProviderCredentialFacade, not this SPI
- **Ledger integration** — downstream TDD issue in the ledger repo. Platform fires the CDI event; ledger observes
- **Rate limiting** — no platform-wide infrastructure yet
- **Credential caching** — tokens expire and get refreshed; caching adds correctness risk for minimal latency gain

## CLAUDE.md Updates

After implementation, update the modules table to add the new types to the `platform-api` package structure under `.credentials` and add `AgentCredentialResolverCore` + `CredentialResolutionEndpointCore` to the `platform-core` module description. Add `CredentialResolutionBeans` + `CredentialAccessLogger` to the `platform/` module description.

## References

- `platform-api/io/casehub/platform/api/authn/ServiceConnectionProvider.java` — OAuth token resolution SPI
- `platform-api/io/casehub/platform/api/authn/StaticCredentialStore.java` — static credential lookup SPI
- `platform-api/io/casehub/platform/api/credentials/CredentialResolver.java` — system-level credential resolution (#103)
- `platform-core/io/casehub/platform/credentials/ProviderCredentialFacadeCore.java` — system-scoped credential facade (#966)
- `authn-core/io/casehub/platform/authn/ConnectionEndpointCore.java` — @McpDomain("connections") pattern
- `authn-core/io/casehub/platform/authn/StaticCredentialEndpointCore.java` — @McpDomain("credentials") existing domain
- `specs/issue-103-credential-resolution/2026-06-25-credential-resolution-design.md` — Tier 2 credential resolution spec
- casehubio/platform#1101 — OAuth access token retrieval
- casehubio/platform#1102 — Static credential REST
- casehubio/casehub-mosaic#328 — MCP server connection homepage (first consumer)
- Protocol: store-tenancy-stamping-on-insert — audit records must stamp tenancyId
- Protocol: async-event-tenant-context-propagation — async CDI events must establish tenant context
