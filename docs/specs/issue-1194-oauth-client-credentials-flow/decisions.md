# Design Decisions — OAuth Client Credentials Flow (issue-1194)

## D1: AppCredentialProvider in api.credentials, not api.authn

**Decision:** `AppCredentialProvider` is placed in `io.casehub.platform.api.credentials`.

**Rationale:** `api.authn` contains identity/token primitives (`OAuthTokenStore`, `OAuthTokenRecord`, `ProviderConfigStore`, `ServiceAccessToken`). `api.credentials` contains the resolution layer (`AgentCredentialResolver`, `CredentialAvailability`, `CredentialResolutionResult`, `ResolvedCredential`). `AppCredentialProvider` is a resolution SPI — agents call it to get application tokens — not an authentication primitive. Placing it in `api.credentials` preserves the existing package-level separation.

## D2: OAuthTokenRecord compact constructor guards the "app" name

**Decision:** The `"app"` reserved name check lives in `OAuthTokenRecord`'s compact constructor, not in a separate `storeGuarded()` default method on `OAuthTokenStore`.

**Rationale:** `storeGuarded()` is opt-in — all existing call sites use `store()` directly and would remain unprotected. The compact constructor fires for every `OAuthTokenRecord` construction regardless of which store method is called. This is consistent with the existing non-null checks for `actorId`, `tenancyId`, and `provider` already in the compact constructor. Data invariants belong in the data class, not in a store wrapper.

## D3: AgentCredentialResolverCore constructor break — no compat overload

**Decision:** `AppCredentialProvider` is a mandatory constructor parameter. No backward-compatible overload is provided.

**Rationale:** A compat overload would silently inject `NoOpAppCredentialProvider`, hiding the fact that the caller has not been updated. The break forces every call site to be explicit. `AgentCredentialResolverCoreTest` passes a stub; CDI wiring injects the real bean. The migration is mechanical.

## D4: ClientCredentialsTokenManager receives List<ProviderDescriptor> directly

**Decision:** `ClientCredentialsTokenManager` is injected with the list of `ProviderDescriptor`s from `discoverAll()` at construction time. It does NOT receive this data via `ConfigurableOAuthAuthenticationProvider.ProviderDefinition`.

**Rationale:** `ProviderDefinition` is an auth code flow class — it carries client_id, client_secret, redirect_uri, identity mapping, and scopes needed for the authorization code flow. Client credentials metadata (`ClientCredentialsDescriptor`) has nothing to do with that flow. Routing through `ProviderDefinition` would add fields to it that are only relevant to `ClientCredentialsTokenManager`, creating a dependency that doesn't belong. Injecting the descriptors list directly keeps the separation clean and leaves `ProviderDefinition` unchanged.

## D5: Two-table JPA approach for per-tenant provider config

**Decision:** A separate `authn_provider_config_tenant` table with PK `(provider, tenancy_id)` holds per-tenant overrides. The existing `authn_provider_config` table and its `provider`-only PK are untouched.

**Rationale:** Changing the existing PK to composite requires a destructive migration (DROP CONSTRAINT + new PK). The two-table approach avoids this, leaves the global config lookup path at zero cost (single PK lookup unchanged), and makes the override semantics explicit in the schema. Fall-through from tenant-specific to global is handled in `JpaProviderConfigStore`, not in SQL.

## D6: CompletableFuture sentinel pattern for cache operations

**Decision:** The cache stores `CompletableFuture<CachedAppToken>` values. `ConcurrentHashMap.compute()` runs only the decision logic (return existing, coalesce to in-flight, or create new future); the blocking HTTP POST executes on a separate executor, outside the bin lock.

**Rationale:** `ConcurrentHashMap.compute()` holds a per-bin lock (via `synchronized` on the bin's head node) for the duration of the mapping function. The JDK Javadoc warns the function "should be short and simple, and must not attempt to update any other mappings of this map." Performing blocking I/O inside `compute()` holds this lock for 1–5 seconds, blocking all keys that hash to the same bucket — including unrelated tenants/providers. With a default initial capacity of 16 buckets, collisions are likely.

The CompletableFuture sentinel moves I/O outside the lock while preserving the TOCTOU fix from D6-original: concurrent callers for the same key coalesce onto the same in-flight future (single HTTP POST). The expiry check remains inside `compute()` for atomicity.

## D7: JdkOAuthHttpClient becomes a @DefaultBean CDI bean

**Decision:** `JdkOAuthHttpClient` is annotated `@DefaultBean @ApplicationScoped`, making it a CDI bean that `ClientCredentialsTokenManager` can inject. Applications that need a custom HTTP client (proxied, instrumented) provide an `@ApplicationScoped` bean that displaces the default.

**Rationale:** `ClientCredentialsTokenManager` is a CDI bean and cannot constructor-inject a plain class without a producer. The `@DefaultBean` displacement pattern is already used in this codebase (`NoOpOAuthTokenStore`, `NoOpAppCredentialProvider`) — applying it here is consistent. The alternative (a CDI producer method in `ClientCredentialsTokenManager`) adds indirection with no benefit.

## D8: listAvailable uses clientCredentials != null as capability check

**Decision:** `listAvailable` determines client credentials support by checking `descriptor.clientCredentials() != null`, not `grantTypes.contains("client_credentials")`.

**Rationale:** `grantTypes` defaults to `Set.of("authorization_code")` when null (for backward compatibility with existing provider JSONs). If a provider JSON includes a `clientCredentials` descriptor but omits `grantTypes`, the default masks the capability — `listAvailable` would not list a provider that is fully configured for client credentials. The structural signal (`clientCredentials != null`) is the authoritative capability declaration. `grantTypes` remains informational/documentational but is not the gate for `listAvailable`.
