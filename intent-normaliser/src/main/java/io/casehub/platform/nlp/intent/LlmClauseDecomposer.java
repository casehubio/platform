package io.casehub.platform.nlp.intent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.platform.api.nlp.CompositionMode;
import io.casehub.platform.api.nlp.LlmInvoker;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

@RequestScoped
public class LlmClauseDecomposer {

    private static final Logger LOG = Logger.getLogger(LlmClauseDecomposer.class.getName());
    private static final ObjectMapper MAPPER = new ObjectMapper();

    record LlmDecomposition(List<ReconstructedClause> clauses, CompositionMode mode) {
        LlmDecomposition { clauses = List.copyOf(clauses); }
    }

    record ReconstructedClause(String originalFragment, String reconstructedText) {}

    private final LlmInvoker llmInvoker;
    private final Duration timeout;
    private final Map<String, Optional<LlmDecomposition>> cache = new HashMap<>();

    @Inject
    public LlmClauseDecomposer(
            LlmInvoker llmInvoker,
            @ConfigProperty(name = "casehub.intent.decomposition.llm-timeout",
                    defaultValue = "30") int timeoutSeconds) {
        this.llmInvoker = llmInvoker;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    public Optional<LlmDecomposition> decompose(String text) {
        return cache.computeIfAbsent(text, this::invokeDecomposition);
    }

    private Optional<LlmDecomposition> invokeDecomposition(String text) {
        try {
            String response = llmInvoker.invoke(buildSystemPrompt(), buildUserPrompt(text), timeout);
            if (response == null || response.isBlank()) {
                LOG.warning("LLM decomposition returned null/blank for text: " + text);
                return Optional.empty();
            }
            return parseDecomposition(response);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "LLM decomposition failed for text: " + text, e);
            return Optional.empty();
        }
    }

    private static String buildSystemPrompt() {
        return "You decompose multi-intent utterances into independent commands. "
                + "Return JSON only, no markdown: "
                + "{\"clauses\": [{\"original\": \"substring from input\", "
                + "\"reconstructed\": \"complete self-contained command\"}], "
                + "\"mode\": \"SEQUENTIAL\" or \"UNORDERED\"}. "
                + "Each reconstructed clause must be a complete, self-contained command. "
                + "Infer ordering mode from connective semantics. "
                + "If the utterance is a single intent, return {\"clauses\": [], \"mode\": \"UNORDERED\"}.";
    }

    private static String buildUserPrompt(String text) {
        return "Decompose this utterance into independent commands: " + text;
    }

    static Optional<LlmDecomposition> parseDecomposition(String json) {
        json = json.strip();
        if (json.startsWith("```")) {
            json = json.replaceAll("```json\\s*", "").replaceAll("```\\s*$", "").strip();
        }
        try {
            JsonNode tree = MAPPER.readTree(json);
            JsonNode clausesNode = tree.path("clauses");
            if (!clausesNode.isArray()) return Optional.empty();

            List<ReconstructedClause> clauses = new ArrayList<>();
            for (JsonNode c : clausesNode) {
                String original = c.path("original").asText("");
                String reconstructed = c.path("reconstructed").asText("");
                if (reconstructed.isEmpty()) continue;
                clauses.add(new ReconstructedClause(original, reconstructed));
            }

            if (clauses.size() < 2) {
                LOG.log(Level.FINE, "LLM returned fewer than 2 clauses — no multi-intent structure");
                return Optional.empty();
            }

            String modeStr = tree.path("mode").asText("UNORDERED");
            CompositionMode mode;
            try {
                mode = CompositionMode.valueOf(modeStr);
            } catch (IllegalArgumentException e) {
                mode = CompositionMode.UNORDERED;
            }

            return Optional.of(new LlmDecomposition(clauses, mode));
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Failed to parse LLM decomposition response: " + json, e);
            return Optional.empty();
        }
    }
}
