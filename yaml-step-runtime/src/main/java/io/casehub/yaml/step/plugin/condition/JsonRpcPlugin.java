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
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.util.Map;

@Plugin(value = "json-rpc", description = "Performs a JSON-RPC 2.0 call over TCP or Unix domain socket and checks for a valid response",
        capability = "condition-probes")
public record JsonRpcPlugin(
        @Optional String host,
        @Optional Integer port,
        @Optional String socket,
        @Required String method,
        @Optional Object params,
        @Optional Integer timeout) {

    public JsonRpcPlugin {
        if (timeout == null) timeout = 5000;
        boolean hasTcp = host != null || port != null;
        boolean hasSocket = socket != null;
        if (hasTcp && hasSocket) {
            throw new IllegalArgumentException(
                    "json-rpc: 'host'/'port' and 'socket' are mutually exclusive");
        }
        if (!hasTcp && !hasSocket) {
            throw new IllegalArgumentException(
                    "json-rpc: either 'host'/'port' or 'socket' must be specified");
        }
        if (hasTcp && (host == null || port == null)) {
            throw new IllegalArgumentException(
                    "json-rpc: both 'host' and 'port' are required for TCP connections");
        }
    }

    @Execute
    public Result run() {
        if (socket != null) {
            return runUnixSocket();
        }
        return runTcp();
    }

    private Result runTcp() {
        try (Socket sock = new Socket()) {
            sock.connect(new InetSocketAddress(host, port), timeout);
            sock.setSoTimeout(timeout);
            var writer = new PrintWriter(sock.getOutputStream(), true);
            var reader = new BufferedReader(new InputStreamReader(sock.getInputStream()));
            return sendAndReceive(writer, reader);
        } catch (Exception e) {
            return Result.failed("JSON-RPC call failed: " + e.getMessage());
        }
    }

    private Result runUnixSocket() {
        var executor = java.util.concurrent.Executors.newSingleThreadExecutor();
        var future   = executor.submit(this::runUnixSocketBlocking);
        try {
            return future.get(timeout, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            future.cancel(true);
            return Result.failed("JSON-RPC call failed: timed out after " + timeout + "ms");
        } catch (java.util.concurrent.ExecutionException e) {
            return Result.failed("JSON-RPC call failed: " + e.getCause().getMessage());
        } catch (Exception e) {
            return Result.failed("JSON-RPC call failed: " + e.getMessage());
        } finally {
            executor.shutdownNow();
        }
    }

    private Result runUnixSocketBlocking() {
        try (SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
            channel.connect(UnixDomainSocketAddress.of(socket));
            var writer = new PrintWriter(Channels.newOutputStream(channel), true);
            var reader = new BufferedReader(new InputStreamReader(Channels.newInputStream(channel)));
            return sendAndReceive(writer, reader);
        } catch (Exception e) {
            return Result.failed("JSON-RPC call failed: " + e.getMessage());
        }
    }


    private Result sendAndReceive(PrintWriter writer, BufferedReader reader) throws java.io.IOException {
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
