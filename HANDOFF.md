# HANDOFF — casehub-platform

## Last Session

Completed 7 issues from epic #1197 (provider coverage), deferred 2:

**Completed:**
- #1195 — `category` field on `AuthenticationProviderDescriptor` (messaging, commerce, travel, location, mobile, development, general)
- #1196 — `iconUrl` field on descriptor (nullable, convention-based fallback)
- #1188 — LinkedIn OAuth provider definition (standard OIDC)
- #1192 — Build-time validation tests for all provider definitions (required fields, endpoint URLs, identity mapping, credential schemas)
- #1193 — `CredentialField` record and `credentialSchema` list on descriptor; all 8 non-OAuth providers declare typed credential forms
- #1186 — Microsoft OAuth provider definition (Entra ID v2.0, Graph API identity, multi-tenant)
- #1190 — IRC server credential provider (5-field credential schema, `server-credential` type)

**Deferred:**
- #1191 — Decentralise provider definitions: requires cross-repo slot (platform + connectors). Google OAuth has no single connector owner; LinkedIn has no connector.
- #1187 — Apple OAuth: hardcoded `AppleAuthenticationProvider` already exists; JSON definition blocked on JWT client secret framework support.

**Review finding fixed:** `AuthnSpringAutoConfiguration` was missing `category`, `iconUrl`, and `credentialSchema` mapping — now mirrors `AuthnBeans`.

Provider count: 14 (5 OAuth: google, github, slack, discord, linkedin, microsoft; 9 non-OAuth: telegram, twilio, numbrrs, dial, amadeus, google-maps, amazon, shopify, irc).

## Immediate Next Step

#1194 — oauth-client-credentials-flow (M/High). Framework extension: `ConfigurableOAuthAuthenticationProvider` currently supports only authorization code flow. Client credentials is machine-to-machine with no user interaction — needs different entry point, token lifecycle, and storage semantics. Fresh session recommended.

## Queue Order

#1194 (M/High), then #1189 (Signal webhook provider, M/High). Two items remain after those.

## Cross-Module

- #1109 blocked: depends on slot 236 landing ReflexEvaluator, ReflexDecision, AgentEvent.ReflexResolved, TraceRecord, AgentSession.inject()
- casehub-pages needs to read `credentialSchema` from `listProviders()` to render typed credential forms
- casehub-pages needs `category` to group the provider list with section headers
- #1201 (direct Claude backend for the agent provider, M/Med) filed 2026-12-22 from the neocortex cognitive TCK work (casehubio/neocortex#1418) and added at the end of the queue, cut from main. The kit moves onto the agent provider and needs the model to be sent only the caller's text: the only Claude agent backend starts the CLI, which was charged 71,894 input tokens for a one-letter prompt against 9 on a direct Vertex call. It gates the kit's first real-model run on that route, so it is the item to pull forward when that run is near. No platform code was changed and no branch created.

## References

- `.notes/.plan` — 7 done items pending landing, #1194 is next active
- Epic #1197 — full provider coverage roadmap
- Diary: `docs/blog/2026-12-22-mdp02-enriching-provider-descriptors.md`
