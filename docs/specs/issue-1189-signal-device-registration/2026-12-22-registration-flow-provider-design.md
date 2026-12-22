# Provisioning Flow Provider Design

**Issue:** casehubio/platform#1189
**Branch:** issue-1189-signal-device-registration
**Date:** 2026-12-22

## Problem

The platform supports two provider setup patterns: OAuth flows (authorization
endpoint dance) and static credentials (user pastes a token or fills in fields).
Neither fits multi-step device registration flows where the platform generates a
challenge (QR code, verification code), the user completes it on another device,
and the platform receives a callback or polls for completion.

Signal's device-linking flow is the immediate driver, but Matrix device
verification, WhatsApp Business API linking, and future protocol-exchange
connectors share the same pattern.

## Naming

All types in this spec use the `Provisioning` prefix. The existing
`registration-api`, `registration-core`, and `registration-spring` modules own
user account registration (sign-up, email verification, password reset) — an
entirely separate domain. Using `Registration*` here would create genuine
ambiguity for developers working across both domains.

## Design

### Principle

The platform owns the provisioning flow lifecycle — step sequencing, state
tracking, timeout/expiry. Connectors implement a provider SPI that declares what
happens at each step. This follows the existing split: `AuthenticationRouter`
(interface in `platform-api`) + `AuthenticationRouterCore` (implementation in
`authn-core`) + `NoOpAuthenticationRouter` (default in `platform/`).

### Step Model

A sealed interface hierarchy gives exhaustive pattern matching for known step
types with a non-sealed escape hatch for connector-defined extensions:

```java
package io.casehub.platform.api.authn;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public sealed interface ProvisioningStep {

    record DisplayChallenge(String label, String uri, ChallengeFormat format)
            implements ProvisioningStep {}

    record CollectInput(String label, List<CredentialField> fields)
            implements ProvisioningStep {}

    record AwaitResponse(String label, Duration timeout, PollStrategy strategy)
            implements ProvisioningStep {}

    record Complete(Map<String, Object> connectionData)
            implements ProvisioningStep {}

    non-sealed class CustomStep implements ProvisioningStep {
        private final String type;
        private final Map<String, Object> schema;
        private final Map<String, Object> data;

        public CustomStep(String type, Map<String, Object> schema,
                          Map<String, Object> data) {
            this.type = type;
            this.schema = schema;
            this.data = data;
        }

        public String type() { return type; }
        public Map<String, Object> schema() { return schema; }
        public Map<String, Object> data() { return data; }
    }
}
```

**Step types:**

| Type | Purpose | UI renders |
|------|---------|------------|
| `DisplayChallenge` | Show a challenge for the user to complete on another device | QR code, deep link, or verification code depending on `ChallengeFormat` |
| `CollectInput` | Gather user-provided data before proceeding | Form fields (reuses existing `CredentialField`) |
| `AwaitResponse` | Platform waits for external confirmation | Spinner/progress with timeout indicator |
| `Complete` | Terminal step — provisioning succeeded | Confirmation message; triggers connection storage |
| `CustomStep` | Connector-defined step the platform doesn't have a type for | Schema-driven rendering; see CustomStep Rendering Contract below |

**`Complete.connectionData` uses `Map<String, Object>`** (not `Map<String, String>`)
to support binary connection material (curve25519 keys, prekey bundles) without
imposing a base64 encoding convention. The connector owns the type contract for
values it stores; the platform treats the map as opaque.

### CustomStep Rendering Contract

The UI must implement the following minimum contract for `CustomStep`:

1. Render `step.type()` as a human-readable label (e.g., replace underscores
   with spaces, title-case).
2. If the UI does not recognise `step.type()`, display a generic fallback:
   "Additional setup required. Follow the instructions in the connector's
   console." The UI must not block the flow on an unrecognised type.
3. The user can always call `advance()` with empty `stepData` to let the
   provider drive the transition. The UI must expose this action
   (e.g., a "Continue" button) even for unrecognised types.
4. `step.schema()` is optional UI guidance — a JSON Schema hint for rendering
   the step's input form. The UI may ignore it; it must not error if it is null
   or empty.

Connectors that require specific rendering for a step must ship a typed
`ProvisioningStep` subtype, not a `CustomStep`. `CustomStep` exists for
experimental or provider-specific steps that the UI handles generically.

### Supporting Enums

```java
package io.casehub.platform.api.authn;

public enum ChallengeFormat {
    QR_CODE, DEEP_LINK, VERIFICATION_CODE
}
```

```java
package io.casehub.platform.api.authn;

public enum PollStrategy {
    POLL
}
```

`PollStrategy` is an intentional extension point. `CALLBACK` will be added when
casehubio/platform#1203 specifies the callback delivery mechanism. The enum
exists now — rather than being introduced later — so that `AwaitResponse`'s
constructor signature is stable when `CALLBACK` arrives: adding a value to an
existing enum is source-compatible; adding a new field to a record is not.

### ProvisioningFlowException

```java
package io.casehub.platform.api.authn;

public class ProvisioningFlowException extends RuntimeException {
    private final String provider;
    private final String flowId;

    public ProvisioningFlowException(String provider, String flowId, String message) {
        super(message);
        this.provider = provider;
        this.flowId = flowId;
    }

    public ProvisioningFlowException(String provider, String flowId,
                                     String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.flowId = flowId;
    }

    public String provider() { return provider; }
    public String flowId() { return flowId; }
}
```

`ProvisioningFlowException` is an unchecked exception — consistent with
`AuthenticationException extends RuntimeException` and every other exception in
the authn SPI. It does **not** extend `AuthenticationException` because
provisioning is not authentication; forcing `method()` semantics from the
authentication hierarchy onto provisioning would be misleading.

It carries `provider` and `flowId` for logging and debugging. Providers pass the
flowId they received from `advance()`; the orchestrator uses it to clean up flow
state (see §Flow Orchestrator — advance step 4b).

### Provisioning Context

```java
package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Objects;

public record ProvisioningContext(
        String actorId,
        String tenancyId,
        String provider,
        Map<String, Object> hints) {

    public ProvisioningContext {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        Objects.requireNonNull(provider, "provider");
        hints = hints != null ? Map.copyOf(hints) : Map.of();
    }
}
```

`ProvisioningContext` is a separate type from `AuthenticationContext` for two
reasons:

1. Provisioning always has a known, authenticated `actorId`. Authentication is
   the process of discovering who the principal is; provisioning is a
   post-authentication action by a known user. Forcing `ProvisioningContext`
   into `AuthenticationContext` (where `existingPrincipal` is an `Optional`)
   would obscure this invariant.
2. `AuthenticationContext` carries `origin` and `existingPrincipal` — fields
   meaningful in an authentication challenge flow but not in provisioning.
   Carrying them would mislead connector authors.

`hints: Map<String, Object>` is the escape hatch for provider-specific
initialization data (e.g., phone number for SMS-linked registration, country
code, pre-registered device name). It mirrors `AuthenticationContext.hints`.

### Provisioning Flow Provider SPI

```java
package io.casehub.platform.api.authn;

import java.util.Map;
import java.util.Set;

public interface ProvisioningFlowProvider {

    String method();

    ProvisioningStep initiate(String flowId, ProvisioningContext context);

    ProvisioningStep advance(String flowId, Map<String, Object> stepData)
            throws ProvisioningFlowException;

    default AuthenticationProviderDescriptor descriptor() {
        return new AuthenticationProviderDescriptor(
                method(), method(), AuthenticationMethodType.PROVISIONING,
                Set.of());
    }
}
```

**Contract:**

- `initiate(flowId, context)` starts a new provisioning flow and returns the
  first step. The orchestrator generates the flow ID **before** calling
  `initiate()` and passes it in. The provider keys its internal state by this
  flowId from the start.
- `advance()` is called after each step completes (user submitted input, poll
  succeeded). Returns the next step, or `Complete` when provisioning is done.
  Throws `ProvisioningFlowException` on unrecoverable failure (user rejected
  link, external service error). For recoverable failures (QR expired), the
  provider returns a new step (e.g., fresh `DisplayChallenge`) instead of
  throwing.
- `descriptor()` is **authoritative** for provisioning provider discovery
  metadata. Connectors **must** override this method to supply full display
  metadata (displayName, iconUrl, consoleUrl, instructions, category). The
  `ProviderDefinitionLoader` JSON file mechanism is not used for provisioning
  providers — it is an OAuth/legacy provider concern.

### AuthenticationMethodType Change

```java
public enum AuthenticationMethodType {
    OAUTH, WEBAUTHN, PASSWORD, TOKEN, PROVISIONING
}
```

### Flow State Store

`FlowStateStore` is the state-management SPI for in-progress provisioning flows.
It differs from `ChallengeStore` in two critical ways: `load()` is
non-destructive (the record persists until `complete()` is called), and there is
an explicit terminal operation.

```java
package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Optional;
import java.util.Objects;

public interface FlowStateStore {
    void store(FlowRecord record);
    Optional<FlowRecord> load(String flowId);
    void complete(String flowId);
    int purgeExpired(Instant cutoff);
}

public record FlowRecord(
        String flowId,
        String provider,
        String actorId,
        String tenancyId,
        Instant createdAt,
        Instant expiresAt) {

    public FlowRecord {
        Objects.requireNonNull(flowId, "flowId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(tenancyId, "tenancyId");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }
}
```

`FlowStateStore` stores routing information only — provider, actorId, tenancyId,
expiry. Provider-specific state across steps (e.g., Signal's pending link request
data, session nonce, attempt counter) is the **provider's responsibility**.
Providers maintain their own internal state keyed by flowId using their own
storage. This keeps the SPI minimal and avoids prescribing a serialization format
for opaque provider state.

**Expiry purge:** `purgeExpired(Instant cutoff)` removes all flow records with
`expiresAt` before the given cutoff and returns the count of purged records. This
mirrors `JpaChallengeStore.purgeExpired()`. The JPA implementation uses a
`@Scheduled` periodic task. The in-memory implementation can be called from the
same scheduled task or use size-based eviction.

Implementations in `authn-inmem` and a new `flow-jpa` module follow the same
pattern as `InMemoryChallengeStore` and `JpaChallengeStore`.

### Provisioning Connection Store

When a flow reaches `Complete`, the orchestrator stores the connection data
through `ProvisioningConnectionStore` — a dedicated SPI that does not
conflate registration-based connections with OAuth token storage.

```java
package io.casehub.platform.api.authn;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public interface ProvisioningConnectionStore {
    void store(ProvisioningConnectionRecord record);
    Optional<ProvisioningConnectionRecord> load(
            String actorId, String provider, String tenancyId);
    void delete(String actorId, String provider, String tenancyId);
}

public record ProvisioningConnectionRecord(
        String actorId,
        String provider,
        String tenancyId,
        Map<String, Object> connectionData,
        Instant createdAt) {

    public ProvisioningConnectionRecord {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(tenancyId, "tenancyId");
        connectionData = connectionData != null ? Map.copyOf(connectionData) : Map.of();
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
```

`ServiceConnectionProvider` is not used for provisioning connection storage.
Its `grantedScopes`, `missingScopes`, and token-refresh semantics are
OAuth-specific and do not translate to device-linking connections. The question
of whether `ServiceConnectionProvider.listConnections()` should surface
provisioning connections is deferred to casehubio/platform#1204.

### Provisioning Flow Orchestrator

The orchestrator follows the `AuthenticationRouter` / `AuthenticationRouterCore`
pattern: an interface in `platform-api` and a concrete implementation in
`authn-core`.

**Interface** (in `platform-api`):

```java
package io.casehub.platform.api.authn;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ProvisioningFlowOrchestrator {

    FlowResponse initiate(ProvisioningContext context);

    FlowResponse advance(String flowId, String actorId, String tenancyId,
                         Map<String, Object> stepData);

    Set<String> availableMethods();

    List<AuthenticationProviderDescriptor> providerDescriptors();
}
```

**Implementation** (in `authn-core`):

```java
package io.casehub.platform.authn;

public class ProvisioningFlowOrchestratorCore implements ProvisioningFlowOrchestrator {

    private final Map<String, ProvisioningFlowProvider> providers;
    private final FlowStateStore flowStateStore;
    private final ProvisioningConnectionStore connectionStore;

    public ProvisioningFlowOrchestratorCore(
            List<ProvisioningFlowProvider> providers,
            FlowStateStore flowStateStore,
            ProvisioningConnectionStore connectionStore) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        ProvisioningFlowProvider::method, p -> p));
        this.flowStateStore = flowStateStore;
        this.connectionStore = connectionStore;
    }

    @Override
    public FlowResponse initiate(ProvisioningContext context) {
        // 1. Resolve provider by context.provider(); throw ProviderUnavailableException if absent
        // 2. Generate flow ID: UUID.randomUUID().toString()
        //    — cryptographically random (122 bits entropy), no sequential IDs
        // 3. Call provider.initiate(flowId, context)
        //    — provider keys its internal state by flowId from the start
        // 4. Store FlowRecord in flowStateStore
        // 5. Return FlowResponse(flowId, firstStep)
    }

    @Override
    public FlowResponse advance(String flowId, String actorId, String tenancyId,
                                Map<String, Object> stepData) {
        // 1. Load FlowRecord from flowStateStore; throw if absent
        // 2. Validate not expired (FlowRecord.expiresAt vs Instant.now())
        // 3. Verify caller identity:
        //      a. flowRecord.actorId() must equal actorId
        //      b. flowRecord.tenancyId() must equal tenancyId
        //    Throw ProvisioningFlowException on mismatch.
        // 4. Resolve provider by FlowRecord.provider()
        //    a. Call provider.advance(flowId, stepData)
        //    b. If provider throws ProvisioningFlowException:
        //       call flowStateStore.complete(flowId) to clean up, then re-throw
        // 5. If Complete:
        //      a. Store connection via connectionStore.store(...)
        //      b. Call flowStateStore.complete(flowId)
        // 6. Return FlowResponse(flowId, nextStep)
    }

    @Override
    public Set<String> availableMethods() {
        return providers.keySet();
    }

    @Override
    public List<AuthenticationProviderDescriptor> providerDescriptors() {
        return providers.values().stream()
                .map(ProvisioningFlowProvider::descriptor)
                .toList();
    }
}
```

**Flow ID security:** Flow IDs are generated with `UUID.randomUUID()`, which uses
`SecureRandom` internally and provides 122 bits of cryptographic entropy.
Sequential or timestamp-based IDs are forbidden — a guessable flow ID allows an
attacker to call `advance()` on a victim's in-progress flow.

**Tenancy isolation:** `advance()` takes `actorId` and `tenancyId` as explicit
parameters. The orchestrator verifies both against the `FlowRecord` before
delegating to the provider. This provides defence in depth — even if the web
layer correctly scopes requests by tenancy, the orchestrator independently
rejects cross-tenant or cross-actor advance calls. The 122-bit random flow ID
makes guessing hard; the identity check makes a correct guess insufficient.

**Failure cleanup:** When `provider.advance()` throws
`ProvisioningFlowException`, the orchestrator calls
`flowStateStore.complete(flowId)` before re-throwing. This ensures the flow
record is removed and doesn't become a dangling entry. The provider is
responsible for cleaning up its own internal state.

**AwaitResponse.timeout semantics:** `timeout` is advisory information for the
UI — how long to display the spinner or QR code before showing a "try again"
prompt. The orchestrator does not enforce per-step timeouts; it enforces only the
overall flow expiry from `FlowRecord.expiresAt`. Step-level timeout is the
provider's responsibility: when a QR code expires, the Signal provider's
`advance()` detects this (via the Signal service response) and returns a fresh
`DisplayChallenge` rather than throwing. The provider knows when a step has
actually timed out; the orchestrator does not.

`FlowResponse` pairs the flow ID with the current step:

```java
package io.casehub.platform.api.authn;

public record FlowResponse(String flowId, ProvisioningStep currentStep) {}
```

### NoOp Default

```java
package io.casehub.platform.authn;

@DefaultBean
@ApplicationScoped
public class NoOpProvisioningFlowOrchestrator implements ProvisioningFlowOrchestrator {

    @Override
    public FlowResponse initiate(ProvisioningContext context) {
        throw new ProviderUnavailableException(context.provider(),
                "No ProvisioningFlowProvider configured");
    }

    @Override
    public FlowResponse advance(String flowId, String actorId, String tenancyId,
                                Map<String, Object> stepData) {
        throw new ProviderUnavailableException(flowId,
                "No ProvisioningFlowProvider configured");
    }

    @Override
    public Set<String> availableMethods() {
        return Set.of();
    }

    @Override
    public List<AuthenticationProviderDescriptor> providerDescriptors() {
        return List.of();
    }
}
```

This follows the `NoOpAuthenticationRouter` pattern exactly:

- **Interface in `platform-api`:** `ProvisioningFlowOrchestrator` — callers
  inject this, not the implementation.
- **Implementation in `authn-core`:** `ProvisioningFlowOrchestratorCore
  implements ProvisioningFlowOrchestrator` — the real orchestrator with
  providers, state store, and connection store.
- **NoOp in `platform/`:** `NoOpProvisioningFlowOrchestrator implements
  ProvisioningFlowOrchestrator` — `@DefaultBean`, fires when no real
  orchestrator is wired. No constructor coupling to the implementation class.

### Provider Discovery

`ProvisioningFlowOrchestrator.providerDescriptors()` calls
`ProvisioningFlowProvider.descriptor()` on each registered provider. This is the
**single source of truth** for provisioning provider display metadata.

Connectors override `descriptor()` to return full metadata:

```java
@Override
public AuthenticationProviderDescriptor descriptor() {
    return new AuthenticationProviderDescriptor(
            method(), "Signal",
            AuthenticationMethodType.PROVISIONING,
            Set.of(),
            "messaging",
            "/icons/signal.svg",
            "https://signal.org/",
            "Signal",
            "Link this device to your Signal account by scanning the QR code",
            List.of()
    );
}
```

The `ProviderDefinitionLoader` JSON file mechanism (`META-INF/casehub/providers/`)
and `providers.list` are **not used** for provisioning providers. They remain in
place for OAuth/legacy providers consumed by `AuthenticationRouterCore`. Signal
does not need a `signal.json` file.

### UI Integration

`ConnectionEndpointCore.listProviders()` is the UI's provider discovery
endpoint. It currently merges `authenticationRouter.providerDescriptors()` with
`additionalProviders` (from `ProviderDefinitionLoader`). Neither path includes
provisioning providers.

To surface provisioning providers, `ConnectionEndpointCore` takes a
`ProvisioningFlowOrchestrator` as an additional constructor parameter and merges
its `providerDescriptors()` into `listProviders()`:

```java
@PlatformQuery("List all registered authentication providers")
public List<AuthenticationProviderDescriptor> listProviders() {
    var providers = new java.util.ArrayList<>(authenticationRouter.providerDescriptors());
    providers.addAll(additionalProviders);
    providers.addAll(provisioningOrchestrator.providerDescriptors());
    return List.copyOf(providers);
}
```

The CDI wiring in `AuthnBeans` injects `ProvisioningFlowOrchestrator` (the
interface). When no provisioning providers are configured,
`NoOpProvisioningFlowOrchestrator.providerDescriptors()` returns an empty list —
the merge is a no-op.

The `ProvisioningFlowOrchestrator` interface lives in `platform-api`, so
`authn-core` (which contains `ConnectionEndpointCore`) can depend on it without
introducing a circular dependency.

### Contract Test

Every `ProvisioningFlowProvider` implementation must extend
`ProvisioningFlowProviderContractTest` (in `platform-api/src/test/`). The
contract test verifies:

- `advance()` on a flow already in `Complete` state throws
  `ProvisioningFlowException`
- `initiate()` returning `Complete` directly (single-step provisioning) is
  supported
- `advance()` with empty `stepData` for `AwaitResponse` does not advance state
  if external confirmation hasn't arrived
- Flow state from one flow does not bleed into another (session isolation)
- `ProvisioningFlowException` from `advance()` leaves the flow in a terminal
  failure state, not an ambiguous partial state

This follows the same pattern as `AccessControlProviderContractTest` (in
`platform-api/src/test/java/io/casehub/platform/api/acl/`).

### Flow Lifecycle (Signal Example)

1. UI calls `ConnectionEndpointCore.listProviders()` — provisioning orchestrator
   contributes Signal with type `PROVISIONING`
2. User clicks "Connect Signal"
3. UI calls `orchestrator.initiate(context)` with
   `context = new ProvisioningContext(actorId, tenancyId, "signal", Map.of())`
4. Orchestrator generates flow ID, calls `provider.initiate(flowId, context)`.
   Signal provider creates a device link session keyed by flowId, returns
   `DisplayChallenge(label="Scan with Signal", uri="sgnl://linkdevice?...", format=QR_CODE)`
5. Orchestrator stores `FlowRecord`, returns `FlowResponse` with flow ID
6. UI renders QR code from the URI
7. User scans QR code on their phone
8. UI polls `orchestrator.advance(flowId, actorId, tenancyId, Map.of())`
9. Signal provider's internal WebSocket detects link confirmation, returns
   `Complete(connectionData={deviceId=..., registrationId=..., identityKey=...})`
10. Orchestrator stores connection via `connectionStore.store(...)`, calls
    `flowStateStore.complete(flowId)`
11. UI shows success

## Module Changes

| Module | Changes |
|--------|---------|
| `platform-api` | `ProvisioningStep` sealed interface, `ProvisioningFlowProvider` SPI, `ProvisioningFlowOrchestrator` interface, `ProvisioningFlowException`, `ProvisioningContext` record, `ChallengeFormat` enum, `PollStrategy` enum (POLL only), `FlowStateStore` interface, `FlowRecord` record, `ProvisioningConnectionStore` interface, `ProvisioningConnectionRecord` record, `FlowResponse` record, `PROVISIONING` added to `AuthenticationMethodType`, `ProvisioningFlowProviderContractTest` (test scope) |
| `authn-core` | `ProvisioningFlowOrchestratorCore implements ProvisioningFlowOrchestrator`, `ConnectionEndpointCore` updated to take `ProvisioningFlowOrchestrator` and merge descriptors |
| `platform` | `NoOpProvisioningFlowOrchestrator implements ProvisioningFlowOrchestrator` with `@DefaultBean`, `NoOpFlowStateStore`, `NoOpProvisioningConnectionStore` |
| `authn-inmem` | `InMemoryFlowStateStore`, `InMemoryProvisioningConnectionStore` |
| `authn` | `AuthnBeans` updated to wire `ProvisioningFlowOrchestratorCore` and inject into `ConnectionEndpointCore` |
| `authn-spring` | `AuthnSpringAutoConfiguration` updated to wire `ProvisioningFlowOrchestratorCore` and inject into `ConnectionEndpointCore` (parallel Spring Boot wiring) |

## Limitations

- **No retry semantics.** If a step fails (e.g., QR code expires), the
  connector must handle it within `advance()` by returning a new
  `DisplayChallenge`. The orchestrator does not have built-in retry logic.
- **CustomStep breaks exhaustive matching.** Consumers using `switch` on
  `ProvisioningStep` must include a default branch. This is intentional
  pressure to prefer typed steps.
- **Provisioning connections are not visible via ServiceConnectionProvider.**
  `ProvisioningConnectionStore` is a separate SPI. Integration with
  `listConnections()` is deferred to casehubio/platform#1204.
- **CALLBACK strategy not supported.** Only `PollStrategy.POLL` is defined.
  Callback-based flows require the mechanism specified in
  casehubio/platform#1203.

## References

- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationRouter.java` — interface pattern to follow
- `authn-core/src/main/java/io/casehub/platform/authn/AuthenticationRouterCore.java` — implementation pattern to follow
- `platform/src/main/java/io/casehub/platform/authn/NoOpAuthenticationRouter.java` — NoOp default pattern to follow
- `authn-core/src/main/java/io/casehub/platform/authn/ConnectionEndpointCore.java` — UI provider discovery endpoint
- `authn-spring/src/main/java/io/casehub/platform/authn/spring/AuthnSpringAutoConfiguration.java` — Spring Boot parallel wiring
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationMethodType.java` — enum to extend
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationProviderDescriptor.java` — descriptor record
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationException.java` — exception pattern (RuntimeException base)
- `platform-api/src/main/java/io/casehub/platform/api/authn/CredentialField.java` — reused in CollectInput
- `platform-api/src/main/java/io/casehub/platform/api/authn/ChallengeStore.java` — one-shot pattern (not reused here)
- `platform-api/src/test/java/io/casehub/platform/api/acl/AccessControlProviderContractTest.java` — contract test pattern and location
- `challenge-jpa/src/main/java/io/casehub/platform/authn/challenge/jpa/JpaChallengeStore.java` — purgeExpired() pattern
- RFC 8628 — OAuth Device Authorization Grant (polling model)
- Plaid Link — hybrid typed/extensible step model
- JEP 409 — Java sealed classes
