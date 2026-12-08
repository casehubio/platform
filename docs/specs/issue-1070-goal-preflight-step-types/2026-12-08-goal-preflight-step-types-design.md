# Goal Pre-Flight Step Type Plugins

**Issue:** casehubio/platform#1070
**Date:** 2026-12-08
**Status:** Approved

## Summary

Five generic step type plugins for the goal pre-flight model. Three are condition probes for `satisfied-when` evaluation; two are interactive achieve steps that delegate to runtime-provided SPIs.

## Step Types

### Condition Probes (`capability = "condition-probes"`)

#### `json-rpc`

Socket-based JSON-RPC 2.0 call. Opens a TCP socket, sends a request, succeeds if the response has no `error` field.

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `host` | STRING | yes | Target hostname |
| `port` | INTEGER | yes | Target port |
| `method` | STRING | yes | RPC method name |
| `params` | OBJECT | no | RPC parameters |
| `timeout` | STRING | no | Timeout in ms (default 5000) |

Output on success: `{ "satisfied": true, "result": <rpc-result> }`

Implementation: `java.net.Socket` with configurable timeout. No external dependencies.

#### `capability-check`

Queries whether a runtime capability is available via `CapabilityResolver` SPI.

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `capability` | STRING | yes | Capability name |
| `sub` | STRING | no | Sub-qualifier |

Output on success: `{ "satisfied": true }`
Failure when no `CapabilityResolver` registered: `Result.failed(UNMET_REQUIREMENT)`

#### `field-present`

Checks whether a named field exists and is non-empty in the execution parameters.

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `field` | STRING | yes | Field name to check |

Output on success: `{ "satisfied": true, "value": <field-value> }`

Pure parameter inspection — no service lookup needed.

### Achieve Steps (`capability = "steps"`)

#### `prompt-field`

Interactive field input. Delegates to `FieldPrompter` SPI for the actual prompting mechanism (CLI, web UI, agent).

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `field` | STRING | yes | Field name to collect |
| `prompt` | STRING | yes | Display text |
| `defaultValue` | STRING | no | Default value |
| `validation` | STRING | no | Regex pattern for validation |

Output on success: `{ "<field>": "<value>" }`

#### `request-intervention`

Human escalation when automated recovery fails. Delegates to `InterventionHandler` SPI.

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `summary` | STRING | yes | What failed |
| `instructions` | STRING | yes | What the human should do |
| `severity` | STRING | no | low/medium/high (default medium) |

Output on success: `{ "resolved": true, "notes": "<optional>" }`

## SPIs

All in `yaml-step-runtime`, package `io.casehub.yaml.step.plugin.interaction`:

```java
@FunctionalInterface
public interface CapabilityResolver {
    boolean hasCapability(String capability, String sub);
}

@FunctionalInterface
public interface FieldPrompter {
    String prompt(String field, String displayPrompt, String defaultValue);
}

public interface InterventionHandler {
    InterventionResult handle(String summary, String instructions, String severity);
    record InterventionResult(boolean resolved, String notes) {}
}
```

## Module Structure

All plugins in `yaml-step-runtime`:
- Probes: `io.casehub.yaml.step.plugin.condition` (alongside existing probes)
- Achieve steps + SPIs: `io.casehub.yaml.step.plugin.interaction` (new package)

## Design Decisions

- **D1:** Achieve steps use ServiceRegistry SPIs for delegation (not CDI events). Consistent with existing plugin architecture. Synchronous blocking — acceptable for sequential pre-flight execution.

## Testing

Each plugin gets a unit test:
- `JsonRpcPlugin`: local `ServerSocket` simulating JSON-RPC endpoint
- `CapabilityCheckPlugin`: stub `CapabilityResolver` registered in `MapServiceRegistry`
- `FieldPresentPlugin`: parameter map assertions
- `PromptFieldPlugin`: stub `FieldPrompter` registered in `MapServiceRegistry`
- `RequestInterventionPlugin`: stub `InterventionHandler` registered in `MapServiceRegistry`

Coverage: success path, failure path, missing service (UNMET_REQUIREMENT), edge cases (empty field, invalid regex, timeout).

## References

- `yaml-step-runtime/.../condition/HealthCheckPlugin.java` — existing probe pattern
- `yaml-step-runtime/.../condition/CommandCheckPlugin.java` — ServiceRegistry lookup pattern
- `yaml-plugin-api/.../Action.java` — execution contract
- `yaml-plugin-api/.../Result.java` — result types and FailureCategory
- `desiredstate/goal/probe/ConditionProbeEvaluator.java` — probe execution pipeline
- casehubio/casehub-desiredstate#253 — goal pre-flight integration test
- casehubio/connectors#423 — domain-specific step types (out of scope)
