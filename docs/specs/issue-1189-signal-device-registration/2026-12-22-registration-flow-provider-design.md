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
happens at each step. This follows the existing split: `AuthenticationProvider`
(SPI) + `AuthenticationRouterCore` (orchestrator).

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

`CALLBACK` is intentionally absent. A callback delivery mechanism (webhook
endpoint, `ProvisioningCallbackHandler` SPI, in-flight flow routing) is tracked
in casehubio/platform#1203 and will be added when a connector that requires it
is specified. `POLL` is the only supported strategy today.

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

    ProvisioningStep initiate(ProvisioningContext context);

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

- `initiate()` starts a new provisioning flow and returns the first step. The
  orchestrator assigns a flow ID and stores it in `FlowStateStore`. The provider
  may also initialise its own internal state keyed by flowId.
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
import java.util.Map;
import java.util.Optional;
import java.util.Objects;

public interface FlowStateStore {
    void store(FlowRecord record);
    Optional<FlowRecord> load(String flowId);
    void complete(String flowId);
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

Implementations in `authn-inmem` and `challenge-jpa` (or a new `flow-jpa`
module) follow the same pattern as `InMemoryChallengeStore` and `JpaChallengeStore`.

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

### Flow Orchestrator

`ProvisioningFlowOrchestrator` in `authn-core` manages the lifecycle:

```java
package io.casehub.platform.authn;

public class ProvisioningFlowOrchestrator {

    private final Map<String, ProvisioningFlowProvider> providers;
    private final FlowStateStore flowStateStore;
    private final ProvisioningConnectionStore connectionStore;

    public ProvisioningFlowOrchestrator(
            List<ProvisioningFlowProvider> providers,
            FlowStateStore flowStateStore,
            ProvisioningConnectionStore connectionStore) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        ProvisioningFlowProvider::method, p -> p));
        this.flowStateStore = flowStateStore;
        this.connectionStore = connectionStore;
    }

    public FlowResponse initiate(ProvisioningContext context) {
        // 1. Resolve provider by context.provider(); throw ProviderUnavailableException if absent
        // 2. Call provider.initiate(context)
        // 3. Generate flow ID: UUID.randomUUID().toString()
        //    — cryptographically random (122 bits entropy), no sequential IDs
        // 4. Store FlowRecord in flowStateStore
        // 5. Return FlowResponse(flowId, firstStep)
    }

    public FlowResponse advance(String flowId, Map<String, Object> stepData) {
        // 1. Load FlowRecord from flowStateStore; throw if absent
        // 2. Validate not expired (FlowRecord.expiresAt vs Instant.now())
        // 3. Resolve provider by FlowRecord.provider()
        // 4. Call provider.advance(flowId, stepData)
        // 5. If Complete:
        //      a. Store connection via connectionStore.store(...)
        //      b. Call flowStateStore.complete(flowId)
        // 6. Return FlowResponse(flowId, nextStep)
    }

    public Set<String> availableMethods() {
        return providers.keySet();
    }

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
package io.casehub.platform.authn;

public record FlowResponse(String flowId, ProvisioningStep currentStep) {}
```

### NoOp Default

```java
package io.casehub.platform.authn;

@DefaultBean
@ApplicationScoped
public class NoOpProvisioningFlowOrchestrator extends ProvisioningFlowOrchestrator {

    public NoOpProvisioningFlowOrchestrator() {
        super(List.of(), NoOpFlowStateStore.INSTANCE, NoOpProvisioningConnectionStore.INSTANCE);
    }

    @Override
    public FlowResponse initiate(ProvisioningContext context) {
        throw new ProviderUnavailableException(context.provider(),
                "No ProvisioningFlowProvider configured");
    }

    @Override
    public FlowResponse advance(String flowId, Map<String, Object> stepData) {
        throw new ProviderUnavailableException(flowId,
                "No ProvisioningFlowProvider configured");
    }
}
```

This follows the `NoOpAuthenticationRouter` pattern exactly: the NoOp is the
**whole boundary layer** (`@DefaultBean` on the orchestrator), not a provider
entry in a keyed map. When no real providers are wired, `NoOpProvisioningFlowOrchestrator`
fires for all calls and delivers a clear error message. A `NoOpProvisioningFlowProvider`
implementation is not useful because the orchestrator keyed map would never route
to it via a real provider name.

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

### Contract Test

Every `ProvisioningFlowProvider` implementation must extend
`ProvisioningFlowProviderContractTest` (in the `testing` module). The contract
test verifies:

- `advance()` on a flow already in `Complete` state throws
  `ProvisioningFlowException`
- `initiate()` returning `Complete` directly (single-step provisioning) is
  supported
- `advance()` with empty `stepData` for `AwaitResponse` does not advance state
  if external confirmation hasn't arrived
- Flow state from one flow does not bleed into another (session isolation)
- `ProvisioningFlowException` from `advance()` leaves the flow in a terminal
  failure state, not an ambiguous partial state

This follows the same pattern as `AccessControlProviderContractTest`.

### Flow Lifecycle (Signal Example)

1. UI calls `providerDescriptors()` and renders Signal with type `PROVISIONING`
2. User clicks "Connect Signal"
3. UI calls `orchestrator.initiate(context)` with
   `context = new ProvisioningContext(actorId, tenancyId, "signal", Map.of())`
4. Signal provider generates a device link URI, returns
   `DisplayChallenge(label="Scan with Signal", uri="sgnl://linkdevice?...", format=QR_CODE)`
5. Orchestrator stores `FlowRecord`, returns `FlowResponse` with flow ID
6. UI renders QR code from the URI
7. User scans QR code on their phone
8. UI polls `orchestrator.advance(flowId, Map.of())`
9. Signal provider's internal WebSocket detects link confirmation, returns
   `Complete(connectionData={deviceId=..., registrationId=..., identityKey=...})`
10. Orchestrator stores connection via `connectionStore.store(...)`, calls
    `flowStateStore.complete(flowId)`
11. UI shows success

## Module Changes

| Module | Changes |
|--------|---------|
| `platform-api` | `ProvisioningStep` sealed interface, `ProvisioningFlowProvider` SPI, `ProvisioningFlowException`, `ProvisioningContext` record, `ChallengeFormat` enum, `PollStrategy` enum (POLL only), `FlowStateStore` interface, `FlowRecord` record, `ProvisioningConnectionStore` interface, `ProvisioningConnectionRecord` record, `PROVISIONING` added to `AuthenticationMethodType` |
| `authn-core` | `ProvisioningFlowOrchestrator`, `FlowResponse` record |
| `platform` | `NoOpProvisioningFlowOrchestrator` with `@DefaultBean`, `NoOpFlowStateStore`, `NoOpProvisioningConnectionStore` |
| `authn-inmem` | `InMemoryFlowStateStore`, `InMemoryProvisioningConnectionStore` |
| `testing` | `ProvisioningFlowProviderContractTest` (abstract) |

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

- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationProvider.java` — existing SPI pattern
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationMethodType.java` — enum to extend
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationProviderDescriptor.java` — descriptor record
- `platform-api/src/main/java/io/casehub/platform/api/authn/CredentialField.java` — reused in CollectInput
- `platform-api/src/main/java/io/casehub/platform/api/authn/ChallengeStore.java` — one-shot pattern (not reused here)
- `authn-core/src/main/java/io/casehub/platform/authn/AuthenticationRouterCore.java` — orchestrator pattern
- `platform-api/src/test/java/io/casehub/platform/api/acl/AccessControlProviderContractTest.java` — contract test pattern
- `platform/src/main/java/io/casehub/platform/authn/NoOpAuthenticationRouter.java` — NoOp default pattern
- RFC 8628 — OAuth Device Authorization Grant (polling model)
- Plaid Link — hybrid typed/extensible step model
- JEP 409 — Java sealed classes
