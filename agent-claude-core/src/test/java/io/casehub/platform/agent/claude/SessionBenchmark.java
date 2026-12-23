package io.casehub.platform.agent.claude;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.model.vertexai.anthropic.VertexAiAnthropicChatModel;
import io.casehub.platform.agent.AgentEvent;
import io.casehub.platform.agent.AgentSession;
import io.casehub.platform.agent.AgentSessionInit;
import io.smallrye.mutiny.Multi;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * CLI sticky sessions vs LangChain4j VertexAiAnthropicChatModel + cache.
 * Uses Vertex AI Anthropic — reads ANTHROPIC_VERTEX_PROJECT_ID, CLOUD_ML_REGION from env.
 */
public class SessionBenchmark {

    static final String SYSTEM_PROMPT = """
        You are a counting assistant in a turn-based simulation.
        Each turn you receive a prompt. Respond with ONLY the next number
        in your sequence, starting from 1. No other text.
        Example: if this is your 5th turn, respond with just: 5
        """;

    static final String USER_PROMPT = "Next number.";

    record TurnMetric(int agent, int turn, long latencyMs,
                      int inputTokens, int outputTokens,
                      Integer cacheReadTokens, Integer cacheWriteTokens) {
        @Override
        public String toString() {
            return String.format("agent=%d turn=%d latency=%dms in=%d out=%d cacheRead=%s cacheWrite=%s",
                agent, turn, latencyMs, inputTokens, outputTokens,
                cacheReadTokens != null ? cacheReadTokens : "-",
                cacheWriteTokens != null ? cacheWriteTokens : "-");
        }
    }

    public static void main(String[] args) throws Exception {
        int agents = Integer.getInteger("benchmark.agents", 3);
        int turns = Integer.getInteger("benchmark.turns", 10);
        String model = System.getProperty("benchmark.model", "claude-haiku-4-5@20250514");
        String project = System.getenv("ANTHROPIC_VERTEX_PROJECT_ID");
        String region = System.getenv("CLOUD_ML_REGION");

        System.out.printf("=== Session Benchmark: %d agents × %d turns ===%n", agents, turns);
        System.out.printf("=== Model: %s  Project: %s  Region: %s ===%n%n", model, project, region);

        if (project != null && region != null) {
            System.out.println("--- LangChain4j VertexAiAnthropicChatModel + Cache ---");
            var chatModelMetrics = runChatModelBenchmark(project, region, model, agents, turns);
            printSummary("ChatModel+Cache", chatModelMetrics, agents, turns);
            System.out.println();
        } else {
            System.out.println("ANTHROPIC_VERTEX_PROJECT_ID / CLOUD_ML_REGION not set — skipping");
        }

        System.out.println("--- CLI Sticky Sessions ---");
        var cliMetrics = runCliBenchmark(model, agents, turns);
        printSummary("CLI Sticky", cliMetrics, agents, turns);
    }

    static List<TurnMetric> runChatModelBenchmark(String project, String region,
                                                   String modelName,
                                                   int agents, int turns) throws Exception {
        ChatModel chatModel = VertexAiAnthropicChatModel.builder()
            .project(project)
            .location(region)
            .modelName(modelName)
            .enablePromptCaching(true)
            .build();

        var metrics = new ConcurrentLinkedQueue<TurnMetric>();
        var latch = new CountDownLatch(agents);
        long wallStart = System.currentTimeMillis();

        for (int a = 0; a < agents; a++) {
            final int agentId = a;
            Thread.startVirtualThread(() -> {
                try {
                    List<ChatMessage> messages = new ArrayList<>();
                    messages.add(SystemMessage.from(SYSTEM_PROMPT));

                    for (int t = 0; t < turns; t++) {
                        messages.add(UserMessage.from(USER_PROMPT));

                        long start = System.currentTimeMillis();
                        ChatResponse response = chatModel.chat(ChatRequest.builder()
                            .messages(messages)
                            .build());
                        long elapsed = System.currentTimeMillis() - start;

                        messages.add(response.aiMessage());

                        TokenUsage usage = response.tokenUsage();
                        Integer cacheRead = reflectInt(usage, "cacheReadInputTokens");
                        Integer cacheWrite = reflectInt(usage, "cacheCreationInputTokens");

                        var metric = new TurnMetric(agentId, t,
                            elapsed,
                            usage.inputTokenCount() != null ? usage.inputTokenCount() : 0,
                            usage.outputTokenCount() != null ? usage.outputTokenCount() : 0,
                            cacheRead, cacheWrite);
                        metrics.add(metric);
                        System.out.println("  " + metric);
                    }
                } catch (Exception e) {
                    System.err.printf("  Agent %d failed: %s%n", agentId, e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        long wallElapsed = System.currentTimeMillis() - wallStart;
        System.out.printf("  Wall time: %dms%n", wallElapsed);
        return new ArrayList<>(metrics);
    }

    static List<TurnMetric> runCliBenchmark(String modelName,
                                             int agents, int turns) throws Exception {
        var properties = new ClaudeAgentProperties() {
            @Override public java.util.Optional<String> binaryPath() { return java.util.Optional.empty(); }
            @Override public Duration defaultTimeout() { return Duration.ofSeconds(30); }
            @Override public int maxConcurrentSessions() { return agents + 2; }
        };

        var client = new ClaudeAgentClient(properties);
        client.validateBinary();

        var metrics = new ConcurrentLinkedQueue<TurnMetric>();
        var latch = new CountDownLatch(agents);
        long wallStart = System.currentTimeMillis();

        for (int a = 0; a < agents; a++) {
            final int agentId = a;
            Thread.startVirtualThread(() -> {
                AgentSession session = null;
                try {
                    session = client.openSession(
                        AgentSessionInit.of(SYSTEM_PROMPT, modelName));

                    for (int t = 0; t < turns; t++) {
                        final int turn = t;
                        long start = System.currentTimeMillis();

                        var text = new StringBuilder();
                        var complete = new AtomicInteger(0);
                        int[] tokenCounts = new int[2]; // [input, output]

                        session.query(USER_PROMPT)
                            .subscribe().with(
                                event -> {
                                    switch (event) {
                                        case AgentEvent.TextDelta td -> text.append(td.text());
                                        case AgentEvent.InvocationComplete ic -> {
                                            tokenCounts[0] = ic.inputTokens();
                                            tokenCounts[1] = ic.outputTokens();
                                        }
                                        default -> {}
                                    }
                                },
                                error -> {
                                    System.err.printf("  Agent %d turn %d error: %s%n",
                                        agentId, turn, error.getMessage());
                                    complete.set(-1);
                                },
                                () -> complete.set(1)
                            );

                        while (complete.get() == 0) {
                            Thread.sleep(10);
                        }

                        long elapsed = System.currentTimeMillis() - start;

                        var metric = new TurnMetric(agentId, t, elapsed,
                            tokenCounts[0], tokenCounts[1], null, null);
                        metrics.add(metric);
                        System.out.println("  " + metric);
                    }
                } catch (Exception e) {
                    System.err.printf("  Agent %d failed: %s%n", agentId, e.getMessage());
                } finally {
                    if (session != null) session.close(Duration.ofSeconds(5));
                    latch.countDown();
                }
            });
        }

        latch.await();
        client.shutdown();
        long wallElapsed = System.currentTimeMillis() - wallStart;
        System.out.printf("  Wall time: %dms%n", wallElapsed);
        return new ArrayList<>(metrics);
    }

    private static Integer reflectInt(Object obj, String methodName) {
        try {
            var method = obj.getClass().getMethod(methodName);
            var val = method.invoke(obj);
            return val instanceof Integer i ? i : null;
        } catch (Exception e) {
            return null;
        }
    }

    static void printSummary(String label, List<TurnMetric> metrics, int agents, int turns) {
        if (metrics.isEmpty()) {
            System.out.printf("  %s: no metrics collected%n", label);
            return;
        }

        long totalLatency = metrics.stream().mapToLong(TurnMetric::latencyMs).sum();
        long maxLatency = metrics.stream().mapToLong(TurnMetric::latencyMs).max().orElse(0);
        long minLatency = metrics.stream().mapToLong(TurnMetric::latencyMs).min().orElse(0);
        double avgLatency = metrics.stream().mapToLong(TurnMetric::latencyMs).average().orElse(0);

        long totalInput = metrics.stream().mapToLong(TurnMetric::inputTokens).sum();
        long totalOutput = metrics.stream().mapToLong(TurnMetric::outputTokens).sum();
        long totalCacheRead = metrics.stream()
            .filter(m -> m.cacheReadTokens() != null)
            .mapToLong(TurnMetric::cacheReadTokens).sum();
        long totalCacheWrite = metrics.stream()
            .filter(m -> m.cacheWriteTokens() != null)
            .mapToLong(TurnMetric::cacheWriteTokens).sum();

        System.out.printf("%n  === %s Summary ===%n", label);
        System.out.printf("  Turns: %d total (%d agents × %d turns)%n", metrics.size(), agents, turns);
        System.out.printf("  Latency: avg=%.0fms min=%dms max=%dms%n", avgLatency, minLatency, maxLatency);
        System.out.printf("  Tokens: input=%d output=%d%n", totalInput, totalOutput);
        if (totalCacheRead > 0 || totalCacheWrite > 0) {
            System.out.printf("  Cache: read=%d write=%d%n", totalCacheRead, totalCacheWrite);
            double cacheHitRate = totalInput > 0
                ? (double) totalCacheRead / (totalInput + totalCacheRead) * 100 : 0;
            System.out.printf("  Cache hit rate: %.1f%%%n", cacheHitRate);
        }

        // Per-turn trend (averaged across agents)
        System.out.printf("%n  Per-turn latency trend (avg across %d agents):%n", agents);
        for (int t = 0; t < turns; t++) {
            final int turn = t;
            double turnAvg = metrics.stream()
                .filter(m -> m.turn() == turn)
                .mapToLong(TurnMetric::latencyMs)
                .average().orElse(0);
            long turnInput = (long) metrics.stream()
                .filter(m -> m.turn() == turn)
                .mapToLong(TurnMetric::inputTokens)
                .average().orElse(0);
            System.out.printf("    Turn %2d: avg=%.0fms  avgInput=%d%n", t, turnAvg, turnInput);
        }
    }
}
