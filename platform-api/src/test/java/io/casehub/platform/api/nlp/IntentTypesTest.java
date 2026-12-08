package io.casehub.platform.api.nlp;

import io.casehub.platform.api.nlp.IntentResolution.Ambiguous;
import io.casehub.platform.api.nlp.IntentResolution.OutOfScope;
import io.casehub.platform.api.nlp.IntentResolution.Resolved;
import io.casehub.platform.api.nlp.IntentResolution.Unresolved;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IntentTypesTest {

    // --- AtomicIntent ---

    @Test
    void atomicIntentFields() {
        var intent = new AtomicIntent("check-balance", "banking", Set.of("accountId"));
        assertEquals("check-balance", intent.name());
        assertEquals("banking", intent.namespace());
        assertEquals(Set.of("accountId"), intent.parameters());
    }

    @Test
    void atomicIntentNullParametersDefaultsToEmpty() {
        var intent = new AtomicIntent("greet", "general", null);
        assertEquals(Set.of(), intent.parameters());
    }

    @Test
    void atomicIntentParametersAreImmutable() {
        var params = new java.util.HashSet<>(Set.of("a", "b"));
        var intent = new AtomicIntent("test", "ns", params);
        params.add("c");
        assertEquals(Set.of("a", "b"), intent.parameters());
    }

    @Test
    void atomicIntentNullNameRejected() {
        assertThrows(NullPointerException.class,
                () -> new AtomicIntent(null, "ns", Set.of()));
    }

    @Test
    void atomicIntentNullNamespaceRejected() {
        assertThrows(NullPointerException.class,
                () -> new AtomicIntent("name", null, Set.of()));
    }

    @Test
    void atomicIntentEquality() {
        var a = new AtomicIntent("transfer", "banking", Set.of("amount"));
        var b = new AtomicIntent("transfer", "banking", Set.of("amount"));
        assertEquals(a, b);
    }

    // --- IntentResolution.Resolved ---

    @Test
    void resolvedFields() {
        var intent = new AtomicIntent("check-balance", "banking", Set.of("accountId"));
        var confidence = ConfidenceScore.of(0.97);
        var fields = Map.of("accountId", "12345");
        var resolved = new Resolved(intent, confidence, fields);

        assertEquals(intent, resolved.intent());
        assertEquals(confidence, resolved.confidence());
        assertEquals(fields, resolved.extractedFields());
    }

    @Test
    void resolvedNullFieldsDefaultsToEmpty() {
        var intent = new AtomicIntent("greet", "general", Set.of());
        var confidence = ConfidenceScore.of(0.99);
        var resolved = new Resolved(intent, confidence, null);
        assertEquals(Map.of(), resolved.extractedFields());
    }

    @Test
    void resolvedExtractedFieldsAreImmutable() {
        var intent = new AtomicIntent("test", "ns", Set.of());
        var confidence = ConfidenceScore.of(0.95);
        var fields = new java.util.HashMap<>(Map.of("key", "val"));
        var resolved = new Resolved(intent, confidence, fields);
        fields.put("extra", "added");
        assertEquals(Map.of("key", "val"), resolved.extractedFields());
    }

    @Test
    void resolvedNullIntentRejected() {
        assertThrows(NullPointerException.class,
                () -> new Resolved(null, ConfidenceScore.of(0.9), Map.of()));
    }

    @Test
    void resolvedNullConfidenceRejected() {
        var intent = new AtomicIntent("test", "ns", Set.of());
        assertThrows(NullPointerException.class,
                () -> new Resolved(intent, null, Map.of()));
    }

    // --- IntentResolution.Ambiguous ---

    @Test
    void ambiguousCandidates() {
        var intent1 = new AtomicIntent("transfer", "banking", Set.of("amount"));
        var intent2 = new AtomicIntent("pay-bill", "banking", Set.of("amount"));
        var r1 = new Resolved(intent1, ConfidenceScore.of(0.85), Map.of());
        var r2 = new Resolved(intent2, ConfidenceScore.of(0.82), Map.of());
        var ambiguous = new Ambiguous(List.of(r1, r2));

        assertEquals(2, ambiguous.candidates().size());
        assertEquals(r1, ambiguous.candidates().get(0));
        assertEquals(r2, ambiguous.candidates().get(1));
    }

    @Test
    void ambiguousSingleCandidateRejected() {
        var intent = new AtomicIntent("test", "ns", Set.of());
        var r = new Resolved(intent, ConfidenceScore.of(0.9), Map.of());
        assertThrows(IllegalArgumentException.class,
                () -> new Ambiguous(List.of(r)));
    }

    @Test
    void ambiguousEmptyCandidatesRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Ambiguous(List.of()));
    }

    @Test
    void ambiguousNullCandidatesRejected() {
        assertThrows(NullPointerException.class,
                () -> new Ambiguous(null));
    }

    @Test
    void ambiguousCandidatesAreImmutable() {
        var intent1 = new AtomicIntent("a", "ns", Set.of());
        var intent2 = new AtomicIntent("b", "ns", Set.of());
        var r1 = new Resolved(intent1, ConfidenceScore.of(0.85), Map.of());
        var r2 = new Resolved(intent2, ConfidenceScore.of(0.80), Map.of());
        var candidates = new java.util.ArrayList<>(List.of(r1, r2));
        var ambiguous = new Ambiguous(candidates);
        candidates.add(new Resolved(new AtomicIntent("c", "ns", Set.of()),
                ConfidenceScore.of(0.75), Map.of()));
        assertEquals(2, ambiguous.candidates().size());
    }

    // --- IntentResolution.Unresolved ---

    @Test
    void unresolvedFields() {
        var unresolved = new Unresolved("what is the meaning of life");
        assertEquals("what is the meaning of life", unresolved.originalText());
    }

    @Test
    void unresolvedNullTextRejected() {
        assertThrows(NullPointerException.class,
                () -> new Unresolved(null));
    }

    // --- IntentResolution.OutOfScope ---

    @Test
    void outOfScopeFields() {
        var oos = new OutOfScope("tell me a joke", "not a banking operation");
        assertEquals("tell me a joke", oos.originalText());
        assertEquals("not a banking operation", oos.reason());
    }

    @Test
    void outOfScopeNullTextRejected() {
        assertThrows(NullPointerException.class,
                () -> new OutOfScope(null, "reason"));
    }

    @Test
    void outOfScopeNullReasonRejected() {
        assertThrows(NullPointerException.class,
                () -> new OutOfScope("text", null));
    }

    // --- IntentResolution sealed exhaustiveness ---

    @Test
    void exhaustivePatternMatch() {
        var intent = new AtomicIntent("test", "ns", Set.of());
        IntentResolution[] resolutions = {
                new Resolved(intent, ConfidenceScore.of(0.99), Map.of()),
                new Ambiguous(List.of(
                        new Resolved(intent, ConfidenceScore.of(0.8), Map.of()),
                        new Resolved(new AtomicIntent("other", "ns", Set.of()),
                                ConfidenceScore.of(0.75), Map.of()))),
                new Unresolved("unknown"),
                new OutOfScope("joke", "not applicable")
        };

        for (final IntentResolution resolution : resolutions) {
            String label = switch (resolution) {
                case Resolved r -> "resolved:" + r.intent().name();
                case Ambiguous a -> "ambiguous:" + a.candidates().size();
                case Unresolved u -> "unresolved:" + u.originalText();
                case OutOfScope o -> "out-of-scope:" + o.reason();
            };
            assertNotNull(label);
        }
    }

    // --- IntentNormaliser functional interface ---

    @Test
    void intentNormaliserAsLambda() {
        IntentNormaliser normaliser = (text, namespace) ->
                new Unresolved(text);

        IntentResolution result = normaliser.resolve("hello", "general");
        assertInstanceOf(Unresolved.class, result);
        assertEquals("hello", ((Unresolved) result).originalText());
    }

    // --- IntentRegistry interface shape ---

    @Test
    void intentRegistryContractVerifiable() {
        IntentRegistry registry = new IntentRegistry() {
            private final java.util.concurrent.ConcurrentHashMap<String, AtomicIntent> store =
                    new java.util.concurrent.ConcurrentHashMap<>();

            @Override
            public void register(final AtomicIntent intent) {
                store.put(intent.namespace() + ":" + intent.name(), intent);
            }

            @Override
            public java.util.Optional<AtomicIntent> resolve(final String name, final String namespace) {
                return java.util.Optional.ofNullable(store.get(namespace + ":" + name));
            }

            @Override
            public Set<AtomicIntent> allIntents(final String namespace) {
                Set<AtomicIntent> result = new java.util.HashSet<>();
                for (final AtomicIntent intent : store.values()) {
                    if (intent.namespace().equals(namespace)) result.add(intent);
                }
                return result;
            }
        };

        var intent = new AtomicIntent("check-balance", "banking", Set.of("accountId"));
        registry.register(intent);

        assertTrue(registry.resolve("check-balance", "banking").isPresent());
        assertEquals(intent, registry.resolve("check-balance", "banking").get());
        assertTrue(registry.resolve("nonexistent", "banking").isEmpty());
        assertEquals(Set.of(intent), registry.allIntents("banking"));
        assertEquals(Set.of(), registry.allIntents("other-namespace"));
    }
}
