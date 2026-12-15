package io.casehub.platform.authn.social;

public record TokenMapping(
        String accessToken,
        String refreshToken,
        String idToken,
        String expiresIn,
        String tokenType,
        String scope
) {
    public static final TokenMapping DEFAULT = new TokenMapping(
            "access_token", "refresh_token", "id_token", "expires_in", "token_type", "scope");
}
