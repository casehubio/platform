# Migrate PlaybookCatalogEntry and TutorialDescriptor to PluginManifest — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use
> subagent-driven-development (recommended) or executing-plans to
> implement this plan task-by-task. Each task follows TDD
> (test-driven-development) and uses ide-tooling for structural
> editing. Steps use checkbox (`- [ ]`) syntax for tracking.

**Spec:** `platform/docs/specs/issue-844-migrate-catalog-to-manifest/2027-01-01-migrate-catalog-to-manifest-design.md`
**Focal issue:** casehubio/casehub-pages#844 — Migrate PlaybookCatalogEntry to PluginManifest model
**Issue group:** casehubio/casehub-pages#844

**Goal:** Replace `PlaybookCatalogEntry` and `TutorialDescriptor` with `PluginManifest` + structured extensions, unifying two catalog components into one.

**Architecture:** Add an `extensions` field to `PluginManifest` (both Java and TS), define `playbook` and `tutorial` extension schemas with typed `safeParse` accessors, build a unified `PagesManifestCatalog` Lit component, update `PagesTutorialHost`, and delete the old types and components.

**Tech Stack:** Java 21 (records, `plugin-manifest-api`), TypeScript/Lit (Zod, `yaml-core`, `pages-aria`), victools JSON Schema generation, vitest

**Repos:** platform, pages

## Repo Responsibilities

| Repo | What it owns in this plan | Why here, not elsewhere |
|------|--------------------------|------------------------|
| platform | `extensions` field on `PluginManifest` record, backward-compatible constructor, regenerated JSON Schema, `PlaybookExtension`/`TutorialExtension` Java records in `plugin-catalog-core` | Manifest model is platform-owned; domain extension records go in `plugin-catalog-core` (depends on manifest API, not zero-dep) |
| pages | `extensions` on Zod `PluginManifestSchema`, TS extension schemas + accessors in `yaml-core`, committed JSON Schema update, unified `PagesManifestCatalog` component, `PagesTutorialHost` update, old type/component deletion | TS manifest schema, catalog UI, and tutorial host are pages-owned |

## Global Constraints

- `plugin-manifest-api` must remain zero-dependency — no domain-specific extension records here
- Extension schemas use `safeParse` — accessors never throw
- `difficulty` is optional in `TutorialExtensionSchema` (extracted from labels when present)
- `estimated` belongs on `PlaybookExtensionSchema` (all playbooks), not tutorial-only
- Committed `plugin-manifest.schema.json` must stay in sync across platform and pages
- Existing 5-arg `PluginManifest` constructor call sites must compile unchanged

---

## Batch 1: Manifest model — add extensions field

### Task 1: Add extensions to PluginManifest Java record and regenerate schema

**Files:**
- Modify: `platform/plugin-manifest-api/src/main/java/io/casehub/plugin/manifest/PluginManifest.java`
- Modify: `platform/plugin-manifest-api/src/main/resources/schema/plugin-manifest.schema.json`
- Modify: `platform/plugin-manifest-api/src/test/java/io/casehub/plugin/manifest/PluginManifestTest.java`
- Modify: `platform/plugin-manifest-api/src/test/java/io/casehub/plugin/manifest/PluginManifestSchemaTest.java`

**Interfaces:**
- Consumes: existing `PluginManifest(PluginIdentity, PluginCapabilities, PluginDiscoverability, PluginContent, PluginLifecycle)` 5-arg constructor
- Produces: `PluginManifest.extensions()` accessor returning `Map<String, Map<String, Object>>`, backward-compatible 5-arg constructor delegating to 6-arg with `Map.of()`
- Discovery: Not applicable — record already discovered by all dependents

**Test cases** (from test-strategy.md §Platform Java records):
1. PluginManifest with null extensions defaults to empty map — unit
2. PluginManifest with populated extensions round-trips through JSON — correctness
3. Existing 5-arg constructor still compiles and produces empty extensions — correctness
4. Java JSON Schema generation includes extensions field — contract
5. Generated schema matches committed schema after regeneration — contract
6. Root properties include `extensions` — contract

- [ ] **Step 1: Write failing tests for extensions field**

```java
// In PluginManifestTest.java — add tests
@Test
void extensions_defaultsToEmptyMap() {
    var manifest = new PluginManifest(
        new PluginIdentity("test", "1", null), null, null, null, null);
    assertThat(manifest.extensions()).isNotNull().isEmpty();
}

@Test
void extensions_preservedWhenProvided() {
    var ext = Map.of("playbook", Map.<String, Object>of("displayName", "Test"));
    var manifest = new PluginManifest(
        new PluginIdentity("test", "1", null), null, null, null, null, ext);
    assertThat(manifest.extensions()).containsKey("playbook");
    assertThat(manifest.extensions().get("playbook")).containsEntry("displayName", "Test");
}

@Test
void fiveArgConstructor_producesEmptyExtensions() {
    var manifest = new PluginManifest(
        new PluginIdentity("test", "1", null), null, null, null, null);
    assertThat(manifest.extensions()).isEmpty();
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn --batch-mode test -pl plugin-manifest-api -Dtest=PluginManifestTest -f platform/pom.xml`
Expected: Compilation failure (extensions field doesn't exist yet)

- [ ] **Step 3: Add extensions field to PluginManifest record**

```java
package io.casehub.plugin.manifest;

import java.util.Map;

public record PluginManifest(
    PluginIdentity identity,
    PluginCapabilities capabilities,
    PluginDiscoverability discoverability,
    PluginContent content,
    PluginLifecycle lifecycle,
    Map<String, Map<String, Object>> extensions
) {
    public PluginManifest {
        if (identity == null) { throw new IllegalArgumentException("identity must not be null"); }
        if (capabilities == null) { capabilities = PluginCapabilities.NONE; }
        if (lifecycle == null) { lifecycle = new PluginLifecycle(LifecycleStatus.ACTIVE, null); }
        if (extensions == null) { extensions = Map.of(); }
    }

    public PluginManifest(PluginIdentity identity, PluginCapabilities capabilities,
                          PluginDiscoverability discoverability, PluginContent content,
                          PluginLifecycle lifecycle) {
        this(identity, capabilities, discoverability, content, lifecycle, Map.of());
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn --batch-mode test -pl plugin-manifest-api -Dtest=PluginManifestTest -f platform/pom.xml`
Expected: All PASSED

- [ ] **Step 5: Update PluginManifestSchemaTest to check extensions property**

Add to `rootProperties_includeAllManifestFields`:
```java
assertThat(properties.has("extensions")).isTrue();
```

Add to `allTypes_presentInSchema`:
```java
assertThat(schemaText).contains("extensions");
```

Add `extensions` to `NULLABLE_FIELDS` set (the field is nullable in the JSON Schema since it's optional).

- [ ] **Step 6: Regenerate committed JSON Schema**

Run: `mvn --batch-mode test -pl plugin-manifest-api -Dtest=PluginManifestSchemaTest -Dschema.update=true -f platform/pom.xml`

Copy the generated schema to the committed location:
```bash
cp /Users/mdproctor/claude/casehub/slots/240/platform/plugin-manifest-api/target/plugin-manifest.schema.json /Users/mdproctor/claude/casehub/slots/240/platform/plugin-manifest-api/src/main/resources/schema/plugin-manifest.schema.json
```

- [ ] **Step 7: Run full schema test suite to verify parity**

Run: `mvn --batch-mode test -pl plugin-manifest-api -Dtest=PluginManifestSchemaTest -f platform/pom.xml`
Expected: All PASSED

- [ ] **Step 8: Commit**

```bash
git -C platform add plugin-manifest-api/
git -C platform commit -m "feat: add extensions field to PluginManifest record

Backward-compatible 5-arg constructor preserved. Extensions defaults
to empty map when null. JSON Schema regenerated.

Refs casehubio/casehub-pages#844"
```

### Task 2: Add extensions to Zod PluginManifestSchema and update CI schema

**Files:**
- Modify: `pages/packages/yaml-core/src/manifest/schema.ts`
- Modify: `pages/packages/yaml-core/src/manifest/plugin-manifest.schema.json`
- Modify: `pages/packages/yaml-core/src/manifest/__tests__/schema.test.ts`
- Modify: `pages/packages/yaml-core/src/manifest/__tests__/schema-validation.test.ts`

**Interfaces:**
- Consumes: `PluginManifestSchema` from schema.ts
- Produces: `PluginManifest` type with `extensions?: Record<string, Record<string, unknown>>`, updated committed JSON Schema
- Discovery: Already exported from `yaml-core/src/manifest/index.ts`

**Test cases** (from test-strategy.md §PluginManifest extensions field):
1. Manifest with no extensions field passes schema validation — unit
2. Manifest with empty extensions map passes — unit
3. Manifest with unknown extension name passes (open-world) — unit
4. Manifest with playbook extension passes — unit
5. Existing manifests without extensions remain valid — correctness
6. Updated committed JSON Schema matches Zod schema — contract

- [ ] **Step 1: Write failing tests for extensions on Zod schema**

```typescript
// In schema.test.ts — add describe block
describe('PluginManifest extensions', () => {
  const base = {
    identity: { name: 'test', version: '1', coordinates: null },
    capabilities: { provides: [], requires: [] },
    discoverability: { description: null, intentPatterns: [], tags: [], inputSchema: null, outputSchema: null },
    content: { mode: 'REFERENCED', format: 'java-plugin', location: null },
    lifecycle: { status: 'ACTIVE', supersededBy: null },
  };

  it('passes without extensions', () => {
    expect(() => PluginManifestSchema.parse(base)).not.toThrow();
  });

  it('passes with empty extensions', () => {
    expect(() => PluginManifestSchema.parse({ ...base, extensions: {} })).not.toThrow();
  });

  it('passes with unknown extension name (open-world)', () => {
    const m = PluginManifestSchema.parse({ ...base, extensions: { custom: { key: 'val' } } });
    expect(m.extensions?.custom).toEqual({ key: 'val' });
  });

  it('passes with playbook extension data', () => {
    const m = PluginManifestSchema.parse({
      ...base,
      extensions: { playbook: { displayName: 'Test', category: 'ops' } },
    });
    expect(m.extensions?.playbook).toBeDefined();
  });
});
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `yarn --cwd pages test packages/yaml-core/src/manifest/__tests__/schema.test.ts`
Expected: `extensions` property not recognized by schema

- [ ] **Step 3: Add extensions to PluginManifestSchema**

In `schema.ts`, update `PluginManifestSchema`:
```typescript
export const PluginManifestSchema = z.object({
  identity: PluginIdentitySchema,
  capabilities: PluginCapabilitiesSchema,
  discoverability: PluginDiscoverabilitySchema,
  content: PluginContentSchema,
  lifecycle: PluginLifecycleSchema,
  extensions: z.record(z.string(), z.record(z.string(), z.unknown())).optional(),
});
```

- [ ] **Step 4: Run tests to verify schema tests pass**

Run: `yarn --cwd pages test packages/yaml-core/src/manifest/__tests__/schema.test.ts`
Expected: All PASSED

- [ ] **Step 5: Copy regenerated JSON Schema from platform and update committed copy**

Copy the regenerated `plugin-manifest.schema.json` from platform Task 1 to pages:
```bash
cp /Users/mdproctor/claude/casehub/slots/240/platform/plugin-manifest-api/src/main/resources/schema/plugin-manifest.schema.json /Users/mdproctor/claude/casehub/slots/240/pages/packages/yaml-core/src/manifest/plugin-manifest.schema.json
```

- [ ] **Step 6: Run CI schema drift tests to verify parity**

Run: `yarn --cwd pages test packages/yaml-core/src/manifest/__tests__/schema-validation.test.ts`
Expected: All PASSED — Zod schema matches committed JSON Schema

If the normalization produces differences due to the `extensions` field type representation, update `normalize-schema.ts` to handle `additionalProperties` or `Record` type representations consistently.

- [ ] **Step 7: Commit**

```bash
git -C pages add packages/yaml-core/
git -C pages commit -m "feat: add extensions field to PluginManifestSchema

Zod schema updated with optional extensions record. Committed JSON
Schema updated from platform regeneration. CI drift tests pass.

Refs #844"
```

---

## Batch 2: Extension schemas and typed accessors

### Task 3: PlaybookExtension and TutorialExtension Zod schemas with typed accessors

**Files:**
- Create: `pages/packages/yaml-core/src/manifest/extensions.ts`
- Create: `pages/packages/yaml-core/src/manifest/__tests__/extensions.test.ts`
- Modify: `pages/packages/yaml-core/src/manifest/index.ts`

**Interfaces:**
- Consumes: `PluginManifest` type from schema.ts
- Produces: `PlaybookExtensionSchema`, `TutorialExtensionSchema`, `getPlaybookExtension(m): PlaybookExtension | null`, `getTutorialExtension(m): TutorialExtension | null`, `PlaybookExtension` type, `TutorialExtension` type
- Discovery: Exported from `yaml-core/src/manifest/index.ts`

**Test cases** (from test-strategy.md §PlaybookExtensionSchema, §TutorialExtensionSchema, §Typed accessors):
1. Full playbook extension parses — unit
2. Minimal playbook extension (required fields only) parses — unit
3. Missing displayName rejects — error path
4. Missing category rejects — error path
5. Invalid triggerType enum rejects — error path
6. Hero with only title parses — boundary
7. Full tutorial extension parses — unit
8. Minimal tutorial extension (no difficulty, no estimated) parses — unit
9. Missing area rejects — error path
10. Missing contentType rejects — error path
11. Invalid contentType enum rejects — error path
12. getPlaybookExtension returns typed object for valid data — unit
13. getPlaybookExtension returns null when extensions undefined — boundary
14. getPlaybookExtension returns null when extensions.playbook missing — boundary
15. getPlaybookExtension returns null for invalid data (safeParse) — error path
16. getTutorialExtension returns typed object for valid data — unit
17. getTutorialExtension returns null when extensions undefined — boundary
18. Both accessors work on same manifest — combinatorial

- [ ] **Step 1: Write failing tests for extension schemas and accessors**

```typescript
// extensions.test.ts
import { describe, it, expect } from 'vitest';
import {
  PlaybookExtensionSchema, TutorialExtensionSchema,
  getPlaybookExtension, getTutorialExtension,
} from '../extensions.js';
import type { PluginManifest } from '../schema.js';

const BASE_MANIFEST: PluginManifest = {
  identity: { name: 'test', version: '1', coordinates: null },
  capabilities: { provides: [], requires: [] },
  discoverability: { description: null, intentPatterns: [], tags: [], inputSchema: null, outputSchema: null },
  content: { mode: 'REFERENCED', format: 'yaml-playbook', location: null },
  lifecycle: { status: 'ACTIVE', supersededBy: null },
};

describe('PlaybookExtensionSchema', () => {
  it('parses full playbook extension', () => {
    const result = PlaybookExtensionSchema.safeParse({
      displayName: 'Flash Crash Response', category: 'operational',
      triggerType: 'VOICE', estimated: '5 min',
      hero: { title: 'Flash Crash', subtitle: 'Emergency', icon: '⚡' },
    });
    expect(result.success).toBe(true);
  });

  it('parses minimal playbook extension', () => {
    const result = PlaybookExtensionSchema.safeParse({
      displayName: 'Test', category: 'ops',
    });
    expect(result.success).toBe(true);
  });

  it('rejects missing displayName', () => {
    const result = PlaybookExtensionSchema.safeParse({ category: 'ops' });
    expect(result.success).toBe(false);
  });

  it('rejects missing category', () => {
    const result = PlaybookExtensionSchema.safeParse({ displayName: 'T' });
    expect(result.success).toBe(false);
  });

  it('rejects invalid triggerType', () => {
    const result = PlaybookExtensionSchema.safeParse({
      displayName: 'T', category: 'ops', triggerType: 'INVALID',
    });
    expect(result.success).toBe(false);
  });

  it('parses hero with title only', () => {
    const result = PlaybookExtensionSchema.safeParse({
      displayName: 'T', category: 'ops', hero: { title: 'Title' },
    });
    expect(result.success).toBe(true);
  });
});

describe('TutorialExtensionSchema', () => {
  it('parses full tutorial extension', () => {
    const result = TutorialExtensionSchema.safeParse({
      difficulty: 'beginner', area: 'architecture',
      estimated: '15min', contentType: 'hands-on',
    });
    expect(result.success).toBe(true);
  });

  it('parses without difficulty and estimated', () => {
    const result = TutorialExtensionSchema.safeParse({
      area: 'architecture', contentType: 'slides-only',
    });
    expect(result.success).toBe(true);
  });

  it('rejects missing area', () => {
    const result = TutorialExtensionSchema.safeParse({ contentType: 'hands-on' });
    expect(result.success).toBe(false);
  });

  it('rejects missing contentType', () => {
    const result = TutorialExtensionSchema.safeParse({ area: 'arch' });
    expect(result.success).toBe(false);
  });

  it('rejects invalid contentType', () => {
    const result = TutorialExtensionSchema.safeParse({
      area: 'arch', contentType: 'invalid',
    });
    expect(result.success).toBe(false);
  });
});

describe('getPlaybookExtension', () => {
  it('returns typed object for valid extension', () => {
    const m: PluginManifest = {
      ...BASE_MANIFEST,
      extensions: { playbook: { displayName: 'Test', category: 'ops' } },
    };
    const ext = getPlaybookExtension(m);
    expect(ext).not.toBeNull();
    expect(ext!.displayName).toBe('Test');
    expect(ext!.category).toBe('ops');
  });

  it('returns null when extensions undefined', () => {
    expect(getPlaybookExtension(BASE_MANIFEST)).toBeNull();
  });

  it('returns null when playbook key missing', () => {
    const m: PluginManifest = { ...BASE_MANIFEST, extensions: { tutorial: { area: 'a', contentType: 'hands-on' } } };
    expect(getPlaybookExtension(m)).toBeNull();
  });

  it('returns null for invalid data', () => {
    const m: PluginManifest = { ...BASE_MANIFEST, extensions: { playbook: { wrong: true } } };
    expect(getPlaybookExtension(m)).toBeNull();
  });
});

describe('getTutorialExtension', () => {
  it('returns typed object for valid extension', () => {
    const m: PluginManifest = {
      ...BASE_MANIFEST,
      extensions: { tutorial: { area: 'arch', contentType: 'hands-on' } },
    };
    const ext = getTutorialExtension(m);
    expect(ext).not.toBeNull();
    expect(ext!.area).toBe('arch');
  });

  it('returns null when extensions undefined', () => {
    expect(getTutorialExtension(BASE_MANIFEST)).toBeNull();
  });

  it('both accessors work on same manifest', () => {
    const m: PluginManifest = {
      ...BASE_MANIFEST,
      extensions: {
        playbook: { displayName: 'Tut', category: 'tutorials' },
        tutorial: { area: 'arch', contentType: 'hands-on' },
      },
    };
    expect(getPlaybookExtension(m)).not.toBeNull();
    expect(getTutorialExtension(m)).not.toBeNull();
  });
});
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `yarn --cwd pages test packages/yaml-core/src/manifest/__tests__/extensions.test.ts`
Expected: Cannot resolve `../extensions.js`

- [ ] **Step 3: Implement extension schemas and accessors**

```typescript
// extensions.ts
import { z } from 'zod';
import type { PluginManifest } from './schema.js';

export const PlaybookExtensionSchema = z.object({
  displayName: z.string(),
  category: z.string(),
  triggerType: z.enum(['VOICE', 'EVENT', 'SCHEDULE', 'MANUAL']).optional(),
  hero: z.object({
    title: z.string(),
    subtitle: z.string().optional(),
    icon: z.string().optional(),
  }).optional(),
  estimated: z.string().optional(),
});
export type PlaybookExtension = z.infer<typeof PlaybookExtensionSchema>;

export const TutorialExtensionSchema = z.object({
  difficulty: z.enum(['beginner', 'intermediate', 'advanced']).optional(),
  area: z.string(),
  estimated: z.string().optional(),
  contentType: z.enum(['slides-only', 'hands-on', 'yaml-editor']),
});
export type TutorialExtension = z.infer<typeof TutorialExtensionSchema>;

export function getPlaybookExtension(m: PluginManifest): PlaybookExtension | null {
  const raw = m.extensions?.playbook;
  if (!raw) return null;
  const result = PlaybookExtensionSchema.safeParse(raw);
  return result.success ? result.data : null;
}

export function getTutorialExtension(m: PluginManifest): TutorialExtension | null {
  const raw = m.extensions?.tutorial;
  if (!raw) return null;
  const result = TutorialExtensionSchema.safeParse(raw);
  return result.success ? result.data : null;
}
```

- [ ] **Step 4: Export from index.ts**

Add to `pages/packages/yaml-core/src/manifest/index.ts`:
```typescript
export {
  PlaybookExtensionSchema, TutorialExtensionSchema,
  getPlaybookExtension, getTutorialExtension,
} from './extensions.js';
export type { PlaybookExtension, TutorialExtension } from './extensions.js';
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `yarn --cwd pages test packages/yaml-core/src/manifest/__tests__/extensions.test.ts`
Expected: All PASSED

- [ ] **Step 6: Commit**

```bash
git -C pages add packages/yaml-core/
git -C pages commit -m "feat: playbook and tutorial extension schemas with typed accessors

PlaybookExtensionSchema (displayName, category, triggerType, hero,
estimated) and TutorialExtensionSchema (difficulty, area, contentType).
safeParse accessors return null on missing/invalid data.

Refs #844"
```

### Task 4: PlaybookExtension and TutorialExtension Java records

**Files:**
- Create: `platform/plugin-catalog-core/src/main/java/io/casehub/plugin/catalog/core/PlaybookExtension.java`
- Create: `platform/plugin-catalog-core/src/main/java/io/casehub/plugin/catalog/core/TutorialExtension.java`
- Create: `platform/plugin-catalog-core/src/test/java/io/casehub/plugin/catalog/core/PlaybookExtensionTest.java`
- Create: `platform/plugin-catalog-core/src/test/java/io/casehub/plugin/catalog/core/TutorialExtensionTest.java`

**Interfaces:**
- Consumes: `PluginManifest.extensions()` from Task 1
- Produces: `PlaybookExtension.from(PluginManifest): Optional<PlaybookExtension>`, `TutorialExtension.from(PluginManifest): Optional<TutorialExtension>`
- Discovery: Not applicable — pure data records with static factory methods

**Test cases** (from test-strategy.md §Platform Java records):
1. PlaybookExtension.from returns record for valid manifest — unit
2. PlaybookExtension.from returns empty for manifest without playbook extension — boundary
3. PlaybookExtension.from returns empty for manifest with invalid data — error path
4. TutorialExtension.from returns record for valid manifest — unit
5. TutorialExtension.from returns empty for manifest without tutorial extension — boundary

- [ ] **Step 1: Write failing tests**

```java
// PlaybookExtensionTest.java
package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class PlaybookExtensionTest {
    private static PluginManifest base() {
        return new PluginManifest(
            new PluginIdentity("test", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml", null), null);
    }

    @Test
    void from_returnsRecordForValidExtension() {
        var ext = Map.<String, Object>of("displayName", "Test", "category", "ops");
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml", null), null,
            Map.of("playbook", ext));
        var result = PlaybookExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().displayName()).isEqualTo("Test");
        assertThat(result.get().category()).isEqualTo("ops");
    }

    @Test
    void from_returnsEmptyForMissingExtension() {
        assertThat(PlaybookExtension.from(base())).isEmpty();
    }

    @Test
    void from_returnsEmptyForInvalidData() {
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml", null), null,
            Map.of("playbook", Map.<String, Object>of("wrong", true)));
        assertThat(PlaybookExtension.from(m)).isEmpty();
    }
}
```

```java
// TutorialExtensionTest.java
package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class TutorialExtensionTest {
    @Test
    void from_returnsRecordForValidExtension() {
        var ext = Map.<String, Object>of("area", "architecture", "contentType", "hands-on");
        var m = new PluginManifest(
            new PluginIdentity("test", "1", null), null, null,
            new PluginContent(ContentMode.REFERENCED, "yaml", null), null,
            Map.of("tutorial", ext));
        var result = TutorialExtension.from(m);
        assertThat(result).isPresent();
        assertThat(result.get().area()).isEqualTo("architecture");
        assertThat(result.get().contentType()).isEqualTo("hands-on");
    }

    @Test
    void from_returnsEmptyForMissingExtension() {
        var m = new PluginManifest(new PluginIdentity("test", "1", null), null, null, null, null);
        assertThat(TutorialExtension.from(m)).isEmpty();
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn --batch-mode test -pl plugin-catalog-core -Dtest="PlaybookExtensionTest,TutorialExtensionTest" -f platform/pom.xml`
Expected: Compilation failure

- [ ] **Step 3: Implement PlaybookExtension and TutorialExtension records**

```java
// PlaybookExtension.java
package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.PluginManifest;
import java.util.Map;
import java.util.Optional;

public record PlaybookExtension(
    String displayName,
    String category,
    String triggerType,
    Map<String, String> hero,
    String estimated
) {
    public static Optional<PlaybookExtension> from(PluginManifest m) {
        var ext = m.extensions().get("playbook");
        if (ext == null) return Optional.empty();
        var displayName = ext.get("displayName");
        var category = ext.get("category");
        if (!(displayName instanceof String dn) || !(category instanceof String cat)) {
            return Optional.empty();
        }
        var triggerType = ext.get("triggerType") instanceof String tt ? tt : null;
        var estimated = ext.get("estimated") instanceof String est ? est : null;
        Map<String, String> hero = null;
        if (ext.get("hero") instanceof Map<?,?> heroMap && heroMap.get("title") instanceof String ht) {
            hero = Map.of(
                "title", ht,
                "subtitle", heroMap.get("subtitle") instanceof String hs ? hs : "",
                "icon", heroMap.get("icon") instanceof String hi ? hi : ""
            );
        }
        return Optional.of(new PlaybookExtension(dn, cat, triggerType, hero, estimated));
    }
}
```

```java
// TutorialExtension.java
package io.casehub.plugin.catalog.core;

import io.casehub.plugin.manifest.PluginManifest;
import java.util.Optional;

public record TutorialExtension(
    String difficulty,
    String area,
    String estimated,
    String contentType
) {
    public static Optional<TutorialExtension> from(PluginManifest m) {
        var ext = m.extensions().get("tutorial");
        if (ext == null) return Optional.empty();
        var area = ext.get("area");
        var contentType = ext.get("contentType");
        if (!(area instanceof String a) || !(contentType instanceof String ct)) {
            return Optional.empty();
        }
        var difficulty = ext.get("difficulty") instanceof String d ? d : null;
        var estimated = ext.get("estimated") instanceof String e ? e : null;
        return Optional.of(new TutorialExtension(difficulty, a, estimated, ct));
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn --batch-mode test -pl plugin-catalog-core -Dtest="PlaybookExtensionTest,TutorialExtensionTest" -f platform/pom.xml`
Expected: All PASSED

- [ ] **Step 5: Commit**

```bash
git -C platform add plugin-catalog-core/
git -C platform commit -m "feat: PlaybookExtension and TutorialExtension Java records

Static from(PluginManifest) accessors return Optional — never throw.
Domain records in plugin-catalog-core, not plugin-manifest-api.

Refs casehubio/casehub-pages#844"
```

---

## Batch 3: Unified catalog component and tutorial host

### Task 5: PagesManifestCatalog — unified catalog component

**Files:**
- Create: `pages/packages/pages-aria/src/manifest-catalog/manifest-catalog.ts`
- Create: `pages/packages/pages-aria/src/manifest-catalog/index.ts`
- Create: `pages/packages/pages-aria/src/manifest-catalog/manifest-catalog.test.ts`

**Interfaces:**
- Consumes: `PluginManifest` type, `getPlaybookExtension()`, `getTutorialExtension()` from Task 3
- Produces: `PagesManifestCatalog` Lit element with `manifests: PluginManifest[]`, `statusMap: Record<string, string>`, `mode: 'tiles' | 'list'`; fires `manifest-select` with `{ name: string }` and `group-select` with `{ group: string }`
- Discovery: `customElements.define('pages-manifest-catalog', PagesManifestCatalog)` in manifest-catalog.ts

**Test cases** (from test-strategy.md §PagesManifestCatalog):
1. Renders category cards in tiles mode from playbook manifests — behavioral
2. Drills into category and shows manifest cards — behavioral
3. Renders trigger type badges — behavioral
4. Renders difficulty badges from tutorial extension — behavioral
5. Displays voice commands from intentPatterns — behavioral
6. Renders hero icon and title — behavioral
7. Filters by search text — behavioral
8. List mode renders all manifests — behavioral
9. Fires manifest-select on card click — behavioral
10. Manifests without playbook extension use identity.name fallback — robustness
11. Mixed playbook and tutorial manifests render together — combinatorial
12. Empty state when no manifests — boundary

- [ ] **Step 1: Write failing tests**

Create `manifest-catalog.test.ts` with test fixtures using `PluginManifest` objects (financial trading theme) and test the component's rendering, filtering, search, and events. Test fixtures should include:
- 2 operational playbook manifests (flash-crash-response, risk-escalation)
- 1 scheduled playbook manifest (strategy-evaluation)
- 1 tutorial manifest (arch-tutorial) with both `playbook` and `tutorial` extensions

Each test creates the element, sets `manifests`, awaits `updateComplete`, and queries the shadow DOM.

- [ ] **Step 2: Run tests to verify they fail**

Run: `yarn --cwd pages test packages/pages-aria/src/manifest-catalog/manifest-catalog.test.ts`
Expected: Cannot resolve `./manifest-catalog.js`

- [ ] **Step 3: Implement PagesManifestCatalog**

Build the Lit component following the same patterns as the existing `PagesPlaybookCatalog` and `PagesTutorialCatalog`:
- Properties: `manifests: PluginManifest[]`, `mode: 'tiles' | 'list'`, `group: string | null`, `statusMap: Record<string, string>`
- State: `_searchText: string`, `_extensionFilter: string | null`
- Grouping: `getTutorialExtension(m)?.area ?? getPlaybookExtension(m)?.category ?? null`
- Badges: trigger type, difficulty, content type from extension accessors
- Search: across `identity.name`, `discoverability.description`, `discoverability.tags`, `discoverability.intentPatterns`, `getPlaybookExtension(m)?.displayName`
- Events: `manifest-select` with `{ name: identity.name }`, `group-select` with `{ group }`
- CSS: merge styles from both old components

- [ ] **Step 4: Create index.ts**

```typescript
export { PagesManifestCatalog } from './manifest-catalog.js';
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `yarn --cwd pages test packages/pages-aria/src/manifest-catalog/manifest-catalog.test.ts`
Expected: All PASSED

- [ ] **Step 6: Commit**

```bash
git -C pages add packages/pages-aria/src/manifest-catalog/
git -C pages commit -m "feat: PagesManifestCatalog — unified manifest-backed catalog

Replaces PagesPlaybookCatalog and PagesTutorialCatalog. Accepts
PluginManifest[], renders from extension data, search across all
manifest fields, extension-based filtering.

Refs #844"
```

### Task 6: Update PagesTutorialHost to use PluginManifest

**Files:**
- Modify: `pages/packages/pages-aria/src/tutorial/tutorial-host.ts`
- Modify: `pages/packages/pages-aria/src/tutorial/tutorial-host.test.ts`
- Modify: `pages/packages/pages-aria/src/tutorial/index.ts`
- Modify: `pages/packages/pages-aria/src/tutorial/standalone.ts`

**Interfaces:**
- Consumes: `PluginManifest`, `getPlaybookExtension()`, `getTutorialExtension()` from Task 3, `PagesManifestCatalog` from Task 5
- Produces: Updated `PagesTutorialHost` accepting `registry: PluginManifest[]` instead of `TutorialDescriptor[]`
- Discovery: Already registered as `pages-tutorial-host`

**Test cases** (from test-strategy.md §PagesTutorialHost):
1. Renders catalog view with manifest-backed data — behavioral
2. Reads contentType from getTutorialExtension — behavioral
3. Renders hero from getPlaybookExtension — behavioral
4. Handles manifest with no hero gracefully — robustness
5. Back button returns to catalog view — behavioral

- [ ] **Step 1: Update test fixtures to use PluginManifest**

Replace `TutorialDescriptor` fixtures with `PluginManifest` objects containing `extensions.playbook` and `extensions.tutorial`. Update assertions to match new event names (`manifest-select` instead of `tutorial-select`).

- [ ] **Step 2: Run tests to verify they fail**

Run: `yarn --cwd pages test packages/pages-aria/src/tutorial/tutorial-host.test.ts`
Expected: Type errors — `registry` expects `TutorialDescriptor[]`

- [ ] **Step 3: Update PagesTutorialHost**

Key changes:
- `@property({ attribute: false }) registry: PluginManifest[] = [];`
- Replace `TutorialDescriptor` references with manifest accessor calls
- `_onTutorialSelect(e)`: read `e.detail.name`, find via `registry.find(r => r.identity.name === name)`
- `_activeTutorial: PluginManifest | null`
- `contentType`: `getTutorialExtension(desc)?.contentType`
- `path`: `desc.content.location`
- `hero`: `getPlaybookExtension(desc)?.hero`
- `target`: `desc.discoverability.tags.includes('target:builder-shell')`
- `title`: `getPlaybookExtension(desc)?.displayName ?? desc.identity.name`
- `description`: `desc.discoverability.description`
- Embed `pages-manifest-catalog` instead of `pages-tutorial-catalog`
- Listen for `manifest-select` instead of `tutorial-select`

- [ ] **Step 4: Update index.ts and standalone.ts exports**

Remove `TutorialDescriptor` and `LearningPath` type re-exports if they are no longer used externally. Keep `LearningPath` if it is consumed elsewhere (update its type to reference `identity.name` instead of `scenario`).

- [ ] **Step 5: Run tests to verify they pass**

Run: `yarn --cwd pages test packages/pages-aria/src/tutorial/tutorial-host.test.ts`
Expected: All PASSED

- [ ] **Step 6: Commit**

```bash
git -C pages add packages/pages-aria/src/tutorial/
git -C pages commit -m "feat: update PagesTutorialHost to use PluginManifest

registry property accepts PluginManifest[]. Reads contentType, hero,
and path from manifest extensions and content fields. Embeds
pages-manifest-catalog instead of pages-tutorial-catalog.

Refs #844"
```

---

## Batch 4: Cleanup and system verification

### Task 7: Delete old types and components

**Files:**
- Delete: `pages/packages/pages-aria/src/playbook-catalog/types.ts`
- Delete: `pages/packages/pages-aria/src/playbook-catalog/playbook-catalog.ts`
- Delete: `pages/packages/pages-aria/src/playbook-catalog/playbook-catalog.test.ts`
- Delete: `pages/packages/pages-aria/src/playbook-catalog/index.ts`
- Delete: `pages/packages/pages-aria/src/tutorial/tutorial-catalog.ts`
- Delete: `pages/packages/pages-aria/src/tutorial/tutorial-catalog.test.ts`
- Modify: `pages/packages/pages-aria/src/tutorial/types.ts` (remove `TutorialDescriptor`, keep `YamlEditorSection`, `YamlEditorScenario`, `LearningPath`)

**Interfaces:**
- Consumes: None — this is pure deletion
- Produces: Clean codebase with no references to deleted types
- Discovery: Not applicable

- [ ] **Step 1: Verify no remaining imports of old types**

Search for any remaining references to `PlaybookCatalogEntry`, `TriggerType`, `PlaybookStatus`, `TutorialDescriptor`, `PagesPlaybookCatalog`, `PagesTutorialCatalog`, `playbook-select`, `tutorial-select` across the pages repo.

- [ ] **Step 2: Delete old files**

Use `ide_refactor_safe_delete` for each file (or bash `rm` since these are files being deleted entirely, not renamed):
```bash
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/playbook-catalog/types.ts
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/playbook-catalog/playbook-catalog.ts
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/playbook-catalog/playbook-catalog.test.ts
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/playbook-catalog/index.ts
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/tutorial/tutorial-catalog.ts
rm /Users/mdproctor/claude/casehub/slots/240/pages/packages/pages-aria/src/tutorial/tutorial-catalog.test.ts
```

- [ ] **Step 3: Update tutorial/types.ts — remove TutorialDescriptor, keep remaining types**

Remove `TutorialDescriptor` and `LearningPath` interfaces if they are no longer imported. Keep `YamlEditorSection` and `YamlEditorScenario` (still used by tutorial-host).

- [ ] **Step 4: Run full test suite**

Run: `yarn --cwd pages test`
Expected: All PASSED with no references to deleted types

- [ ] **Step 5: Commit**

```bash
git -C pages add -A packages/pages-aria/src/playbook-catalog/ packages/pages-aria/src/tutorial/
git -C pages commit -m "feat: delete PlaybookCatalogEntry, TutorialDescriptor, and old catalog components

PagesPlaybookCatalog and PagesTutorialCatalog replaced by unified
PagesManifestCatalog. PlaybookCatalogEntry, TriggerType, PlaybookStatus,
TutorialDescriptor types deleted.

Refs #844"
```

### Task 8: System verification — build both repos

**Files:** None (verification only)

**Interfaces:**
- Consumes: All changes from Tasks 1-7
- Produces: Green builds in both repos
- Discovery: Not applicable

- [ ] **Step 1: Build platform**

Run: `mvn --batch-mode install -f platform/pom.xml`
Expected: BUILD SUCCESS — all existing tests pass with the new extensions field

- [ ] **Step 2: Build pages**

Run: `yarn --cwd pages install && yarn --cwd pages build && yarn --cwd pages test`
Expected: All PASSED — TypeScript compiles, all tests pass

- [ ] **Step 3: Verify no remaining references to deleted types**

```bash
grep -rE "PlaybookCatalogEntry|TutorialDescriptor|PagesPlaybookCatalog|PagesTutorialCatalog" /Users/mdproctor/claude/casehub/slots/240/pages/packages --include='*.ts' | grep -v node_modules | grep -v '.d.ts'
```
Expected: No matches

- [ ] **Step 4: Commit verification result**

```bash
git -C pages commit --allow-empty -m "chore: verified clean build after #844 migration

Both platform and pages build green. No remaining references to
deleted types.

Refs #844"
```

---

## References

- `platform/docs/specs/issue-844-migrate-catalog-to-manifest/2027-01-01-migrate-catalog-to-manifest-design.md` — design spec
- `platform/docs/specs/issue-844-migrate-catalog-to-manifest/decisions.md` — 6 design decisions
- `platform/docs/specs/issue-844-migrate-catalog-to-manifest/test-strategy.md` — 77 test cases
- `platform/plugin-manifest-api/src/main/java/io/casehub/plugin/manifest/PluginManifest.java` — Java manifest record
- `pages/packages/yaml-core/src/manifest/schema.ts` — Zod PluginManifestSchema
- `pages/packages/pages-aria/src/playbook-catalog/` — old PlaybookCatalogEntry + PagesPlaybookCatalog
- `pages/packages/pages-aria/src/tutorial/` — old TutorialDescriptor + PagesTutorialCatalog + PagesTutorialHost
- `pages/packages/pages-aria/src/controller/step-catalog.ts` — PagesActionCatalog (already on manifest, reference for patterns)
- casehubio/casehub-pages#844 — focal issue
