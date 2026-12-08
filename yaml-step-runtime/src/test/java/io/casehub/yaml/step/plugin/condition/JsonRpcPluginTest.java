package io.casehub.yaml.step.plugin.condition;

import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.MapServiceRegistry;
import io.casehub.yaml.plugin.api.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JsonRpcPluginTest {

    private ServerSocket server;
    private int port;
    private final MapServiceRegistry services = new MapServiceRegistry();

    @BeforeEach
    void startServer() throws Exception {
        server = new ServerSocket(0);
        port = server.getLocalPort();
    }

    @AfterEach
    void stopServer() throws Exception {
        if (server != null) server.close();
    }

    @Test
    void satisfiedOnSuccessResponse() throws Exception {
        startJsonRpcServer("{\"jsonrpc\":\"2.0\",\"result\":\"ok\",\"id\":1}");
        Action action = loadAction();
        Result result = action.execute(
                Map.of("host", "localhost", "port", port, "method", "getStatus"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("satisfied", true);
    }

    @Test
    void failsOnErrorResponse() throws Exception {
        startJsonRpcServer("{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-1,\"message\":\"fail\"},\"id\":1}");
        Action action = loadAction();
        Result result = action.execute(
                Map.of("host", "localhost", "port", port, "method", "getStatus"), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void failsOnConnectionRefused() {
        Action action = loadAction();
        Result result = action.execute(
                Map.of("host", "localhost", "port", 1, "method", "test", "timeout", 500), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void sendsMethodInRequest() throws Exception {
        var received = new String[1];
        Thread serverThread = new Thread(() -> {
            try (Socket client = server.accept();
                 var reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
                 var writer = new PrintWriter(client.getOutputStream(), true)) {
                received[0] = reader.readLine();
                writer.println("{\"jsonrpc\":\"2.0\",\"result\":true,\"id\":1}");
            } catch (Exception ignored) {}
        });
        serverThread.setDaemon(true);
        serverThread.start();

        Action action = loadAction();
        action.execute(Map.of("host", "localhost", "port", port, "method", "doThing"), services);
        serverThread.join(5000);

        assertThat(received[0]).contains("\"method\":\"doThing\"");
    }

    private void startJsonRpcServer(String response) {
        Thread serverThread = new Thread(() -> {
            try (Socket client = server.accept();
                 var reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
                 var writer = new PrintWriter(client.getOutputStream(), true)) {
                reader.readLine();
                writer.println(response);
            } catch (Exception ignored) {}
        });
        serverThread.setDaemon(true);
        serverThread.start();
    }

    private static Action loadAction() {
        try {
            return (Action) Class.forName(
                    "io.casehub.yaml.step.plugin.condition.JsonRpcPluginAction")
                    .getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new AssertionError("APT-generated action not found: " + e, e);
        }
    }
}
