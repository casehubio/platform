package io.casehub.platform.authn;

import io.casehub.platform.api.authn.AuthenticationRouter;
import io.casehub.platform.api.authn.TokenPair;
import io.casehub.platform.api.mcp.ContextParam;
import io.casehub.platform.api.mcp.HttpMethod;
import io.casehub.platform.api.mcp.McpDomain;
import io.casehub.platform.api.mcp.PathParam;
import io.casehub.platform.api.mcp.PlatformMutation;
import io.casehub.platform.api.mcp.RestMethod;

import java.util.Map;

@McpDomain("session")
public class SessionEndpointCore {

    private final AuthenticationRouter authenticationRouter;
    private final SessionManagerCore   sessionManager;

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
