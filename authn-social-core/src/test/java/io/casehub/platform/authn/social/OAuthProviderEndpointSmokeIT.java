package io.casehub.platform.authn.social;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthProviderEndpointSmokeIT {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @TestFactory
    Collection<DynamicTest> allDiscoveredProvidersHaveReachableEndpoints() {
        var providers = OAuthProviderDefinitionLoader.discoverAll(
                Thread.currentThread().getContextClassLoader());
        var tests = new ArrayList<DynamicTest>();

        for (var provider : providers) {
            var method = provider.method();

            tests.add(DynamicTest.dynamicTest(
                    method + " — authorization endpoint reachable",
                    () -> assertEndpointReachable(provider.authorizationEndpoint(), method, 200, 301, 302, 403)));

            tests.add(DynamicTest.dynamicTest(
                    method + " — token endpoint accepts POST",
                    () -> assertTokenEndpointReal(provider.tokenEndpoint(), method)));

            tests.add(DynamicTest.dynamicTest(
                    method + " — identity endpoint rejects unauthenticated",
                    () -> assertEndpointReachable(provider.identityEndpoint(), method, 401, 403)));
        }

        return tests;
    }

    private void assertEndpointReachable(String url, String provider, int... expectedStatuses) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .method("GET", HttpRequest.BodyPublishers.noBody())
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "casehub-smoke-test")
                .build();

        var response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode())
                .as("%s endpoint %s returned unexpected status", provider, url)
                .isIn(box(expectedStatuses));
    }

    private void assertTokenEndpointReal(String url, String provider) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=authorization_code&code=invalid"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("User-Agent", "casehub-smoke-test")
                .build();

        var response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode())
                .as("%s token endpoint %s — expected auth error, not 404/5xx", provider, url)
                .isIn(400, 401, 403);
    }

    private static Integer[] box(int... values) {
        var result = new Integer[values.length];
        for (int i = 0; i < values.length; i++) result[i] = values[i];
        return result;
    }
}
