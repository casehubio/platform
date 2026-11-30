package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Result;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Map;

@Plugin(value = "port-check", description = "Checks that a TCP port is listening",
        capability = "condition-probes")
public record PortCheckPlugin(
        @Required Integer port,
        @Optional String host,
        @Optional Integer timeoutMs) {

    public PortCheckPlugin {
        if (host == null) host = "localhost";
        if (timeoutMs == null) timeoutMs = 2000;
    }

    @Execute
    public Result run() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return Result.of(Map.of("satisfied", true, "host", host, "port", port));
        } catch (Exception e) {
            return Result.failed("Port " + port + " on " + host + " is not listening");
        }
    }
}
