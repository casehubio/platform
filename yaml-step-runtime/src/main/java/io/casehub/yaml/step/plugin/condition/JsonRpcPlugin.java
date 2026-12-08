package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Map;

@Plugin(value = "json-rpc", description = "Performs a JSON-RPC 2.0 call over TCP and checks for a valid response",
        capability = "condition-probes")
public record JsonRpcPlugin(
        @Required String host,
        @Required Integer port,
        @Required String method,
        @Optional Object params,
        @Optional Integer timeout) {

    public JsonRpcPlugin {
        if (timeout == null) timeout = 5000;
    }

    @Execute
    public Result run() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeout);
            socket.setSoTimeout(timeout);
            var writer = new PrintWriter(socket.getOutputStream(), true);
            var reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String paramsJson = params != null ? toJson(params) : "null";
            String request = "{\"jsonrpc\":\"2.0\",\"method\":\"" + method
                             + "\",\"params\":" + paramsJson + ",\"id\":1}";
            writer.println(request);

            String response = reader.readLine();
            if (response == null) {
                return Result.failed("No response from JSON-RPC server");
            }
            if (response.contains("\"error\"")) {
                return Result.failed("JSON-RPC error: " + response);
            }
            return Result.of(Map.of("satisfied", true, "response", response));
        } catch (Exception e) {
            return Result.failed("JSON-RPC call failed: " + e.getMessage());
        }
    }

    private String toJson(Object value) {
        if (value instanceof Map<?, ?> map) {
            var sb = new StringBuilder("{");
            var it = map.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                sb.append("\"").append(escapeJson(String.valueOf(entry.getKey()))).append("\":").append(toJson(entry.getValue()));
                if (it.hasNext()) {sb.append(",");}
            }
            return sb.append("}").toString();
        }
        if (value instanceof Iterable<?> list) {
            var sb = new StringBuilder("[");
            var it = list.iterator();
            while (it.hasNext()) {
                sb.append(toJson(it.next()));
                if (it.hasNext()) {sb.append(",");}
            }
            return sb.append("]").toString();
        }
        if (value instanceof String s) {return "\"" + escapeJson(s) + "\"";}
        if (value instanceof Number || value instanceof Boolean) {return value.toString();}
        return "null";
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

}
