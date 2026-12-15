package io.casehub.platform.nlp.intent;

import io.casehub.platform.api.nlp.AtomicIntent;
import io.casehub.platform.api.nlp.IntentRegistry;
import io.casehub.template.registry.TemplateSchema;
import io.casehub.template.registry.UnifiedTemplateRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@ApplicationScoped
public class TemplateBackedIntentRegistry implements IntentRegistry {

    private final UnifiedTemplateRegistry                            templateRegistry;
    private final ConcurrentHashMap<String, AtomicIntent>            intents = new ConcurrentHashMap<>();
    private final java.util.function.Consumer<IntentRegisteredEvent> onRegistered;

    @Inject
    public TemplateBackedIntentRegistry(
            final UnifiedTemplateRegistry templateRegistry,
            final jakarta.enterprise.event.Event<IntentRegisteredEvent> registrationEvent) {
        this(templateRegistry, registrationEvent::fire);
    }

    /**
     * For tests — no CDI event.
     */
    TemplateBackedIntentRegistry(final UnifiedTemplateRegistry templateRegistry) {
        this(templateRegistry, ignored -> {});
    }

    private TemplateBackedIntentRegistry(
            final UnifiedTemplateRegistry templateRegistry,
            final java.util.function.Consumer<IntentRegisteredEvent> onRegistered) {
        this.templateRegistry = Objects.requireNonNull(templateRegistry, "templateRegistry");
        this.onRegistered     = Objects.requireNonNull(onRegistered, "onRegistered");
    }

    @Override
    public void register(final AtomicIntent intent) {
        Objects.requireNonNull(intent, "intent");
        var key      = key(intent.name(), intent.namespace());
        var previous = intents.put(key, intent);
        if (previous == null) {
            // New intent — fire event to trigger variation seeding
            onRegistered.accept(new IntentRegisteredEvent(intent));
        }
    }

    @Override
    public Optional<AtomicIntent> resolve(final String name, final String namespace) {
        return Optional.ofNullable(intents.get(key(name, namespace)));
    }

    @Override
    public Set<AtomicIntent> allIntents(final String namespace) {
        return intents.values().stream()
                      .filter(i -> i.namespace().equals(namespace))
                      .collect(Collectors.toUnmodifiableSet());
    }

    public void scan() {
        for (final String namespace : templateRegistry.namespaces()) {
            for (final TemplateSchema schema : templateRegistry.schemas(namespace)) {
                String k = key(schema.templateName(), namespace);
                if (intents.putIfAbsent(k, new AtomicIntent(
                        schema.templateName(), namespace,
                        schema.variables().keySet())) == null) {
                    onRegistered.accept(new IntentRegisteredEvent(intents.get(k)));
                }
            }
        }
    }

    private static String key(final String name, final String namespace) {
        return namespace + ":" + name;
    }
}
