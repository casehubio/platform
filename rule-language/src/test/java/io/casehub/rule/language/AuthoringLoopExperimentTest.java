package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ANTHROPIC_VERTEX_PROJECT_ID", matches = ".+")
class AuthoringLoopExperimentTest {

    static ModelDescriptor descriptor;
    static ClauseChecker checker;
    static RuleParser ruleParser;
    static String schema;
    static String vertexEndpoint;
    static String bearerToken;

    static final String MODEL = "claude-3-5-sonnet-v2@20241022";
    static final int MAX_ROUNDS = 5;

    static final List<String> REQUESTS = List.of(
            "Flag any invoice where the total exceeds $10,000",
            "Notify when a customer has an overdue invoice",
            "Escalate if the customer credit score drops below 500",
            "Alert when the invoice due date is more than 30 days ago",
            "Flag customers with no payment in the last 90 days",
            "Notify when an invoice total is between $5,000 and $10,000",
            "Escalate when the customer has at least 3 overdue invoices",
            "Alert if the customer is suspended",
            "Flag invoices that are not paid",
            "Notify when the customer has no pending invoices"
    );

    @BeforeAll
    static void setup() throws Exception {
        descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(descriptor);
        ruleParser = new RuleParser(descriptor);
        var lexicon = LexiconBuilder.build(descriptor);
        schema = SchemaGenerator.generate(descriptor, lexicon, new ActionRegistry(), new DefinitionRegistry());

        String projectId = System.getenv("ANTHROPIC_VERTEX_PROJECT_ID");
        String region = System.getenv().getOrDefault("CLOUD_ML_REGION", "us-east5");

        vertexEndpoint = "https://" + region + "-aiplatform.googleapis.com/v1/projects/"
                + projectId + "/locations/" + region + "/publishers/anthropic/models/"
                + MODEL + ":rawPredict";

        var tokenProcess = Runtime.getRuntime().exec(
                new String[]{"gcloud", "auth", "application-default", "print-access-token"});
        bearerToken = new String(tokenProcess.getInputStream().readAllBytes()).trim();
        tokenProcess.waitFor();
        org.junit.jupiter.api.Assumptions.assumeFalse(bearerToken.isEmpty(), "No ADC token available");

        try {
            var probe = callVertexRaw("{\"anthropic_version\":\"vertex-2023-10-16\",\"max_tokens\":10,\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}]}");
            org.junit.jupiter.api.Assumptions.assumeFalse(probe.startsWith("ERROR:"),
                    "Vertex endpoint unavailable: " + probe);
        } catch (Exception e) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Vertex endpoint unavailable: " + e.getMessage());
        }
    }

    @Test
    void authoring_loop_convergence() throws Exception {
        var report = new StringBuilder();
        report.append("# Authoring Loop Experiment\n\n");
        report.append("**Model:** ").append(MODEL).append("  \n");
        report.append("**Endpoint:** Vertex AI (").append(System.getenv().getOrDefault("CLOUD_ML_REGION", "us-east5")).append(")  \n");
        report.append("**Requests:** ").append(REQUESTS.size()).append("  \n");
        report.append("**Max rounds:** ").append(MAX_ROUNDS).append("\n\n");
        report.append("## Schema\n\n```\n").append(schema).append("\n```\n\n");
        report.append("## Results\n\n");

        int totalAccepted = 0;
        int totalAttempts = 0;
        var perRequest = new ArrayList<RequestResult>();

        for (int i = 0; i < REQUESTS.size(); i++) {
            var req = REQUESTS.get(i);
            System.out.println("[" + (i + 1) + "/" + REQUESTS.size() + "] " + req);
            report.append("### Request ").append(i + 1).append(": ").append(req).append("\n\n");

            var result = runLoop(req, report);
            perRequest.add(result);
            totalAttempts += result.attempts;
            if (result.accepted) totalAccepted++;

            report.append("**Result:** ").append(result.accepted ? "ACCEPTED" : "REJECTED")
                    .append(" after ").append(result.attempts).append(" attempt(s)\n\n");
            System.out.println("  → " + (result.accepted ? "ACCEPTED" : "REJECTED")
                    + " (" + result.attempts + " attempts)");
        }

        report.append("## Summary\n\n");
        report.append("| Metric | Value |\n|--------|-------|\n");
        report.append("| Accepted | ").append(totalAccepted).append("/").append(REQUESTS.size()).append(" |\n");
        report.append("| Avg attempts | ").append(String.format("%.1f", (double) totalAttempts / REQUESTS.size())).append(" |\n");
        long firstAttempt = perRequest.stream().filter(r -> r.attempts == 1 && r.accepted).count();
        report.append("| First-attempt rate | ").append(firstAttempt).append("/").append(REQUESTS.size()).append(" |\n\n");

        report.append("### Per-request detail\n\n");
        report.append("| # | Request | Attempts | Result |\n|---|---------|----------|--------|\n");
        for (int i = 0; i < perRequest.size(); i++) {
            var r = perRequest.get(i);
            report.append("| ").append(i + 1).append(" | ").append(REQUESTS.get(i))
                    .append(" | ").append(r.attempts)
                    .append(" | ").append(r.accepted ? "Accepted" : "Rejected").append(" |\n");
        }

        var reportPath = Path.of("/Users/mdproctor/claude/casehub/slots/232/wksp/specs/issue-1015-nl-compositional-layer/explorations/authoring-loop-experiment.md");
        Files.createDirectories(reportPath.getParent());
        Files.writeString(reportPath, report.toString());

        System.out.println("\n=== RESULTS: " + totalAccepted + "/" + REQUESTS.size()
                + " accepted, avg " + String.format("%.1f", (double) totalAttempts / REQUESTS.size())
                + " attempts ===");
        System.out.println("Report: " + reportPath);

        assertTrue(totalAccepted > 0, "At least some rules should be accepted");
    }

    private RequestResult runLoop(String request, StringBuilder report) throws Exception {
        String diagnosticHistory = "";

        for (int round = 1; round <= MAX_ROUNDS; round++) {
            String prompt = buildPrompt(request, diagnosticHistory);
            String ruleText = callVertex(prompt);

            report.append("**Round ").append(round).append(":**\n```\n").append(ruleText).append("\n```\n");

            var parseResult = ruleParser.parseRule(ruleText);

            if (parseResult instanceof RuleParseResult.Accepted a) {
                report.append("→ **Accepted**\n\n");
                return new RequestResult(round, true, ruleText);
            }

            var rejected = (RuleParseResult.Rejected) parseResult;
            var diagText = formatDiagnostics(rejected.diagnostics());
            report.append("→ Rejected: ").append(diagText).append("\n\n");
            diagnosticHistory = diagText;
        }

        return new RequestResult(MAX_ROUNDS, false, null);
    }

    private String buildPrompt(String request, String diagnosticHistory) {
        var sb = new StringBuilder();
        sb.append("You are writing rules in a structured English format. Here is the schema:\n\n");
        sb.append(schema).append("\n\n");
        sb.append("Rules MUST follow this exact format (no markdown fences):\n\n");
        sb.append("Rule: <name>\nWhen all of the following hold:\n- <condition>\nthen:\n- <action>\n\n");
        sb.append("Each condition must use property names and enum values exactly as in the schema.\n\n");
        sb.append("Write a rule for: ").append(request);

        if (!diagnosticHistory.isEmpty()) {
            sb.append("\n\nPrevious attempt rejected:\n").append(diagnosticHistory);
            sb.append("\nFix and try again. Output ONLY the rule text.");
        } else {
            sb.append("\n\nOutput ONLY the rule text.");
        }

        return sb.toString();
    }

    private static String callVertexRaw(String body) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(vertexEndpoint.replace("@", "%40")))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + bearerToken)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .timeout(Duration.ofSeconds(60))
                .build();

        var response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            return "ERROR:" + response.statusCode() + ":" + response.body().substring(0, Math.min(200, response.body().length()));
        }
        return response.body();
    }

    private String callVertex(String prompt) throws IOException, InterruptedException {
        String body = "{\"anthropic_version\":\"vertex-2023-10-16\""
                + ",\"max_tokens\":1024,\"messages\":[{\"role\":\"user\",\"content\":"
                + escapeJson(prompt) + "}]}";

        String response = callVertexRaw(body);
        if (response.startsWith("ERROR:")) {
            throw new IOException("Vertex API error: " + response);
        }

        return extractText(response);
    }

    private static String extractText(String json) {
        int idx = json.indexOf("\"text\":");
        if (idx < 0) return json;
        int q1 = json.indexOf("\"", idx + 7);
        if (q1 < 0) return json;
        var sb = new StringBuilder();
        for (int i = q1 + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(i + 1);
                if (n == 'n') { sb.append('\n'); i++; continue; }
                if (n == '"') { sb.append('"'); i++; continue; }
                if (n == '\\') { sb.append('\\'); i++; continue; }
                if (n == 't') { sb.append('\t'); i++; continue; }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String escapeJson(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "").replace("\t", "\\t") + "\"";
    }

    private String formatDiagnostics(List<RuleDiagnostic> diagnostics) {
        var sb = new StringBuilder();
        for (var d : diagnostics) {
            sb.append("Line ").append(d.line()).append(": ").append(d.message()).append("\n");
        }
        return sb.toString();
    }

    record RequestResult(int attempts, boolean accepted, String ruleText) {}
}
