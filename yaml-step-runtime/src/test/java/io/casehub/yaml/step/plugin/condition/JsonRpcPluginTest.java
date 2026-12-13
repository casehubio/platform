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
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonRpcPluginTest {

    private ServerSocket server;
    private int port;
    private final MapServiceRegistry services = new MapServiceRegistry();
    private       Path               socketPath;
    private       ServerSocketChannel unixServer;


    @BeforeEach
    void startServer() throws Exception {
        server = new ServerSocket(0);
        port = server.getLocalPort();
    }

    @AfterEach
    void stopServer() throws Exception {
        if (server != null) {server.close();}
        if (unixServer != null) {unixServer.close();}
        if (socketPath != null) {Files.deleteIfExists(socketPath);}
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

    @Test
    void rejectsSocketAndHostTogether() {
        Action action = loadAction();
        var params = Map.<String, Object>of(
                "host", "localhost", "port", 1234,
                "socket", "/tmp/test.sock", "method", "test");
        assertThatThrownBy(() -> action.execute(params, services))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mutually exclusive");
    }

    @Test
    void rejectsMissingSocketAndHost() {
        Action action = loadAction();
        var    params = Map.<String, Object>of("method", "test");
        assertThatThrownBy(() -> action.execute(params, services))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("either");
    }

    @Test
    void satisfiedOnSuccessResponseViaUnixSocket() throws Exception {
        socketPath = Files.createTempFile("jsonrpc-test", ".sock");
        Files.delete(socketPath);
        unixServer = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
        unixServer.bind(UnixDomainSocketAddress.of(socketPath));

        startUnixJsonRpcServer("{\"jsonrpc\":\"2.0\",\"result\":\"ok\",\"id\":1}");

        Action action = loadAction();
        Result result = action.execute(
                Map.of("socket", socketPath.toString(), "method", "getStatus"), services);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).containsEntry("satisfied", true);
    }

    @Test
    void failsOnErrorResponseViaUnixSocket() throws Exception {
        socketPath = Files.createTempFile("jsonrpc-test", ".sock");
        Files.delete(socketPath);
        unixServer = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
        unixServer.bind(UnixDomainSocketAddress.of(socketPath));

        startUnixJsonRpcServer("{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-1,\"message\":\"fail\"},\"id\":1}");

        Action action = loadAction();
        Result result = action.execute(
                Map.of("socket", socketPath.toString(), "method", "getStatus"), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void failsOnUnixSocketConnectionRefused() throws Exception {
        Action action = loadAction();
        Result result = action.execute(
                Map.of("socket", "/tmp/nonexistent-jsonrpc-test.sock", "method", "test", "timeout", 500), services);
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void unix_socket_times_out_when_server_accepts_but_does_not_respond() throws Exception {
        socketPath = Files.createTempFile("jsonrpc-timeout-test", ".sock");
        Files.delete(socketPath);
        unixServer = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
        unixServer.bind(UnixDomainSocketAddress.of(socketPath));

        // Server accepts connection but never writes a response
        Thread serverThread = new Thread(() -> {
            try {
                var client = unixServer.accept();
                Thread.sleep(5000); // hold connection open — longer than test timeout
                client.close();
            } catch (Exception ignored) {}
        });
        serverThread.setDaemon(true);
        serverThread.start();

        Action action = loadAction();
        long   start  = System.currentTimeMillis();
        Result result = action.execute(
                Map.of("socket", socketPath.toString(), "method", "test", "timeout", 300), services);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(result.isSuccess()).isFalse();
        assertThat(elapsed).isLessThan(2000); // must time out well before server's 5s hold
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

    private void startUnixJsonRpcServer(String response) {
        Thread serverThread = new Thread(() -> {
            try (var client = unixServer.accept();
                 var reader = new BufferedReader(new InputStreamReader(Channels.newInputStream(client)));
                 var writer = new PrintWriter(Channels.newOutputStream(client), true)) {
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
