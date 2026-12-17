# Multi-Credential Per Provider — Design Spec

## Problem

The credential system enforces a 1:1 relationship between a user and a provider's
credentials. `StaticCredentialStore.find(actorId, provider, tenancyId)` returns
`Optional<StaticCredentialRecord>` — singular. `JpaStaticCredentialStore.store()`
deletes any existing active credential for `(actorId, provider, tenancyId)` before
persisting a new one. A system with N users where each user has M accounts for
the same provider cannot represent that relationship.

The OAuth path (`ServiceConnectionProvider`) already takes `actorId` and handles
per-user tokens — that side works. The problem is confined to static credentials
(API keys, tokens) stored via `StaticCredentialStore`.

## Design

### Model

All connected credentials for a provider are simultaneously live. One is marked
as the default. First stored becomes default implicitly. The user can change
which credential is default explicitly.

Callers that don't specify a credential name get the default. Callers that name
a specific credential get that one.

### Data Model Changes

`StaticCredentialRecord` gains two fields:

| Field | Type | Required | Default |
|-------|------|----------|---------|
| `name` | String | yes | `"default"` |
| `isDefault` | boolean | yes | `true` |

The store key widens from `(actorId, provider, tenancyId)` to
`(actorId, provider, tenancyId, name)`.

### JPA Entity Changes

`StaticCredentialEntity` gains:

| Column | Type | Constraints |
|--------|------|-------------|
| `name` | VARCHAR(255) | NOT NULL DEFAULT 'default' |
| `is_default` | BOOLEAN | NOT NULL DEFAULT true |

Unique constraint changes from `(actor_id, provider, tenancy_id)` on active rows
to `(actor_id, provider, tenancy_id, name)`. A partial unique index ensures at
most one default per `(actor_id, provider, tenancy_id)` where `is_default = true`.

Migration backfills existing rows with `name = 'default'`, `is_default = true`.

### SPI Changes — `StaticCredentialStore`

Existing methods — semantics updated, signatures preserved:

| Method | Change |
|--------|--------|
| `store(StaticCredentialRecord)` | Upserts by `(actorId, provider, tenancyId, name)` instead of delete-all-then-insert. If the record's `isDefault` is true, clears `isDefault` on sibling credentials for that `(actorId, provider, tenancyId)`. |
| `find(actorId, provider, tenancyId)` | Returns the **default** credential. Backward compatible. |
| `findAll(actorId, tenancyId)` | Unchanged — already returns a list. |
| `delete(actorId, provider, tenancyId)` | Deletes **all** credentials for that provider. Preserves existing cleanup semantics. |
| `rotate(actorId, provider, tenancyId, newCredential)` | Rotates the **default** credential. Backward compatible. |
| `revoke(actorId, provider, tenancyId)` | Revokes **all** credentials for that provider. |

New methods:

| Method | Returns | Description |
|--------|---------|-------------|
| `findByName(actorId, provider, tenancyId, name)` | `Optional<StaticCredentialRecord>` | Resolve a specific named credential |
| `findAllForProvider(actorId, provider, tenancyId)` | `List<StaticCredentialRecord>` | All credentials for one provider |
| `deleteByName(actorId, provider, tenancyId, name)` | void | Delete a specific credential. If the deleted one was default, the oldest remaining credential becomes default. |
| `setDefault(actorId, provider, tenancyId, name)` | void | Marks the named credential as default, clears the flag on siblings. |

### Resolution Layer Changes

`AgentCredentialResolver` gains an overload:

```java
CredentialResolutionResult resolve(String provider, String actorId,
                                    String tenancyId, String credentialName);
```

The existing `resolve(provider, actorId, tenancyId)` resolves the default.
The new overload passes `credentialName` to `StaticCredentialStore.findByName()`.
OAuth resolution is unaffected — the name discriminator applies only to static
credentials.

`ResolvedCredential.StaticCredential` gains a `name` field so callers know which
credential they received.

`CredentialAvailability` gains `name` (String) and `isDefault` (boolean) so
`listAvailable()` can enumerate all credentials per provider.

### What Does Not Change

| Component | Why |
|-----------|-----|
| `ProviderConfigStore` / `ProviderCredentials` | App-level OAuth credentials (clientId, clientSecret) — per-deployment, not per-user. |
| `ProviderCredentialFacade` / `ProviderCredentialFacadeCore` | Config-backed endpoint credentials keyed by arbitrary `credentialRef`. Already flexible. |
| `LlmCredentialStore` | Keyed by `(tenancyId, credentialRef)` with free-form ref. Already supports multiple. |
| `CredentialResolver` / `DefaultCredentialResolver` | Config namespace credentials. Different concern entirely. |
| OAuth path (`ServiceConnectionProvider`) | Already per-user via `actorId`. |

### Implementation Targets

| Module | Files |
|--------|-------|
| `platform-api` | `StaticCredentialRecord`, `StaticCredentialStore`, `AgentCredentialResolver`, `ResolvedCredential`, `CredentialAvailability` |
| `authn-social-jpa-common` | `StaticCredentialEntity` |
| `authn-social-jpa` | `JpaStaticCredentialStore`, Flyway migration |
| `authn-social-spring-jpa` | `SpringStaticCredentialStore`, `StaticCredentialRepository` |
| `platform-core` | `AgentCredentialResolverCore` |

### Migration Safety

- Additive columns with defaults — no data loss
- Existing rows backfilled with `name = 'default'`, `is_default = true`
- All existing callers using `find(actorId, provider, tenancyId)` continue to
  work unchanged — they get the default credential

## Out of Scope

- Agent config manifest `credentialName` field (follow-on)
- UI changes to show/manage multiple credentials per provider (follow-on)
- Purpose-binding / credential tagging (future, if demand emerges)
- Name-qualified `rotate` and `revoke` (follow-on)

## References

- `platform-api/src/main/java/io/casehub/platform/api/authn/StaticCredentialStore.java` — current SPI
- `platform-api/src/main/java/io/casehub/platform/api/authn/StaticCredentialRecord.java` — current record
- `platform-api/src/main/java/io/casehub/platform/api/credentials/AgentCredentialResolver.java` — resolution SPI
- `platform-api/src/main/java/io/casehub/platform/api/credentials/ResolvedCredential.java` — resolution result types
- `platform-api/src/main/java/io/casehub/platform/api/credentials/CredentialAvailability.java` — availability record
- `authn-social-jpa-common/src/main/java/io/casehub/platform/authn/social/jpa/StaticCredentialEntity.java` — JPA entity
- `authn-social-jpa/src/main/java/io/casehub/platform/authn/social/jpa/JpaStaticCredentialStore.java` — Quarkus JPA impl
- `authn-social-spring-jpa/src/main/java/io/casehub/platform/authn/social/spring/jpa/SpringStaticCredentialStore.java` — Spring JPA impl
- `platform-core/src/main/java/io/casehub/platform/credentials/AgentCredentialResolverCore.java` — resolution impl
