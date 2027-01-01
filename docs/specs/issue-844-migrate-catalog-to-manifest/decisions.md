## D1: Full unification — tutorials are playbooks

**Choice:** Tutorials are playbooks with a content schema, not a separate type. Both `PlaybookCatalogEntry` and `TutorialDescriptor` dissolve into `PluginManifest`. One unified catalog component replaces both `PagesPlaybookCatalog` and `PagesTutorialCatalog`.
**Alternatives:**
- Migrate PlaybookCatalogEntry only, follow-up for tutorials — smaller diff but second pass over near-identical code
**Rationale:** The two components are structurally identical (tile/list, category/area drill-down, filter bar, search, hero cards). The differences are surface-level: which tags render as badges, what the grouping dimension is called. Tutorial metadata (difficulty, estimated, prerequisites) is a content schema any playbook can carry, not a tutorial-specific concern.
**Trade-offs:** Larger diff in one issue; tutorial-specific test fixtures need reworking.
**Sources:** playbook-catalog/playbook-catalog.ts, tutorial/tutorial-catalog.ts (structural comparison), tutorial/types.ts (TutorialDescriptor)
**Exploration:** quick
**Status:** captured

## D2: Manifest extensions as namespaced structured data

**Choice:** Add `extensions: Record<string, Record<string, unknown>>` to `PluginManifest`. Each extension is a namespaced structured block — its own schema, its own fields, its own types. The namespace provides isolation. Presence in the map IS the declaration (no redundant capability entry needed). Tags are just one possible field type within an extension's schema, not a separate concept.
**Alternatives:**
- Flat tags with prefix conventions (e.g. `tutorial.difficulty:beginner`) — no structure, no validation, convention-dependent parsing
- Wrapper types per domain (PlaybookManifestView, TutorialManifestView) — type-safe but proliferates intermediate types
- Formal schema registry with compile-time validation — over-engineered for current needs
**Rationale:** User insight: "certain tags are their own structure and obey their own XSD — as long as there is a clear namespace this should work fine." Extensions are structured, typed, namespaced. Any playbook can carry any combination of extensions. The system supports new content schemas without code changes to the manifest model.
**Trade-offs:** `Record<string, unknown>` is untyped at the TS level — mitigated by typed accessor functions (see D5).
**Depends on:** D1 (both old types must dissolve into PluginManifest for extensions to replace them)
**Sources:** yaml-core/src/manifest/schema.ts (PluginManifestSchema), discoverability.inputSchema/outputSchema precedent for schema-driven fields
**Exploration:** deep-analysis
**Status:** captured

## D3: Playbook and tutorial extension schemas

**Choice:** Define two extension schemas for #844:
1. **`playbook`** — displayName, category, triggerType, hero (title/subtitle/icon), voiceCommands. Carried by all playbook manifests.
2. **`tutorial`** — difficulty, area, estimated, contentType. Carried by playbooks that are tutorials. Can coexist with `playbook` extension.

Runtime execution status (idle/active/completed) remains an external concern — not part of the manifest or any extension.
**Alternatives:**
- Single merged extension — simpler but prevents non-tutorial playbooks from existing without tutorial fields
- Many fine-grained extensions — maximum composability but excessive for two schemas
**Rationale:** Two extensions matches the domain: all playbooks share presentational metadata (hero, category), tutorials add learning-specific metadata (difficulty, estimated). A manifest with both `extensions.playbook` and `extensions.tutorial` is a tutorial playbook.
**Trade-offs:** Two schemas to document and maintain; catalog component checks `extensions.tutorial` presence for filtering.
**Depends on:** D2 (extensions mechanism must exist)
**Sources:** playbook-catalog/types.ts (PlaybookCatalogEntry fields), tutorial/types.ts (TutorialDescriptor fields)
**Exploration:** quick
**Status:** captured

## D4: Cross-repo scope — platform and pages

**Choice:** The `extensions` field is added to the manifest model in both platform (Java records in plugin-manifest-api) and pages (Zod schema in yaml-core). Extension schema definitions are documented in platform. The unified catalog component, type migration, and tutorial updates are in pages.
**Alternatives:**
- Pages-only change with extensions as a pages concept — faster but fragments the manifest model
**Rationale:** The manifest model must be consistent across platform and pages. Extensions are a first-class manifest concept, not a pages-local concern.
**Trade-offs:** Cross-repo change requires coordination; JSON Schema CI validation (#842) needs updating for the new field.
**Depends on:** D2
**Sources:** platform plugin-manifest-api module, yaml-core/src/manifest/schema.ts, #842 CI schema validation
**Exploration:** quick
**Status:** captured

## D5: Typed accessors and JSON Schema export for extensions

**Choice:** Each known extension provides:
1. A typed Zod schema (TS) and Java record (platform) defining the extension's structure
2. A typed accessor function co-located with the schema: `getPlaybookExtension(m): PlaybookExtension | null`, `getTutorialExtension(m): TutorialExtension | null`. Accessor parses via the Zod schema, giving full type safety.
3. JSON Schema export via `zodToJsonSchema` (infrastructure from #842). Enables IDE autocomplete for YAML authoring and runtime introspection.

Unknown extensions are open-world — they pass through unvalidated. Known extensions validate at parse time.
**Alternatives:**
- Raw casting at point of use — untyped, error-prone, every consumer re-implements parsing
- Generated clients (K8s pattern) — heavyweight for two extensions
**Rationale:** Independent DX review identified `Record<string, unknown>` casting as the primary ergonomic risk. Typed accessors solve it without changing the manifest's open-world model. JSON Schema export builds on existing #842 infrastructure.
**Trade-offs:** One accessor function per extension to maintain; accessors parse on every call (mitigated by caching if needed).
**Depends on:** D2 (extensions must exist), D3 (schemas must be defined)
**Sources:** DX review comparing VS Code, K8s CRDs, OpenAPI patterns; #842 zodToJsonSchema infrastructure
**Exploration:** deep-analysis
**Status:** captured

## D6: Short extension names, additive evolution

**Choice:** Use short names (`playbook`, `tutorial`) not reverse-domain (`io.casehub.playbook`). Evolve extension schemas additively (new optional fields only). Breaking changes get a new extension name, not a version bump.
**Alternatives:**
- Reverse-domain namespacing — future-proofs for third-party extensions but adds ceremony for a pre-release platform with no third parties
- Extension versioning — heavyweight (K8s conversion webhooks), unnecessary while schemas are small and consumers are internal
**Rationale:** Pre-release platform with ~4 repos consuming manifests. Short names are readable in YAML. Rename is a data migration if third parties ever appear, not an API break.
**Trade-offs:** If third-party extensions appear, a naming convention migration is needed.
**Sources:** DX review; OpenAPI x- prefix pattern; K8s group/version/kind comparison
**Exploration:** quick
**Status:** captured
