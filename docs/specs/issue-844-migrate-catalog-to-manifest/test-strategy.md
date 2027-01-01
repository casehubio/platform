# Test Strategy

**Spec:** 2027-01-01-migrate-catalog-to-manifest-design.md
**Date:** 2027-01-01

## Applicable Dimensions

| Dimension | Applies | Rationale |
|-----------|---------|-----------|
| Unit | Yes | Extension schemas, typed accessors, field mapping functions |
| Behavioral | Yes | Unified catalog component rendering, filtering, search, grouping |
| Happy path | Yes | Playbook manifests render as cards; tutorial manifests render with difficulty badges |
| Robustness | Yes | Malformed extension data, missing extensions, partial manifests |
| Correctness | Yes | Field mapping accuracy (old types → manifest), schema validation |
| Thread safety | No | No shared mutable state; Lit components are single-threaded |
| Macro / use-case | Yes | Tutorial host loads manifest, renders correct content type, navigates sections |
| API shape | Yes | Extension accessor signatures, component property/event API, Java accessor methods |
| E2E | Yes | Catalog component with mixed playbook/tutorial manifests, search + filter + drill-down |
| Property-based | No | Input space is small and well-enumerated |
| State transition | No | No state machines introduced |
| Boundary / edge | Yes | Empty extensions, empty manifests array, single-entry categories, long displayName |
| Error path | Yes | Invalid extension data (wrong types, missing required fields), Zod parse failures |
| Contract / interface | Yes | PluginManifest schema parity between Java and TS, extension schema CI validation |
| Combinatorial | Yes | Extension presence × view mode × filter active × search text |
| Idempotency | No | No side-effecting operations |

## Coverage Matrix

### PluginManifest extensions field (yaml-core)

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| extensions presence | undefined, empty `{}`, single extension, multiple extensions | undefined + existing fields (backward compat) |
| extension data shape | valid, extra fields, missing required, wrong types | valid playbook + valid tutorial; valid playbook + malformed tutorial |

**Test cases:**
1. Manifest with no extensions field passes schema validation — unit
2. Manifest with empty extensions map passes schema validation — unit
3. Manifest with unknown extension name passes schema validation (open-world) — unit
4. Manifest with playbook extension passes schema validation — unit
5. Manifest with both playbook and tutorial extensions passes schema validation — unit
6. Existing manifests without extensions remain valid after schema change — correctness
7. Extensions field round-trips through JSON serialization — correctness
8. Updated committed JSON Schema matches Zod schema with extensions — contract

### PlaybookExtensionSchema (yaml-core)

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| displayName | present (required) | — |
| category | present (required) | — |
| triggerType | each enum value, undefined | triggerType + hero (operational playbook card) |
| hero | full (title+subtitle+icon), partial (title only), undefined | hero + displayName (card rendering) |

**Test cases:**
1. Full playbook extension with all fields parses successfully — unit
2. Minimal playbook extension with only required fields parses — unit
3. Missing displayName rejects — error path
4. Missing category rejects — error path
5. Invalid triggerType enum value rejects — error path
6. Hero with only title (no subtitle, no icon) parses — boundary
7. PlaybookExtensionSchema exported as valid JSON Schema — contract

### TutorialExtensionSchema (yaml-core)

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| difficulty | each enum value (beginner, intermediate, advanced) | difficulty + contentType (badge rendering) |
| area | any string (required) | — |
| estimated | present, undefined | — |
| contentType | each enum value (slides-only, hands-on, yaml-editor) | contentType determines tutorial host rendering mode |

**Test cases:**
1. Full tutorial extension with all fields parses — unit
2. Minimal tutorial extension without estimated parses — unit
3. Missing difficulty rejects — error path
4. Missing area rejects — error path
5. Missing contentType rejects — error path
6. Invalid difficulty enum rejects — error path
7. Invalid contentType enum rejects — error path
8. TutorialExtensionSchema exported as valid JSON Schema — contract

### Typed accessors (yaml-core)

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| manifest.extensions | undefined, missing key, valid data, invalid data | getPlaybookExtension on tutorial-only manifest (null) |

**Test cases:**
1. getPlaybookExtension returns typed object for valid playbook extension — unit
2. getPlaybookExtension returns null when extensions is undefined — boundary
3. getPlaybookExtension returns null when extensions.playbook is missing — boundary
4. getPlaybookExtension throws on invalid extension data (wrong field types) — error path
5. getTutorialExtension returns typed object for valid tutorial extension — unit
6. getTutorialExtension returns null when extensions is undefined — boundary
7. getTutorialExtension returns null when extensions.tutorial is missing — boundary
8. getTutorialExtension throws on invalid extension data — error path
9. Both accessors work on same manifest (playbook + tutorial) — combinatorial

### PlaybookCatalogEntry → PluginManifest mapping

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| voiceCommands | empty array, single, multiple | voiceCommands + triggerType VOICE |
| labels | empty, multiple | labels → discoverability.tags |
| status | idle, active, completed, undefined | status is external — not in manifest |
| hero | present, absent | — |

**Test cases:**
1. Name maps to identity.name — correctness
2. DisplayName maps to extensions.playbook.displayName — correctness
3. Description maps to discoverability.description — correctness
4. Category maps to extensions.playbook.category — correctness
5. TriggerType maps to extensions.playbook.triggerType — correctness
6. VoiceCommands map to discoverability.intentPatterns — correctness
7. Labels map to discoverability.tags — correctness
8. Path maps to content.location — correctness
9. Hero maps to extensions.playbook.hero — correctness
10. Status is NOT present in resulting manifest — correctness
11. Empty voiceCommands produces empty intentPatterns — boundary
12. Null/undefined hero produces no hero in extension — boundary

### TutorialDescriptor → PluginManifest mapping

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| prerequisites | empty, multiple | prerequisites → capabilities.requires |
| target | present, absent | target → discoverability.tags |
| contentType | each enum value | — |

**Test cases:**
1. Scenario maps to identity.name — correctness
2. Title maps to extensions.playbook.displayName — correctness
3. Area maps to extensions.tutorial.area — correctness
4. ContentType maps to extensions.tutorial.contentType — correctness
5. Difficulty maps to extensions.tutorial.difficulty — correctness
6. Prerequisites map to capabilities.requires — correctness
7. Target maps to discoverability.tags as "target:builder-shell" — correctness
8. Labels and tags both appear in discoverability.tags — correctness
9. Empty prerequisites produces empty capabilities.requires — boundary

### PagesManifestCatalog (unified component)

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| manifests | empty array, single, mixed playbook/tutorial | — |
| mode | tiles, list | mode × manifest type (playbook vs tutorial) |
| category/area drill-down | null (all), specific value | drill-down × search text |
| search text | empty, matches name, matches description, matches intentPatterns, no match | search × extension filter |
| extension filter | no filter, playbook-only, tutorial-only | filter × view mode |

**Test cases:**
1. Renders category cards in tiles mode from playbook manifests — behavioral
2. Drills into category and shows manifest cards — behavioral
3. Renders trigger type badges from extensions.playbook.triggerType — behavioral
4. Renders difficulty badges from extensions.tutorial.difficulty — behavioral
5. Renders content type badges from extensions.tutorial.contentType — behavioral
6. Displays voice commands from discoverability.intentPatterns — behavioral
7. Renders hero icon and title from extensions.playbook.hero — behavioral
8. Filters by search text across name, description, and intent patterns — behavioral
9. Filters to tutorial-only manifests by extension presence — behavioral
10. Shows empty state when no manifests match filters — boundary
11. List mode renders all manifests as rows — behavioral
12. Fires manifest-select event on card click — behavioral
13. Mixed playbook and tutorial manifests render in same catalog — combinatorial
14. Manifests without playbook extension render with identity.name fallback — robustness
15. Search matches discoverability.tags — behavioral

### PagesTutorialHost update

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| contentType | slides-only, hands-on, yaml-editor | contentType determines rendering branch |
| content.location | valid path, null | — |
| hero | present, absent | — |
| capabilities.requires | empty, populated | — |

**Test cases:**
1. Renders catalog view with manifest-backed manifests — behavioral
2. Selects tutorial manifest and loads YAML from content.location — behavioral
3. Reads contentType from getTutorialExtension for rendering mode — behavioral
4. Renders hero from getPlaybookExtension — behavioral
5. Handles manifest with no hero gracefully — robustness
6. yaml-editor content type renders editor UI — behavioral
7. Back button returns to catalog view — behavioral

### Platform Java records

| Input Dimension | Boundary Values | Key Combinations |
|----------------|-----------------|------------------|
| extensions map | null, empty, populated | — |
| PlaybookExtension.from() | valid manifest, no playbook extension, invalid data | — |
| TutorialExtension.from() | valid manifest, no tutorial extension | — |

**Test cases:**
1. PluginManifest with null extensions serializes correctly — unit
2. PluginManifest with empty extensions map serializes correctly — unit
3. PluginManifest with populated extensions round-trips through JSON — correctness
4. PlaybookExtension.from returns typed record for valid manifest — unit
5. PlaybookExtension.from returns null for manifest without playbook extension — boundary
6. TutorialExtension.from returns typed record for valid manifest — unit
7. TutorialExtension.from returns null for manifest without tutorial extension — boundary
8. Java JSON Schema generation includes extensions field — contract
9. Java-generated schema matches TS-generated schema for extensions — contract

## E2E / Macro Scenarios

### Scenario: Playbook catalog browse and select
**Journey:** Load catalog with 4 playbook manifests across 2 categories → view category cards → drill into "operational" → see 2 playbook cards with trigger badges → search "flash crash" → 1 result → click → manifest-select fires with correct name
**Happy path assertion:** Category drill-down shows filtered playbook cards; search narrows further; select event contains identity.name
**Failure variants:**
- No manifests loaded — empty state message renders
- Search finds no match — "No playbooks match" message

### Scenario: Tutorial catalog browse with difficulty filter
**Journey:** Load catalog with 3 tutorial manifests (beginner, intermediate, advanced) → filter to tutorials (extension presence) → view area cards → drill into "architecture" → see cards with difficulty and contentType badges → select tutorial → tutorial host loads YAML
**Happy path assertion:** Difficulty badges render from extension data; contentType determines rendering mode in host
**Failure variants:**
- Tutorial manifest missing tutorial extension — filtered out, not shown
- Content location null — error message in tutorial host

### Scenario: Mixed catalog with playbook and tutorial manifests
**Journey:** Load catalog with 2 playbook-only and 2 tutorial manifests → all 4 visible → filter to tutorials → 2 visible → clear filter → 4 visible → search by voice command text → matches playbook with intentPatterns
**Happy path assertion:** Extension-based filtering works; search spans all manifest fields
**Failure variants:**
- Manifest with neither playbook nor tutorial extension — renders with identity.name, no badges

## API Shape Tests

| Interface | Method/Endpoint | Contract to verify |
|-----------|----------------|-------------------|
| `PlaybookExtensionSchema` | `.parse(data)` | Returns typed `PlaybookExtension`; rejects invalid data |
| `TutorialExtensionSchema` | `.parse(data)` | Returns typed `TutorialExtension`; rejects invalid data |
| `getPlaybookExtension(m)` | Function | Returns `PlaybookExtension \| null` |
| `getTutorialExtension(m)` | Function | Returns `TutorialExtension \| null` |
| `PagesManifestCatalog` | `manifests` property | Accepts `PluginManifest[]` |
| `PagesManifestCatalog` | `manifest-select` event | Fires `CustomEvent<{ name: string }>` |
| `PagesTutorialHost` | `registry` property | Accepts `PluginManifest[]` (was `TutorialDescriptor[]`) |
| `PlaybookExtension.from(m)` | Static method (Java) | Returns `PlaybookExtension` or null |
| `TutorialExtension.from(m)` | Static method (Java) | Returns `TutorialExtension` or null |
| `PluginManifest` record (Java) | `extensions()` accessor | Returns `Map<String, Map<String, Object>>` or null |

## Test Organization

**File structure:**
- `yaml-core/src/manifest/__tests__/extensions.test.ts` → extension schemas, accessors — covers sections 2, 4
- `yaml-core/src/manifest/__tests__/schema-validation.test.ts` → updated CI schema drift — covers section 5
- `pages-aria/src/manifest-catalog/manifest-catalog.test.ts` → unified component — covers section 6
- `pages-aria/src/tutorial/tutorial-host.test.ts` → updated host tests — covers section 7
- `plugin-manifest-api/.../PluginManifestExtensionsTest.java` → Java records, accessors — covers section 8

**Naming convention:** Sentence-form test names following existing pattern: `it('renders trigger type badges from extensions.playbook.triggerType', ...)`

**Test data theme:** Financial trading domain (consistent with existing `flash-crash-response`, `risk-escalation`, `strategy-evaluation` fixtures in current playbook catalog tests). Tutorial fixtures use architecture/platform learning theme (consistent with existing `arch-tutorial` fixture).

## Risk-Weighted Priorities

| Area | Risk | Investment | Rationale |
|------|------|------------|-----------|
| Extension schema validation | High | High | Schema is the contract; incorrect validation corrupts all downstream consumers |
| Field mapping accuracy | High | High | Wrong mapping silently loses data; every old field must appear in correct manifest location |
| Typed accessor null safety | Medium | Medium | Null returns on missing extensions are the primary consumer interaction — must be reliable |
| CI schema drift detection | High | Medium | Extensions added to Zod but not Java (or vice versa) breaks cross-repo parity |
| Unified component rendering | Medium | Medium | Rendering regressions are visible but not data-corrupting |
| Tutorial host content type routing | Medium | Medium | Wrong contentType → wrong rendering mode; user-visible but not silent |
| Backward compatibility | High | Low | Manifests without extensions must still work — one test proves it |
| Unknown extension passthrough | Low | Low | Open-world design; one test proves unknown extensions are preserved |
