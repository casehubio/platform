## PagesTutorialHost test — pre-existing failure

**Deviation:** `tutorial-host.test.ts` fails due to unresolved transitive dependency `@casehubio/pages-three-way-viewer`. This failure exists before #844 changes — verified by running the test on the prior commit.
**Ruling:** Test fixtures and assertions migrated to PluginManifest format. Test will pass once the transitive dependency is resolved. Not blocking — the failure is pre-existing and unrelated to #844.
**Rationale:** The dependency resolution issue is in `playbook-controller.ts` → `@casehubio/pages-three-way-viewer`, not in any code this issue touches.

## Schema parity — nullable vs optional extensions field

**Deviation:** Java victools generates `"type": ["object", "null"]` for the extensions field (nullable), while Zod generates `"type": "object"` (optional but non-nullable). CI drift test fails on the mismatch.
**Ruling:** Removed `extensions` from the Java NULLABLE_FIELDS set. Both sides now generate `"type": "object"`. The field is optional (omittable) in both — nullable vs optional is a framework distinction, not a semantic one. The `required` array (stripped by normalization) controls presence.
**Rationale:** The schema parity contract is about structural equivalence after normalization. Both representations mean "field can be absent, when present it's an object."

## Pages branch created manually

**Deviation:** The work pipeline created the feature branch in platform but not in pages. The issue (#844) targets pages and the plan requires changes in both repos.
**Ruling:** Created `issue-844-migrate-catalog-to-manifest` branch in pages manually via `git checkout -b`.
**Rationale:** The work pipeline's multi-repo branch creation didn't cover the pages repo for this issue. Manual creation achieves the same result.
