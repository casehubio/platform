package io.casehub.platform.authn.social;

import java.util.Map;

public interface OAuthHttpClient {
    OAuthTokenResponse exchangeCode(String tokenEndpoint, Map<String, String> params);

    default Map<String, Object> exchangeCodeRaw(String tokenEndpoint, Map<String, String> params) {
        throw new UnsupportedOperationException("Raw token exchange not supported");
    }

    Map<String, Object> fetchUserInfo(String userInfoEndpoint, String accessToken);

    default Object fetchRaw(String endpoint, String accessToken) {
        return fetchUserInfo(endpoint, accessToken);
    }

}
