# HANDOFF — casehub-platform

## Last Session

Implemented JWT client secret support (#1198) and removed the hardcoded Apple provider (#1199).

**#1198 — JWT client secret support (done):**
- `ClientSecretStrategy` interface with `StaticClientSecret` and `JwtClientSecret` implementations
- ES256 signing with DER↔P1363 conversion, SEC1/PKCS#8 PEM loading, zero external deps
- `ProviderDefinition.clientSecret()` delegates to strategy — all callers (verify, refresh, seed, runtime reconfig) get the right value transparently
- `ProviderDescriptor` gains `clientSecretStrategy` field for JSON definitions
- `merge()` extended with `privateKey`/`teamId`/`keyId` from external config
- AuthnBeans and Spring auto-config build JWT-aware refresh configs for providers declaring `clientSecretStrategy`

**#1199 — Remove hardcoded Apple provider (done):**
- `extractIdentity()` now parses ID token claims when `identityEndpoint` is null
- `additionalAuthParams` map on `ProviderDescriptor`/`ProviderDefinition` for auth params like `response_mode=form_post`
- Created `apple.json` — Apple is now one of 7 JSON-driven providers
- Deleted `AppleAuthenticationProvider` and all hardcoded wiring. Net -162 lines.

**Review finding fixed:** `onProviderConfigChanged()` in both Quarkus and Spring was calling the 5-arg `merge()` — JWT providers would throw on runtime credential changes. Fixed to pass JWT config params.

Provider count: 15 (7 OAuth: google, github, slack, discord, linkedin, microsoft, apple; 8 non-OAuth: telegram, twilio, numbrrs, dial, amadeus, google-maps, amazon, shopify, irc).

## Immediate Next Step

#1201 — direct-claude-agent-backend (M/Med, from main). Direct Claude Messages API backend for the agent provider. The user wants to work the deferred items first, then do #1201.

**Deferred items to work before #1201:**
- manual-option-flow (S/Med) — deferred via move-on gate
- json-schema-step-validation (M/Med) — deferred via move-on gate

## Queue Order

Deferred items first (manual-option-flow, json-schema-step-validation), then #1201 (from main).

## Cross-Module

- casehub-pages needs `credentialSchema` from `listProviders()` to render typed credential forms
- casehub-pages needs `category` to group the provider list with section headers
- #1201 gates the neocortex cognitive TCK's first real-model run on the agent provider route
- Spring integration test has pre-existing failure (FlowStateStore bean missing from #1189 provisioning work)

## References

- `.notes/.plan` — #1198 and #1199 done on branch, #1201 active
- Epic #1197 — full provider coverage roadmap
- Diary: `docs/blog/2026-12-22-mdp04-jwt-client-secret-strategy.md`
- Spec: `docs/specs/issue-1198-jwt-client-secret/2026-12-22-jwt-client-secret-design.md`
