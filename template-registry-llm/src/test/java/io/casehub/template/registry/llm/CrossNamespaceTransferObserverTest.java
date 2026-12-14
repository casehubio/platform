package io.casehub.template.registry.llm;

import io.casehub.template.registry.VariationConfirmedEvent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CrossNamespaceTransferObserverTest {

    @Test
    void reconstructPattern_replacesFieldValuesWithPlaceholders() {
        String result = CrossNamespaceTransferObserver.reconstructPattern(
                "cancel my dentist appointment",
                Map.of("appointmentId", "dentist appointment"));

        assertEquals("cancel my ${appointmentId}", result);
    }

    @Test
    void reconstructPattern_longestFirstReplacement() {
        String result = CrossNamespaceTransferObserver.reconstructPattern(
                "transfer my account balance to savings",
                Map.of("source", "account balance", "dest", "savings"));

        assertEquals("transfer my ${source} to ${dest}", result);
    }

    @Test
    void reconstructPattern_returnsNullWhenValueNotFound() {
        String result = CrossNamespaceTransferObserver.reconstructPattern(
                "cancel my appointment",
                Map.of("appointmentId", "nonexistent value"));

        assertNull(result);
    }

    @Test
    void reconstructPattern_returnsNullForEmptyFields() {
        assertNull(CrossNamespaceTransferObserver.reconstructPattern("hello", Map.of()));
    }

    @Test
    void remapVariables_mapsPositionally() {
        String result = CrossNamespaceTransferObserver.remapVariables(
                "cancel my ${appointmentId}",
                List.of("appointmentId"),
                List.of("subscriptionId"));

        assertEquals("cancel my ${subscriptionId}", result);
    }

    @Test
    void remapVariables_multipleVariables() {
        String result = CrossNamespaceTransferObserver.remapVariables(
                "transfer ${amount} from ${sourceAccount}",
                List.of("amount", "sourceAccount"),
                List.of("quantity", "targetAccount"));

        assertEquals("transfer ${quantity} from ${targetAccount}", result);
    }

    @Test
    void remapVariables_identicalNames() {
        String result = CrossNamespaceTransferObserver.remapVariables(
                "cancel my ${id}",
                List.of("id"),
                List.of("id"));

        assertEquals("cancel my ${id}", result);
    }

    @Test
    void remapVariables_returnsNullForMismatchedArity() {
        String result = CrossNamespaceTransferObserver.remapVariables(
                "cancel ${x}",
                List.of("x"),
                List.of("a", "b"));

        assertNull(result);
    }

    @Test
    void transferRoutesToPendingHandlerWhenApprovalRequired() {
        var submitted = new java.util.ArrayList<io.casehub.platform.api.nlp.PendingVariation>();

        var sourceElements = List.of(
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "LITERAL", "show", "show", "VB", null),
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "VARIABLE", null, null, null, "accountId"));
        var targetElements = List.of(
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "LITERAL", "show", "show", "VB", null),
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "VARIABLE", null, null, null, "itemId"));

        var sourceSummary = new io.casehub.template.registry.TemplateSchema.StructuralSummary(
                "show ${accountId}", sourceElements);
        var targetSummary = new io.casehub.template.registry.TemplateSchema.StructuralSummary(
                "show ${itemId}", targetElements);

        var sourceSchema = new io.casehub.template.registry.TemplateSchema(
                "banking", "check-balance",
                List.of("show ${accountId}"),
                Map.of("accountId", io.casehub.yaml.core.resolver.VariableConstraint.string()),
                List.of(sourceSummary));
        var targetSchema = new io.casehub.template.registry.TemplateSchema(
                "retail", "check-item",
                List.of("show ${itemId}"),
                Map.of("itemId", io.casehub.yaml.core.resolver.VariableConstraint.string()),
                List.of(targetSummary));

        var stubRegistry = new StubUnifiedTemplateRegistry();
        stubRegistry.addSchema(sourceSchema);
        stubRegistry.addSchema(targetSchema);
        stubRegistry.setNamespaceConfig("retail",
                                        new io.casehub.template.registry.NamespaceMatchConfig(false, false,
                                                                                              io.casehub.template.registry.NamespaceMatchConfig.LiteralMode.LEMMA, true));

        var corpusRegistry = new StubCorpusRegistry();

        var observer = new CrossNamespaceTransferObserver(stubRegistry, corpusRegistry,
                                                          submitted::add);

        var event = new VariationConfirmedEvent("banking", "check-balance", 0,
                                                "show 12345", Map.of("accountId", "12345"));

        observer.onVariationConfirmed(event);

        assertEquals(1, submitted.size());
        var pv = submitted.get(0);
        assertEquals("retail", pv.corpus());
        assertEquals("check-item", pv.canonical());
        assertEquals("show ${itemId}", pv.surfaceForm());
        assertEquals(io.casehub.platform.api.nlp.VariationSource.TRANSFERRED, pv.source());
        assertEquals("banking", pv.origin());
    }

    @Test
    void transferBreaksAfterFirstMatchingTarget() {
        var submitted = new java.util.ArrayList<io.casehub.platform.api.nlp.PendingVariation>();

        var elements = List.of(
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "LITERAL", "show", "show", "VB", null),
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "VARIABLE", null, null, null, "accountId"));

        var summary = new io.casehub.template.registry.TemplateSchema.StructuralSummary(
                "show ${accountId}", elements);

        var sourceSchema = new io.casehub.template.registry.TemplateSchema(
                "banking", "check-balance",
                List.of("show ${accountId}"),
                Map.of("accountId", io.casehub.yaml.core.resolver.VariableConstraint.string()),
                List.of(summary));

        var target1Elements = List.of(
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "LITERAL", "show", "show", "VB", null),
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "VARIABLE", null, null, null, "id1"));
        var target1Summary = new io.casehub.template.registry.TemplateSchema.StructuralSummary(
                "show ${id1}", target1Elements);
        var target1Schema = new io.casehub.template.registry.TemplateSchema(
                "retail", "item-1",
                List.of("show ${id1}"),
                Map.of("id1", io.casehub.yaml.core.resolver.VariableConstraint.string()),
                List.of(target1Summary));

        var target2Elements = List.of(
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "LITERAL", "show", "show", "VB", null),
                new io.casehub.template.registry.TemplateSchema.ElementSummary(
                        "VARIABLE", null, null, null, "id2"));
        var target2Summary = new io.casehub.template.registry.TemplateSchema.StructuralSummary(
                "show ${id2}", target2Elements);
        var target2Schema = new io.casehub.template.registry.TemplateSchema(
                "retail", "item-2",
                List.of("show ${id2}"),
                Map.of("id2", io.casehub.yaml.core.resolver.VariableConstraint.string()),
                List.of(target2Summary));

        var stubRegistry = new StubUnifiedTemplateRegistry();
        stubRegistry.addSchema(sourceSchema);
        stubRegistry.addSchema(target1Schema);
        stubRegistry.addSchema(target2Schema);
        stubRegistry.setNamespaceConfig("retail",
                                        new io.casehub.template.registry.NamespaceMatchConfig(false, false,
                                                                                              io.casehub.template.registry.NamespaceMatchConfig.LiteralMode.LEMMA, true));

        var corpusRegistry = new StubCorpusRegistry();
        var observer = new CrossNamespaceTransferObserver(stubRegistry, corpusRegistry,
                                                          submitted::add);

        var event = new VariationConfirmedEvent("banking", "check-balance", 0,
                                                "show 12345", Map.of("accountId", "12345"));

        observer.onVariationConfirmed(event);

        assertEquals(2, submitted.size(),
                "break is per-structural-summary within a schema, not per-schema — both matching schemas receive transfers");
    }

    static class StubUnifiedTemplateRegistry implements io.casehub.template.registry.UnifiedTemplateRegistry {
        private final java.util.Map<String, java.util.List<io.casehub.template.registry.TemplateSchema>> schemasByNs = new java.util.LinkedHashMap<>();
        private final java.util.Map<String, io.casehub.template.registry.NamespaceMatchConfig>           configs     = new java.util.LinkedHashMap<>();

        void addSchema(io.casehub.template.registry.TemplateSchema schema) {
            schemasByNs.computeIfAbsent(schema.namespace(), k -> new java.util.ArrayList<>()).add(schema);
        }

        void setNamespaceConfig(String ns, io.casehub.template.registry.NamespaceMatchConfig config) {
            configs.put(ns, config);
        }

        @Override
        public void register(io.casehub.template.registry.TemplateNamespace namespace)                          {}

        @Override
        public void deregister(String namespaceName)                                                            {}

        @Override
        public io.casehub.template.registry.TemplateMatch match(String input)                                   {return new io.casehub.template.registry.TemplateMatch.Unmatched("no match");}

        @Override
        public io.casehub.template.registry.TemplateMatch matchStructural(String input)                         {return new io.casehub.template.registry.TemplateMatch.Unmatched("no match");}

        @Override
        public io.casehub.template.registry.TemplateMatch match(String namespaceName, String input)             {throw new UnsupportedOperationException();}

        @Override
        public io.casehub.template.registry.MatchTraceResult matchWithTrace(String input)                       {throw new UnsupportedOperationException();}

        @Override
        public io.casehub.template.registry.MatchTraceResult matchWithTrace(String namespaceName, String input) {throw new UnsupportedOperationException();}

        @Override
        public String generate(String namespaceName, String templateName, java.util.Map<String, String> values) {throw new UnsupportedOperationException();}

        @Override
        public java.util.Optional<io.casehub.template.registry.TemplateSchema> schema(String namespaceName, String templateName) {
            return schemasByNs.getOrDefault(namespaceName, List.of()).stream()
                              .filter(s -> s.templateName().equals(templateName)).findFirst();
        }

        @Override
        public java.util.List<io.casehub.template.registry.TemplateSchema> schemas(String namespaceName) {
            return schemasByNs.getOrDefault(namespaceName, List.of());
        }

        @Override
        public java.util.Set<String> namespaces() {return new java.util.LinkedHashSet<>(schemasByNs.keySet());}

        @Override
        public java.util.Optional<io.casehub.template.registry.NamespaceMatchConfig> namespaceConfig(String namespaceName) {
            return java.util.Optional.ofNullable(configs.get(namespaceName));
        }
    }

    static class StubCorpusRegistry implements io.casehub.platform.api.nlp.VariationCorpusRegistry {
        private final java.util.Map<String, io.casehub.platform.api.nlp.ManagedVariationCorpus> corpora = new java.util.HashMap<>();

        @Override
        public void register(String name, io.casehub.platform.api.nlp.ManagedVariationCorpus corpus) {
            corpora.put(name, corpus);
        }

        @Override
        public java.util.Optional<io.casehub.platform.api.nlp.ManagedVariationCorpus> resolve(String name) {
            return java.util.Optional.ofNullable(corpora.get(name));
        }

        @Override
        public java.util.Map<String, io.casehub.platform.api.nlp.ManagedVariationCorpus> discover() {
            return java.util.Map.copyOf(corpora);
        }

        @Override
        public boolean deregister(String name) {
            return corpora.remove(name) != null;
        }
    }
}
