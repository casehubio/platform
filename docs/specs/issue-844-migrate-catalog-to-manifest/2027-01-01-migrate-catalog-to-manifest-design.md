# Migrate PlaybookCatalogEntry and TutorialDescriptor to PluginManifest

**Issue:** casehubio/casehub-pages#844
**Branch:** issue-844-migrate-catalog-to-manifest
**Date:** 2027-01-01
**Repos:** platform, pages

## Problem

The playbook catalog (`PagesPlaybookCatalog`) uses `PlaybookCatalogEntry` — a pre-manifest type with `name`, `displayName`, `category`, `triggerType`, `voiceCommands`, `labels`, `path`, `status`, `hero`. The tutorial catalog (`PagesTutorialCatalog`) uses `TutorialDescriptor` — a structurally similar type with `scenario`, `title`, `area`, `labels`, `tags`, `contentType`, `prerequisites`, `hero`.

Both types predate the unified manifest model shipped in #309/#842/#843. The step catalog (`PagesActionCatalog`) already uses `PluginManifest` throughout. The playbook and tutorial catalogs are the remaining consumers of pre-manifest types.

The two catalog components are structurally near-identical: tile/list views, category/area drill-down, filter bar, search, hero cards. The only differences are surface-level — which fields render as badges, what the grouping dimension is called.

Tutorials are playbooks with a content schema. Tutorial metadata (difficulty, area, estimated, contentType) is not tutorial-specific — it's a content schema any playbook can carry. The system should support multiple content schemas.

## Design

### 1. Manifest extensions

Add an `extensions` field to `PluginManifest`:

```
extensions: Record<string, Record<string, unknown>>
```

Each key is an extension name (short, lowercase). Each value is a structured block obeying that extension's schema. The field is optional on the manifest model — non-playbook manifests (step plugins, resource types) don't need it.

**For playbook manifests, `extensions.playbook` is required.** The unified catalog component needs `displayName`, `category`, and `hero` to render. A playbook manifest without `extensions.playbook` is structurally incomplete. The accessor returns null and the catalog renders the manifest with fallback display (`identity.name`, no category grouping, no hero).

**Presence is declaration.** If `extensions.tutorial` exists, this manifest carries tutorial data. No redundant capability entry is needed.

**Open-world.** Unknown extensions (names without a registered schema) pass through unvalidated. Known extensions are validated at parse time against their Zod schema using `safeParse` — invalid data returns null from the accessor, never throws.

**Additive evolution.** Extension schemas grow by adding optional fields. Breaking changes get a new extension name, not a version.

### 2. Extension schemas

Two extension schemas for this issue. These live in **yaml-core** (TS) and a **domain module** (Java, not in `plugin-manifest-api`). The zero-dep `plugin-manifest-api` module only carries the `extensions` field type (`Map<String, Map<String, Object>>`); domain-specific extension records live in `plugin-catalog-core` which already depends on `plugin-manifest-api`.

#### `playbook` extension

All playbook manifests carry this. Replaces `PlaybookCatalogEntry` fields that don't map to core manifest fields.

```typescript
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
```

`estimated` is playbook-level metadata (any playbook can have an estimated duration), not tutorial-specific.

#### `tutorial` extension

Playbooks that are tutorials carry this alongside the `playbook` extension. Replaces `TutorialDescriptor`-specific fields.

```typescript
export const TutorialExtensionSchema = z.object({
  difficulty: z.enum(['beginner', 'intermediate', 'advanced']).optional(),
  area: z.string(),
  contentType: z.enum(['slides-only', 'hands-on', 'yaml-editor']),
});
```

`difficulty` is optional — existing tutorials encode it in labels as `difficulty:beginner`. The migration extracts it from labels when present: `labels.find(l => l.startsWith('difficulty:'))?.split(':')[1]`. Tutorials without a difficulty label get `difficulty: undefined` (renders without a difficulty badge, same as today when the label is absent).

### 3. Field mapping

#### PlaybookCatalogEntry → PluginManifest

| Old field | Manifest location |
|-----------|------------------|
| `name` | `identity.name` |
| `displayName` | `extensions.playbook.displayName` |
| `description` | `discoverability.description` |
| `category` | `extensions.playbook.category` |
| `triggerType` | `extensions.playbook.triggerType` |
| `voiceCommands` | `discoverability.intentPatterns` (voice commands are intent patterns — see §11 trade-off note) |
| `labels` | `discoverability.tags` |
| `path` | `content.location` |
| `status` (idle/active/completed) | External — see §6 runtime status |
| `estimated` | `extensions.playbook.estimated` |
| `hero` | `extensions.playbook.hero` |

#### TutorialDescriptor → PluginManifest

| Old field | Manifest location |
|-----------|------------------|
| `scenario` | `identity.name` |
| `title` | `extensions.playbook.displayName` |
| `description` | `discoverability.description` |
| `area` | `extensions.tutorial.area` |
| `labels` | `discoverability.tags` (structured labels like `difficulty:beginner` are extracted into typed extension fields during migration; the label itself is removed from tags to avoid duplication) |
| `tags` | `discoverability.tags` |
| `estimated` | `extensions.playbook.estimated` |
| `prerequisites` | `capabilities.requires` |
| `path` | `content.location` |
| `contentType` | `extensions.tutorial.contentType` |
| `target` | `discoverability.tags` (e.g. `target:builder-shell`) |
| `hero` | `extensions.playbook.hero` |

### 4. Typed accessors

Each extension provides a typed accessor co-located with its schema. Accessors use `safeParse` — never throw. Invalid or incomplete extension data returns null; the catalog component degrades gracefully.

```typescript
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

### 5. JSON Schema export and CI integration

Extension schemas are exported as JSON Schema via `zodToJsonSchema` (infrastructure from #842).

**CI integration:** The `extensions` field is added to `PluginManifest` Java record with `@Nullable Map<String, Map<String, Object>>`. The committed `plugin-manifest.schema.json` is regenerated to include the new field. The Zod-side normalized schema comparison test (#842 infrastructure) continues to validate parity.

Extension-specific schemas (`PlaybookExtension`, `TutorialExtension`) are **not** part of the manifest CI parity pipeline. They are domain types in `plugin-catalog-core` (Java) and `yaml-core` (TS), validated by their own tests. The manifest CI pipeline covers only the `PluginManifest` graph itself — `extensions` appears as `additionalProperties: true` in the JSON Schema, not as a typed structure.

### 6. Unified catalog component

`PagesManifestCatalog` replaces both `PagesPlaybookCatalog` and `PagesTutorialCatalog`. Custom element tag: `pages-manifest-catalog`.

**Input:** `PluginManifest[]`

**Runtime status:** The component accepts an optional `statusMap: Record<string, string>` property — a map from `identity.name` to runtime status string (e.g. `'active'`, `'completed'`). Status is not in the manifest; it's injected by the host. When present, status badges render as they do today.

**Grouping precedence:** The component groups by the first available dimension:
1. If `extensions.tutorial.area` is present → group by area
2. Else if `extensions.playbook.category` is present → group by category
3. Else → ungrouped (flat list, no category drill-down)

In a mixed catalog (some manifests have tutorial, some don't), the component groups each manifest by its own dimension. Category cards and area cards render in the same grid — the grouping label distinguishes them.

**Behaviour:**
- Renders trigger type badges from `extensions.playbook.triggerType`
- Renders difficulty badges from `extensions.tutorial.difficulty`
- Renders content type badges from `extensions.tutorial.contentType`
- Renders estimated duration from `extensions.playbook.estimated`
- Search across `identity.name`, `discoverability.description`, `discoverability.tags`, `discoverability.intentPatterns`, extension fields
- Filter by extension presence: show tutorials = `getTutorialExtension(m) !== null`
- Tile/list view toggle, breadcrumb drill-down — same UX as existing components
- Fires `manifest-select` event with `{ name: string }` detail

**Rendering adapts to the data.** The component doesn't hardcode "playbook" or "tutorial" logic — it checks which extensions are present and renders accordingly. A manifest with only `extensions.playbook` gets trigger type badges. A manifest with both `playbook` and `tutorial` gets difficulty and content type badges too. A manifest with no extensions renders with `identity.name` and `discoverability.description` only.

**Fallback display:** When `getPlaybookExtension(m)` returns null:
- Title: `identity.name`
- Description: `discoverability.description`
- Category: ungrouped
- Hero: none
- Badges: lifecycle status from `lifecycle.status` only

### 7. Tutorial host update

`PagesTutorialHost` switches from `TutorialDescriptor[]` to `PluginManifest[]`:
- `registry: PluginManifest[]` instead of `registry: TutorialDescriptor[]`
- Reads `contentType` from `getTutorialExtension(m)?.contentType`
- Reads `path` from `m.content.location`
- Reads `hero` from `getPlaybookExtension(m)?.hero`
- Reads `target` from `m.discoverability.tags` (checks for `target:builder-shell`)
- `prerequisites` from `m.capabilities.requires`
- Embeds `pages-manifest-catalog` (filtered to tutorial manifests) instead of `pages-tutorial-catalog`
- Listens for `manifest-select` instead of `tutorial-select`, reads `e.detail.name` instead of `e.detail.scenario`
- Finds active tutorial via `registry.find(r => r.identity.name === name)` instead of `find(r => r.scenario === scenario)`
- `LearningPath` type preserved but updated to reference manifests by `identity.name`

### 8. Platform changes

In `plugin-manifest-api` (zero-dep Java):
- Add `@Nullable Map<String, Map<String, Object>> extensions` field to `PluginManifest` record
- Provide a compact constructor that defaults `extensions` to `Map.of()` for backward compatibility — existing 5-arg call sites compile unchanged
- Regenerate and commit `plugin-manifest.schema.json`

In `plugin-catalog-core` (Java, depends on `plugin-manifest-api`):
- Add `PlaybookExtension` and `TutorialExtension` Java records with typed fields
- Add static accessor methods: `PlaybookExtension.from(PluginManifest)`, `TutorialExtension.from(PluginManifest)` — return `Optional<T>`, never throw

In yaml-core (TS):
- Add `extensions` to `PluginManifestSchema` as `z.record(z.string(), z.record(z.string(), z.unknown())).optional()`
- Add `PlaybookExtensionSchema`, `TutorialExtensionSchema` with typed `safeParse` accessors
- Export JSON Schemas for extensions
- Update `toManifest()` to pass through extensions when present on the definition

### 9. Event migration

| Old event | Old detail | New event | New detail |
|-----------|-----------|-----------|-----------|
| `playbook-select` | `{ name: string }` | `manifest-select` | `{ name: string }` |
| `tutorial-select` | `{ scenario: string }` | `manifest-select` | `{ name: string }` |
| `category-select` | `{ category: string }` | `group-select` | `{ group: string }` |
| `area-select` | `{ area: string }` | `group-select` | `{ group: string }` |

All consumers are internal (test suites, `PagesTutorialHost`, inline HTML). This is a clean-break migration — both old components and their event contracts are deleted atomically. All known consumers are updated in the same commit.

### 10. Deletions

| What | Where |
|------|-------|
| `PlaybookCatalogEntry` type | `pages-aria/src/playbook-catalog/types.ts` |
| `TriggerType` type | `pages-aria/src/playbook-catalog/types.ts` |
| `PlaybookStatus` type | `pages-aria/src/playbook-catalog/types.ts` |
| `PagesPlaybookCatalog` component | `pages-aria/src/playbook-catalog/playbook-catalog.ts` |
| `PagesTutorialCatalog` component | `pages-aria/src/tutorial/tutorial-catalog.ts` |
| `TutorialDescriptor` type | `pages-aria/src/tutorial/types.ts` |

`LearningPath` and `YamlEditorSection`/`YamlEditorScenario` types are preserved (updated to work with manifests).

### 11. Trade-off notes

**voiceCommands → intentPatterns:** Voice commands are mapped to `discoverability.intentPatterns`, collapsing the distinction between exact voice phrases and NLP patterns. If intent patterns later evolve to carry NLP-specific structure (regex, confidence thresholds), voice commands may need a separate field. For now, playbook voice commands are the only intent patterns in the system — the collapse is safe and the split can be reintroduced additively.

**labels + tags merge:** Tutorial `labels` (structured, `concept:X`, `difficulty:X`) and `tags` (freetext) both map to `discoverability.tags`. Structured labels that have typed extension fields (`difficulty`) are extracted into extensions during migration and removed from tags. Remaining structured labels (`concept:X`) and freetext tags coexist in `discoverability.tags`.

### 12. Constructor cascade

Adding `extensions` to the `PluginManifest` Java record changes its canonical constructor. Modules that construct `PluginManifest` directly include: `plugin-catalog-core`, `plugin-catalog-jpa`, `StepCapabilityPublisher`, `ResourceCapabilityPublisher`, test fixtures in platform and desiredstate. A compact constructor defaulting `extensions` to `Map.of()` preserves backward compatibility for all existing 5-arg call sites.

### 13. Not in scope

- Extension schema runtime registry (schemas are code, not runtime-registered)
- Extension versioning (additive evolution, new name for breaking changes)
- Reverse-domain namespacing (short names for pre-release)
- Changes to `PagesActionCatalog` (step catalog) — already on manifest

## References

- casehubio/casehub-desiredstate#309 — manifest model design (Phase 1)
- casehubio/casehub-pages#842 — TS manifest types, JSON Schema CI validation
- casehubio/casehub-pages#843 — step catalog manifest-first unification
- casehubio/platform#1228 — Phase 2 PlaybookStore SPI
- `yaml-core/src/manifest/schema.ts` — PluginManifestSchema (Zod)
- `pages-aria/src/playbook-catalog/` — PlaybookCatalogEntry, PagesPlaybookCatalog
- `pages-aria/src/tutorial/` — TutorialDescriptor, PagesTutorialCatalog, PagesTutorialHost
- `pages-aria/src/controller/step-catalog.ts` — PagesActionCatalog (already on manifest)
- `pages-aria/src/controller/catalog-data-source.ts` — toManifest, manifestFromFlat
- DX review: VS Code extension points, K8s CRDs, OpenAPI extensions patterns
- Design review R1: difficulty label extraction, safeParse, constructor cascade, boundary placement
