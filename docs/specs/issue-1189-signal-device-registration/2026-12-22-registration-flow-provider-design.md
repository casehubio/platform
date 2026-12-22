# Registration Flow Provider Design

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

## Design

### Principle

The platform owns the registration flow lifecycle — step sequencing, state
tracking, timeout/expiry, polling. Connectors implement a provider SPI that
declares what happens at each step. This follows the existing split:
`AuthenticationProvider` (SPI) + `AuthenticationRouterCore` (orchestrator).

### Step Model

A sealed interface hierarchy gives exhaustive pattern matching for known step
types with a non-sealed escape hatch for connector-defined extensions:

```java
package io.casehub.platform.api.authn;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public sealed interface RegistrationStep {

    record DisplayChallenge(String label, String uri, ChallengeFormat format)
            implements RegistrationStep {}

    record CollectInput(String label, List<CredentialField> fields)
            implements RegistrationStep {}

    record AwaitResponse(String label, Duration timeout, PollStrategy strategy)
            implements RegistrationStep {}

    record Complete(Map<String, String> connectionData)
            implements RegistrationStep {}

    non-sealed class CustomStep implements RegistrationStep {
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
| `Complete` | Terminal step — registration succeeded | Confirmation message; triggers connection storage |
| `CustomStep` | Connector-defined step the platform doesn't have a type for | Schema-driven rendering; graceful degradation |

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
    POLL, CALLBACK
}
```

### Registration Flow Provider SPI

```java
package io.casehub.platform.api.authn;

import java.util.Map;

public interface RegistrationFlowProvider {

    String method();

    RegistrationStep initiate(RegistrationContext context);

    RegistrationStep advance(String flowId, Map<String, Object> stepData)
            throws RegistrationFlowException;

    default AuthenticationProviderDescriptor descriptor() {
        return new AuthenticationProviderDescriptor(
                method(), method(), AuthenticationMethodType.REGISTRATION,
                java.util.Set.of());
    }
}
```

**Contract:**

- `initiate()` starts a new registration flow and returns the first step.
  The orchestrator assigns a flow ID and stores the state.
- `advance()` is called after each step completes (user submitted input,
  poll succeeded, callback received). Returns the next step, or `Complete`
  when registration is done. Throws `RegistrationFlowException` on
  unrecoverable failure (user rejected link, external service error).
  For recoverable failures (QR expired), the provider returns a new step
  (e.g., fresh `DisplayChallenge`) instead of throwing.
- `descriptor()` returns provider metadata for discovery. Defaults to
  `REGISTRATION` type.

### Registration Context

```java
package io.casehub.platform.api.authn;

public record RegistrationContext(
        String actorId,
        String tenancyId,
        String provider) {}
```

### AuthenticationMethodType Change

```java
public enum AuthenticationMethodType {
    OAUTH, WEBAUTHN, PASSWORD, TOKEN, REGISTRATION
}
```

### Provider Discovery

Registration providers use the existing `ProviderDefinitionLoader` mechanism.
A provider JSON file at `META-INF/casehub/providers/signal.json`:

```json
{
  "method": "signal",
  "displayName": "Signal",
  "type": "registration",
  "category": "messaging",
  "iconUrl": "/icons/signal.svg",
  "consoleUrl": "https://signal.org/",
  "consoleLabel": "Signal",
  "instructions": "Link this device to your Signal account by scanning the QR code"
}
```

Listed in `META-INF/casehub/providers.list`:

```
signal
```

The `ProviderDefinitionLoader` already handles arbitrary `type` strings. The
mapping from JSON `type` to `AuthenticationMethodType.REGISTRATION` happens
in `AuthenticationRouterCore` (or the new orchestrator) when building
`AuthenticationProviderDescriptor` records.

### Flow Orchestrator

`RegistrationFlowOrchestrator` in `authn-core` manages the lifecycle:

```java
package io.casehub.platform.authn;

public class RegistrationFlowOrchestrator {

    private final Map<String, RegistrationFlowProvider> providers;
    private final ChallengeStore challengeStore;

    public RegistrationFlowOrchestrator(
            List<RegistrationFlowProvider> providers,
            ChallengeStore challengeStore) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        RegistrationFlowProvider::method, p -> p));
        this.challengeStore = challengeStore;
    }

    public FlowResponse initiate(RegistrationContext context) {
        // 1. Resolve provider by context.provider()
        // 2. Call provider.initiate(context)
        // 3. Generate flow ID, store state in ChallengeStore
        // 4. Return FlowResponse with flow ID + first step
    }

    public FlowResponse advance(String flowId, Map<String, Object> stepData) {
        // 1. Load flow state from ChallengeStore
        // 2. Validate not expired
        // 3. Call provider.advance(flowId, stepData)
        // 4. If Complete: store connection via ServiceConnectionProvider
        // 5. Update or consume challenge record
        // 6. Return FlowResponse with next step (or completion)
    }

    public Set<String> availableMethods() {
        return providers.keySet();
    }

    public List<AuthenticationProviderDescriptor> providerDescriptors() {
        return providers.values().stream()
                .map(RegistrationFlowProvider::descriptor)
                .toList();
    }
}
```

`FlowResponse` pairs the flow ID with the current step:

```java
package io.casehub.platform.authn;

public record FlowResponse(String flowId, RegistrationStep currentStep) {}
```

### NoOp Default

```java
package io.casehub.platform.authn;

@DefaultBean
public class NoOpRegistrationFlowProvider implements RegistrationFlowProvider {

    @Override
    public String method() { return "noop"; }

    @Override
    public RegistrationStep initiate(RegistrationContext context) {
        throw new UnsupportedOperationException(
                "No RegistrationFlowProvider configured");
    }

    @Override
    public RegistrationStep advance(String flowId, Map<String, Object> stepData) {
        throw new UnsupportedOperationException(
                "No RegistrationFlowProvider configured");
    }
}
```

### Connection Storage

When a flow reaches the `Complete` step, the orchestrator stores the
`connectionData` map through `ServiceConnectionProvider`. The data is opaque
to the platform — only the connector interprets it. For Signal, this would
contain the device identity (keys, registration ID). For Matrix, a device
verification token.

`getAccessToken()` on `ServiceConnectionProvider` is not meaningful for
registration-based connections and will throw
`UnsupportedOperationException`. This is consistent with the NoOp default
behaviour.

### Flow Lifecycle (Signal Example)

1. UI calls `providerDescriptors()` and renders Signal with type `REGISTRATION`
2. User clicks "Connect Signal"
3. UI calls `orchestrator.initiate(context)`
4. Signal provider returns `DisplayChallenge(label="Scan with Signal",
   uri="sgnl://linkdevice?...", format=QR_CODE)`
5. Orchestrator stores flow state, returns `FlowResponse` with flow ID
6. UI renders QR code from the URI
7. User scans QR code on their phone
8. UI polls `orchestrator.advance(flowId, {})` (or receives callback)
9. Signal provider detects link confirmation, returns
   `Complete(connectionData={deviceId=..., registrationId=...})`
10. Orchestrator stores connection via `ServiceConnectionProvider`
11. UI shows success

## Module Changes

| Module | Changes |
|--------|---------|
| `platform-api` | `RegistrationStep` sealed interface, `RegistrationFlowProvider` SPI, `RegistrationFlowException`, `RegistrationContext` record, `ChallengeFormat` enum, `PollStrategy` enum, `REGISTRATION` added to `AuthenticationMethodType` |
| `platform` | `NoOpRegistrationFlowProvider` with `@DefaultBean` |
| `authn-core` | `RegistrationFlowOrchestrator`, `FlowResponse` record |

## Limitations

- **No retry semantics.** If a step fails (e.g., QR code expires), the
  connector must handle it within `advance()` by returning a new
  `DisplayChallenge`. The orchestrator does not have built-in retry logic.
- **CustomStep breaks exhaustive matching.** Consumers using `switch` on
  `RegistrationStep` must include a default branch. This is intentional
  pressure to prefer typed steps.
- **ServiceConnectionProvider.getAccessToken() is semantically wrong for
  registration connections.** Callers must handle the unsupported case.
  Future work may introduce a `getConnectionData()` method or a
  `ConnectionType` discriminator.

## References

- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationProvider.java` — existing SPI pattern
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationMethodType.java` — enum to extend
- `platform-api/src/main/java/io/casehub/platform/api/authn/AuthenticationProviderDescriptor.java` — descriptor record
- `platform-api/src/main/java/io/casehub/platform/api/authn/CredentialField.java` — reused in CollectInput
- `platform-api/src/main/java/io/casehub/platform/api/authn/ChallengeResponse.java` — existing challenge model
- `authn-core/src/main/java/io/casehub/platform/authn/AuthenticationRouterCore.java` — orchestrator pattern
- `authn-social-core/src/main/java/io/casehub/platform/authn/social/ProviderDefinitionLoader.java` — discovery mechanism
- `platform/src/main/java/io/casehub/platform/authn/NoOpAuthenticationRouter.java` — NoOp default pattern
- RFC 8628 — OAuth Device Authorization Grant (polling model)
- Plaid Link — hybrid typed/extensible step model
- JEP 409 — Java sealed classes
