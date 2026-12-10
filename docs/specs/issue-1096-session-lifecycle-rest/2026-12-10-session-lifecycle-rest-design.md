# Session Lifecycle REST Endpoints Design

**Issue:** casehubio/platform#1096
**Date:** 2026-12-10
**Status:** Draft

## Problem

`SessionManagerCore` has three public methods — `createSession(AuthenticationResult)`,
`refreshSession(refreshToken)`, `revokeSession(sessionId)` — but none are exposed
over REST. Browser-first auth flows cannot complete: the OAuth callback
(`SocialAuthEndpointCore.callback()`) returns `AuthenticationResult`, not a
`TokenPair`. The browser has no path from authentication to a JWT.

The same gap exists for WebAuthn authentication and password login — all
verification flows return `AuthenticationResult` via `AuthenticationRouter.verify()`,
with no REST surface to exchange that for session tokens.

## Design

### SessionEndpointCore

A new `@McpDomain("session")` POJO in `authn-core` that composes
`AuthenticationRouter` and `SessionManagerCore`. The graphql-generator APT
generates REST and GraphQL surfaces from it.

```java
@McpDomain("session")
public class SessionEndpointCore {

    private final AuthenticationRouter authenticationRouter;
    private final SessionManagerCore  sessionManager;

    public SessionEndpointCore(AuthenticationRouter authenticationRouter,
                               SessionManagerCore sessionManager) {
        this.authenticationRouter = authenticationRouter;
        this.sessionManager       = sessionManager;
    }

    @PlatformMutation("Authenticate and create a session")
    public TokenPair create(String method, String challengeId,
                            Map<String, Object> data) {
        var result = authenticationRouter.verify(method, challengeId, data);
        return sessionManager.createSession(result);
    }

    @PlatformMutation("Refresh a session using a refresh token")
    public TokenPair refresh(String refreshToken) {
        return sessionManager.refreshSession(refreshToken);
    }

    @PlatformMutation("Revoke a session")
    @RestMethod(HttpMethod.DELETE)
    public void revoke(@PathParam String sessionId,
                       @ContextParam("actorId") String actorId,
                       @ContextParam("tenancyId") String tenancyId) {
        sessionManager.revokeSession(sessionId);
    }

    @PlatformMutation("Revoke all sessions for the current user")
    @RestMethod(HttpMethod.DELETE)
    public void revokeAll(@ContextParam("actorId") String actorId,
                          @ContextParam("tenancyId") String tenancyId) {
        sessionManager.revokeByActorId(actorId, tenancyId);
    }
}
```

### Authentication Requirements

| Method | Authenticated? | Why |
|--------|---------------|-----|
| `create` | No | This IS the login — the challenge + data are the credentials |
| `refresh` | No | The refresh token is the credential; the access token may be expired |
| `revoke` | Yes | Must prove identity to revoke a session |
| `revokeAll` | Yes | Must prove identity to revoke all sessions |

### Generated REST Surface

The graphql-generator APT produces from `@McpDomain("session")`:

| Generated endpoint | HTTP | Input | Output |
|--------------------|------|-------|--------|
| `POST /api/session/create` | POST | `{method, challengeId, data}` | `TokenPair` |
| `POST /api/session/refresh` | POST | `{refreshToken}` | `TokenPair` |
| `DELETE /api/session/{sessionId}` | DELETE | path: sessionId | 204 |
| `DELETE /api/session` | DELETE | (from principal) | 204 |

### Browser OAuth Flow (SPA pattern)

```
1. POST /api/social-auth/{provider}/authorize
   → ChallengeResponse {challengeId, redirectUrl, expiresAt}

2. Browser redirects to provider (Google, GitHub, etc.)

3. Provider redirects back to SPA route with code + state

4. POST /api/session/create
   {method: "google", challengeId: "<state>", data: {code: "<code>"}}
   → TokenPair {accessToken, refreshToken, expiresInSeconds}
```

The browser stores the `TokenPair` and uses the JWT for subsequent API calls.
When the access token expires, the browser calls `POST /api/session/refresh`
with the refresh token.

### Browser WebAuthn Login Flow

```
1. POST /api/webauthn/authenticate-options  (or similar initiate endpoint)
   → ChallengeResponse {challengeId, publicKeyOptions}

2. Browser calls navigator.credentials.get() with the options

3. POST /api/session/create
   {method: "webauthn", challengeId: "<id>", data: {<assertion>}}
   → TokenPair {accessToken, refreshToken, expiresInSeconds}
```

### Security Properties

- **AuthenticationResult never leaves the server.** The browser sends
  method + challengeId + data; the server verifies internally and returns
  only opaque tokens. No principal IDs, groups, or tenancy information
  are exposed in the create request or response (except as encoded in the
  JWT, which is signed and tamper-evident).

- **Challenge consumption is one-time.** `AuthenticationRouter.verify()`
  calls `challengeStore.consume(challengeId)`, which is single-use. A
  challenge cannot be replayed against both the old `callback()` endpoint
  and the new `session/create` endpoint.

- **Session revoke does not enforce ownership.** `revokeSession(sessionId)`
  deletes without checking that the caller owns the session. Session IDs are
  UUIDs (unguessable), so this is safe against enumeration. The `@ContextParam`
  annotations on `revoke` are for future ownership enforcement if needed — the
  current implementation matches `SessionManagerCore`'s existing contract.

- **Refresh token rotation with family-based replay detection.**
  `SessionManagerCore.refreshSession()` already implements this — consuming
  the old token, issuing a new one in the same family, and revoking the
  entire family on reuse detection.

### What Does NOT Change

- `SocialAuthEndpointCore.callback()` — still returns `AuthenticationResult`
  for CDI callers, MCP tools, and account-linking flows
- `WebAuthnEndpointCore.registerComplete()` — still returns
  `AuthenticationResult` for credential registration (not login)
- `AuthenticationRouterCore` — untouched
- `SessionManagerCore` — untouched
- All store SPIs (`SessionStore`, `RefreshTokenStore`, `ChallengeStore`) — untouched

### Module Changes

**authn-core** (casehub-platform-authn-core):
- Add `SessionEndpointCore.java` — the POJO

**authn** (casehub-platform-authn):
- Add `@Produces SessionEndpointCore` to `AuthnBeans` — wired from existing
  `AuthenticationRouterCore` and `SessionManagerCore` beans

**authn-spring** (casehub-platform-authn-spring):
- Add `@Bean SessionEndpointCore` — mirrors Quarkus wiring. The
  graphql-spring-generator generates Spring controllers from the same
  `@McpDomain("session")`.

### Testing

- **Unit test:** `SessionEndpointCoreTest` — verify `create()` calls
  `authenticationRouter.verify()` then `sessionManager.createSession()` and
  returns the `TokenPair`. Verify `refresh()` delegates. Verify `revoke()`
  and `revokeAll()` delegate.
- **Error cases:** Invalid challenge → `InvalidChallengeException`. Expired
  challenge → `InvalidChallengeException`. Invalid refresh token →
  `InvalidCredentialException`. Refresh token reuse → family revoked.
- **Generated endpoint verification:** Confirm graphql-generator produces
  the expected REST paths from `@McpDomain("session")`.

## References

- `SessionManagerCore.java` (authn-core) — session lifecycle methods
- `AuthenticationRouterCore.java` (authn-core) — challenge-response verification
- `SocialAuthEndpointCore.java` (authn-core) — existing `@McpDomain("social-auth")` pattern
- `WebAuthnEndpointCore.java` (authn-core) — existing `@McpDomain("webauthn")` pattern
- `AuthenticationResult.java` (platform-api) — server-side auth result record
- `TokenPair.java` (platform-api) — JWT + refresh token response
- `AuthnBeans.java` (authn) — CDI wiring for all authn components
- casehubio/platform#1100 — parent epic: auth UI integration
- casehubio/casehub-pages#790 — pages auth UI migration
- casehubio/casehub-pages#791 — pages auth controller (blocked on this)
- casehubio/casehub-pages#792 — pages session bridge (blocked on this)
