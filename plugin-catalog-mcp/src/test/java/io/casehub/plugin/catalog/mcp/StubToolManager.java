package io.casehub.plugin.catalog.mcp;

import io.quarkiverse.mcp.server.*;
import io.quarkiverse.mcp.server.FeatureManager.FeatureInfo;
import io.quarkiverse.mcp.server.ToolManager.ToolAnnotations;
import io.quarkiverse.mcp.server.ToolManager.ToolArguments;
import io.quarkiverse.mcp.server.ToolManager.ToolDefinition;
import io.quarkiverse.mcp.server.ToolManager.ToolInfo;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

class StubToolManager implements ToolManager {

    private final Map<String, CapturedTool> tools = new ConcurrentHashMap<>();

    ToolResponse invoke(String toolName, Map<String, Object> args) {
        var tool = tools.get(toolName);
        if (tool == null) throw new IllegalArgumentException("No tool registered: " + toolName);
        return tool.handler.apply(new StubToolArguments(args));
    }

    Set<String> toolNames() {
        return Set.copyOf(tools.keySet());
    }

    @Override
    public ToolInfo getTool(String name) {
        return tools.containsKey(name) ? new StubToolInfo(name) : null;
    }

    @Override
    public ToolDefinition newTool(String name) {
        return new StubToolDefinition(name);
    }

    @Override
    public ToolInfo removeTool(String name) {
        var removed = tools.remove(name);
        return removed != null ? new StubToolInfo(name) : null;
    }

    @Override
    public Iterator<ToolInfo> iterator() {
        return tools.keySet().stream().<ToolInfo>map(StubToolInfo::new).iterator();
    }

    record CapturedTool(String name, Function<ToolArguments, ToolResponse> handler) {}

    private class StubToolDefinition implements ToolDefinition {
        private final String name;
        private Function<ToolArguments, ToolResponse> handler;

        StubToolDefinition(String name) { this.name = name; }

        @Override public ToolDefinition setDescription(String desc) { return this; }
        @Override public ToolDefinition setServerName(String s) { return this; }
        @Override public ToolDefinition setServerNames(String... s) { return this; }
        @Override public ToolDefinition setAnnotations(ToolAnnotations a) { return this; }
        @Override public ToolDefinition setTitle(String t) { return this; }
        @Override public ToolDefinition generateOutputSchema(Class<?> c) { return this; }
        @Override public ToolDefinition setOutputSchema(Object s) { return this; }
        @Override public ToolDefinition setInputSchema(Object s) { return this; }
        @Override public ToolDefinition setMetadata(Map<MetaKey, Object> m) { return this; }
        @Override public ToolDefinition setIcons(Icon... icons) { return this; }
        @Override public ToolDefinition addArgument(String n, String d, boolean r, java.lang.reflect.Type t, String s) { return this; }
        @Override public ToolDefinition setAsyncHandler(Function f) { return this; }
        @Override public ToolDefinition setInputGuardrails(List l) { return this; }
        @Override public ToolDefinition setOutputGuardrails(List l) { return this; }

        @Override
        public ToolDefinition setHandler(Function<ToolArguments, ToolResponse> h, boolean b) {
            this.handler = h;
            return this;
        }

        @Override
        public ToolInfo register() {
            tools.put(name, new CapturedTool(name, handler));
            return new StubToolInfo(name);
        }
    }

    private record StubToolInfo(String name) implements ToolInfo {
        @Override public String description() { return ""; }
        @Override public String title() { return name; }
        @Override public List<ToolManager.ToolArgument> arguments() { return List.of(); }
        @Override public Optional<ToolAnnotations> annotations() { return Optional.empty(); }
        @Override public Map<MetaKey, Object> metadata() { return Map.of(); }
        @Override public Set<String> serverNames() { return Set.of(); }
        @Override public boolean isMethod() { return false; }
        @Override public Instant createdAt() { return Instant.now(); }
        @Override public io.vertx.core.json.JsonObject asJson() { return new io.vertx.core.json.JsonObject(); }
        @Override public ExecutionModel executionModel() { return ExecutionModel.WORKER_THREAD; }
    }

    private record StubToolArguments(Map<String, Object> args) implements ToolArguments {
        @Override public McpConnection connection() { return null; }
        @Override public McpLog log() { return null; }
        @Override public Roots roots() { return null; }
        @Override public Sampling sampling() { return null; }
        @Override public Elicitation elicitation() { return null; }
        @Override public RawMessage rawMessage() { return null; }
        @Override public Meta meta() { return null; }
        @Override public RequestId requestId() { return null; }
        @Override public Progress progress() { return null; }
        @Override public Cancellation cancellation() { return null; }
    }
}
