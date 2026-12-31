package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.IntentNormaliser;
import io.casehub.platform.api.nlp.IntentRegistry;
import io.casehub.platform.api.nlp.IntentResolution;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

final class ReflexTestFixtures {

    private ReflexTestFixtures() {}

    static class StubNormaliser implements IntentNormaliser {
        private final ConcurrentHashMap<String, IntentResolution> stubs = new ConcurrentHashMap<>();

        void stub(String namespace, IntentResolution resolution) {
            stubs.put(namespace, resolution);
        }

        @Override
        public IntentResolution resolve(String text, String namespace) {
            return stubs.getOrDefault(namespace, new IntentResolution.Unresolved(text));
        }
    }

    static class SimpleIntentRegistry implements IntentRegistry {
        private final ConcurrentHashMap<String, AtomicIntent> intents = new ConcurrentHashMap<>();

        @Override
        public void register(AtomicIntent intent) {
            intents.put(intent.namespace() + ":" + intent.name(), intent);
        }

        @Override
        public Optional<AtomicIntent> resolve(String name, String namespace) {
            return Optional.ofNullable(intents.get(namespace + ":" + name));
        }

        @Override
        public Set<AtomicIntent> allIntents(String namespace) {
            return intents.values().stream()
                    .filter(i -> i.namespace().equals(namespace))
                    .collect(Collectors.toUnmodifiableSet());
        }
    }
}
