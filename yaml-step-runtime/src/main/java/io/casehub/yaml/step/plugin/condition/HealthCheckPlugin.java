package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Result;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

@Plugin(value = "health-check", description = "Checks that an HTTP endpoint returns a 2xx status",
        capability = "condition-probes")
public record HealthCheckPlugin(
        @Required String url,
        @Optional String method,
        @Optional String timeout) {

    public HealthCheckPlugin {
        if (method == null) method = "GET";
    }

    @Execute
    public Result run() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .method(method.toUpperCase(java.util.Locale.ROOT),
                            HttpRequest.BodyPublishers.noBody());
            if (timeout != null) {
                reqBuilder.timeout(io.casehub.yaml.core.orchestration.DurationParser.parseOrNull(timeout));
            }
            HttpResponse<String> response = client.send(reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return Result.of(Map.of("satisfied", true, "statusCode", status));
            }
            return Result.failed("Health check returned HTTP " + status);
        } catch (Exception e) {
            return Result.failed("Health check failed: " + e.getMessage());
        }
    }
}
