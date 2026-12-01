# McpStepCatalogWiring @GeneratePlugin Support

**Issue:** casehubio/platform#1033
**Branch:** `issue-1033-mcp-step-generate-plugin`
**Date:** 2026-12-01

## Problem

`McpStepCatalogWiring.buildDeclaration()` creates basic `Declaration` objects with flat `domainName_operationName` tool names, inputs from `ParameterDescriptor` only, empty outputs, and no capability grouping. Playbooks must use generic `mcp-call tool_name:` syntax with no output piping. The `@GeneratePlugin` annotation exists with RUNTIME retention but is only consumed at compile time by the graphql-generator APT.

## Design

### New type: PluginMeta record

A package-private record in `io.casehub.yaml.step.catalog` carrying the extracted `@GeneratePlugin` attributes:

```java
record PluginMeta(
    String name,           // override step name (empty = derive)
    String description,    // override description (empty = use op.summary())
    boolean absorb,        // Definition.absorbSiblings
    String subject,        // primary input key (reorder to first, mark required)
    String capabilityName, // Definition.capability override
    boolean exclude,       // skip registration entirely
    String[] optionalParams, // params to mark as not-required
    Map<String, Parameter> outputs // extracted from return type reflection
) {}
```

### Annotation reading in McpStepCatalogWiring

In `onScanComplete()`, after constructing each `Declaration`, read `@GeneratePlugin` from `OperationDescriptor.method()`:

1. If `method` is null or annotation absent → `PluginMeta` is null (existing behaviour preserved)
2. If `exclude=true` → skip this operation entirely (don't add to declarations map)
3. Otherwise → extract all annotation attributes into `PluginMeta`, including output map from return type reflection

### Naming convention

Replicate the APT's `derivePluginName` logic at runtime:

```
domainSuffix = domain.contains("/") ? domain.substring(domain.lastIndexOf('/') + 1) : domain
stepName = domainSuffix + "-" + toKebabCase(methodName)
```

Runtime `@McpDomain` values use the same slash-separated paths as the APT (e.g. `"casehub/streams-webhook"`, `"delivery/engagement"`, `"acl"`).

When `@GeneratePlugin.name()` is non-empty, use it as-is (explicit override).

### Return type reflection for outputs

Extract output `Parameter` entries from `Method.getReturnType()`:

| Return type | Output map |
|-------------|-----------|
| `void` | `Map.of()` (empty) |
| Record type | One entry per component: `name → Parameter(mapType(type), false)` |
| `List<T>` / `Collection<T>` | `{"items": Parameter(ARRAY, false)}` |
| `Optional<T>` | Unwrap `T`, apply rules recursively |
| `String` | `{"result": Parameter(STRING, false)}` |
| Primitive / boxed | `{"result": Parameter(mapType(type), false)}` |
| Other complex type | `{"result": Parameter(OBJECT, false)}` |

Graceful fallback: if `method` is null or reflection fails (CDI proxy), return empty outputs.

### Input modifications

When `PluginMeta` is present:

1. **optionalParams**: For each param name in `optionalParams`, override its `required` to `false`
2. **subject**: Move the named parameter to first position in the inputs map, force `required=true`

### McpToolSource enrichment

`McpToolSource` gains an additional `Map<String, PluginMeta>` parameter alongside the existing declarations and actionDomains maps. In `populate()`:

- If `PluginMeta` exists for a tool:
  - Use `meta.name` (if non-empty) or the derived name as the registration key
  - Use `meta.description` (if non-empty) or `Declaration.description()`
  - Set `Definition.capability` from `meta.capabilityName` (if non-empty, else `"mcp-invoke"`)
  - Set `Definition.absorbSiblings` from `meta.absorb`
  - Use `meta.outputs` instead of `Declaration.outputs()`
  - Apply subject reordering and optionalParams to inputs
- If no `PluginMeta`: existing behaviour unchanged

### Dispatch binding

The `InvokeBinding.Mcp(toolName)` still uses the original `domainName_operationName` as the tool name for dispatch, even when the step is registered under a derived plugin name. The dispatch lambda splits on `_` to get domain and operation — this must remain consistent.

### Backward compatibility

- Tools without `@GeneratePlugin` continue to work exactly as today (flat `domainName_operationName` via `mcp-call` with capability `"mcp-invoke"`)
- Tools with `@GeneratePlugin` are registered under the derived plugin name only. The old flat name is not registered — the `mcp-call` generic syntax routes through `ToolDispatcher` independently of `PluginRegistry`, so no backward compatibility is lost.

## Files changed

| File | Change |
|------|--------|
| `yaml-step-runtime/.../McpStepCatalogWiring.java` | Read `@GeneratePlugin`, build `PluginMeta`, extract outputs via reflection, derive plugin names |
| `yaml-step-runtime/.../McpToolSource.java` | Accept `Map<String, PluginMeta>`, use it in `populate()` for enriched `Definition` |
| `yaml-step-runtime/.../PluginMeta.java` | New record (package-private) |
| `yaml-step-runtime/.../McpStepCatalogWiringTest.java` | Tests for annotation reading, naming, outputs, exclude, optionalParams, subject |

## Testing strategy

1. **Naming**: Verify `derivePluginName` produces `"acl-can-access"` for domain `"acl"`, method `"canAccess"`
2. **Exclude**: Operation with `@GeneratePlugin(exclude=true)` is not registered
3. **Name override**: `@GeneratePlugin(name="custom-name")` registers under `"custom-name"`
4. **Outputs from record**: Record return type produces per-component output map
5. **Outputs from void**: Void return produces empty outputs (unchanged)
6. **Subject reordering**: Named subject param moves to first position, marked required
7. **optionalParams**: Named params become non-required
8. **Absorb**: `@GeneratePlugin(absorb=true)` sets `Definition.absorbSiblings`
9. **Null method fallback**: `OperationDescriptor` with null method behaves as today
10. **Non-annotated fallback**: Operations without `@GeneratePlugin` register as today

Tests use real `Method` references from test-local interfaces annotated with `@GeneratePlugin`, not mocks — reflection on mock `Method` objects is fragile.

## References

- `yaml-step-runtime/.../McpStepCatalogWiring.java` — current implementation
- `yaml-step-runtime/.../McpToolSource.java` — Declaration→Definition conversion
- `mcp-api/.../GeneratePlugin.java` — annotation definition
- `mcp-core/.../OperationDescriptor.java` — method field for reflection
- `yaml-plugin-api/.../Definition.java` — target registration type
- `graphql-generator/.../GraphQLResolverProcessor.java:2070` — APT derivePluginName reference
- `graphql-generator/.../PluginGenerationTest.java` — naming convention tests
- casehubio/qhorus#559 — downstream consumer (151 tools annotated)
