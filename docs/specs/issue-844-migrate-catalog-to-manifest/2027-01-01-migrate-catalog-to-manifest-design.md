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

Each key is an extension name (short, lowercase). Each value is a structured block obeying that extension's schema. The field is optional — existing manifests without extensions are unaffected.

**Presence is declaration.** If `extensions.tutorial` exists, this manifest carries tutorial data. No redundant capability entry is needed.

**Open-world.** Unknown extensions (names without a registered schema) pass through unvalidated. Known extensions are validated at parse time against their Zod schema.

**Additive evolution.** Extension schemas grow by adding optional fields. Breaking changes get a new extension name, not a version.

### 2. Extension schemas

Two extension schemas for this issue:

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
});
```

#### `tutorial` extension

Playbooks that are tutorials carry this alongside the `playbook` extension. Replaces `TutorialDescriptor` fields.

```typescript
export const TutorialExtensionSchema = z.object({
  difficulty: z.enum(['beginner', 'intermediate', 'advanced']),
  area: z.string(),
  estimated: z.string().optional(),
  contentType: z.enum(['slides-only', 'hands-on', 'yaml-editor']),
});
```

### 3. Field mapping

#### PlaybookCatalogEntry → PluginManifest

| Old field | Manifest location |
|-----------|------------------|
| `name` | `identity.name` |
| `displayName` | `extensions.playbook.displayName` |
| `description` | `discoverability.description` |
| `category` | `extensions.playbook.category` |
| `triggerType` | `extensions.playbook.triggerType` |
| `voiceCommands` | `discoverability.intentPatterns` (single source of truth; `extensions.playbook.voiceCommands` removed — intent patterns ARE voice commands) |
| `labels` | `discoverability.tags` |
| `path` | `content.location` |
| `status` (idle/active/completed) | External — not in manifest (runtime execution state) |
| `estimated` | `extensions.tutorial.estimated` (if tutorial) |
| `hero` | `extensions.playbook.hero` |

#### TutorialDescriptor → PluginManifest

| Old field | Manifest location |
|-----------|------------------|
| `scenario` | `identity.name` |
| `title` | `extensions.playbook.displayName` |
| `description` | `discoverability.description` |
| `area` | `extensions.tutorial.area` |
| `labels` | `discoverability.tags` |
| `tags` | `discoverability.tags` |
| `estimated` | `extensions.tutorial.estimated` |
| `prerequisites` | `capabilities.requires` |
| `path` | `content.location` |
| `contentType` | `extensions.tutorial.contentType` |
| `target` | `discoverability.tags` (e.g. `target:builder-shell`) |
| `hero` | `extensions.playbook.hero` |

### 4. Typed accessors

Each extension provides a typed accessor co-located with its schema:

```typescript
export function getPlaybookExtension(m: PluginManifest): PlaybookExtension | null {
  const raw = m.extensions?.playbook;
  if (!raw) return null;
  return PlaybookExtensionSchema.parse(raw);
}

export function getTutorialExtension(m: PluginManifest): TutorialExtension | null {
  const raw = m.extensions?.tutorial;
  if (!raw) return null;
  return TutorialExtensionSchema.parse(raw);
}
```

Consumers get full type safety without casting. The manifest stays open-world.

### 5. JSON Schema export

Extension schemas are exported as JSON Schema via `zodToJsonSchema` (infrastructure from #842). This enables:
- IDE autocomplete when authoring playbook YAML
- Runtime introspection ("what extensions exist and what do they accept?")
- CI validation of schema parity between Java and TS

### 6. Unified catalog component

`PagesManifestCatalog` replaces both `PagesPlaybookCatalog` and `PagesTutorialCatalog`. Custom element tag: `pages-manifest-catalog`.

**Input:** `PluginManifest[]`

**Behaviour:**
- Groups by category/area extracted via `getPlaybookExtension(m)?.category` or `getTutorialExtension(m)?.area`
- Renders trigger type badges from `extensions.playbook.triggerType`
- Renders difficulty badges from `extensions.tutorial.difficulty`
- Renders content type badges from `extensions.tutorial.contentType`
- Search across `identity.name`, `discoverability.description`, `discoverability.tags`, `discoverability.intentPatterns`, extension fields
- Filter by extension presence: show tutorials = `getTutorialExtension(m) !== null`
- Tile/list view toggle, breadcrumb drill-down — same UX as existing components
- Fires `manifest-select` event with `{ name: string }` detail

**Rendering adapts to the data.** The component doesn't hardcode "playbook" or "tutorial" logic — it checks which extensions are present and renders accordingly. A manifest with only `extensions.playbook` gets trigger type badges. A manifest with both `playbook` and `tutorial` gets difficulty and content type badges too.

### 7. Tutorial host update

`PagesTutorialHost` switches from `TutorialDescriptor[]` to `PluginManifest[]`:
- `registry: PluginManifest[]` instead of `registry: TutorialDescriptor[]`
- Reads `contentType` from `getTutorialExtension(m)?.contentType`
- Reads `path` from `m.content.location`
- Reads `hero` from `getPlaybookExtension(m)?.hero`
- `prerequisites` from `m.capabilities.requires`
- Embeds `pages-manifest-catalog` (filtered to tutorial manifests) instead of `pages-tutorial-catalog`
- `LearningPath` type preserved but updated to reference manifests by `identity.name`

### 8. Platform changes

In `plugin-manifest-api` (zero-dep Java):
- Add `Map<String, Map<String, Object>> extensions` field to `PluginManifest` record (nullable, defaults to empty map)
- Add `PlaybookExtension` and `TutorialExtension` Java records with typed fields
- Add static accessor methods: `PlaybookExtension.from(PluginManifest)`, `TutorialExtension.from(PluginManifest)`

In yaml-core (TS):
- Add `extensions` to `PluginManifestSchema`
- Add `PlaybookExtensionSchema`, `TutorialExtensionSchema` with typed accessors
- Export JSON Schemas for extensions
- Update `toManifest()` to pass through extensions

### 9. Deletions

| What | Where |
|------|-------|
| `PlaybookCatalogEntry` type | `pages-aria/src/playbook-catalog/types.ts` |
| `TriggerType` type | `pages-aria/src/playbook-catalog/types.ts` |
| `PlaybookStatus` type | `pages-aria/src/playbook-catalog/types.ts` |
| `PagesPlaybookCatalog` component | `pages-aria/src/playbook-catalog/playbook-catalog.ts` |
| `PagesTutorialCatalog` component | `pages-aria/src/tutorial/tutorial-catalog.ts` |
| `TutorialDescriptor` type | `pages-aria/src/tutorial/types.ts` |

`LearningPath` type is preserved (updated to work with manifests).

### 10. Not in scope

- Extension schema runtime registry (schemas are code, not runtime-registered)
- Extension versioning (additive evolution, new name for breaking changes)
- Reverse-domain namespacing (short names for pre-release)
- `PlaybookStatus` (idle/active/completed) in manifest — remains external runtime state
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
