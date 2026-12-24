package io.casehub.platform.agent.router.quarkus;

import dev.langchain4j.model.chat.ChatModel;
import io.casehub.platform.agent.BackendInstanceRegistry;
import io.casehub.platform.agent.config.AgentManifestResult;
import io.casehub.platform.agent.router.ChatModelBackend;
import io.casehub.platform.agent.router.RoutingAgentProvider;
import io.casehub.platform.agent.router.RoutingChatModel;
import io.casehub.platform.agent.router.config.RoutingAgentConfig;
import io.casehub.platform.api.model.ModelRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class RouterBeans {

    @Inject
    BackendInstanceRegistry                                         registry;
    @Inject
    ModelRegistry                                                   modelRegistry;
    @Inject
    @Any
    Instance<AgentManifestResult>                                   manifestResult;
    @Inject
    @Any
    Instance<io.casehub.platform.agent.session.SessionPoolRegistry> poolRegistryInstance;
    @Inject
    @Any
    Instance<io.casehub.platform.api.model.ModelAvailabilityFilter> availabilityFilterInstance;
    @Inject
    @Any
    Instance<ChatModelBackend>                                      chatModelBackends;
    @Inject
    @Any
    Instance<io.casehub.platform.agent.router.EmbeddingModelBackend> embeddingModelBackends;


    @Produces
    @ApplicationScoped
    @io.quarkus.arc.DefaultBean
    public io.casehub.platform.agent.router.InMemoryBackendInstanceRegistry backendInstanceRegistry() {
        return new io.casehub.platform.agent.router.InMemoryBackendInstanceRegistry();
    }

    @Produces
    @ApplicationScoped
    public RoutingAgentProvider routingAgentProvider(RoutingAgentConfig config) {
        var manifest = manifestResult.isResolvable()
                       ? java.util.Optional.of(manifestResult.get())
                       : java.util.Optional.<AgentManifestResult>empty();
        var availabilityFilter = availabilityFilterInstance.isResolvable()
                                 ? availabilityFilterInstance.get() : null;
        var poolRegistry = poolRegistryInstance.isResolvable()
                           ? poolRegistryInstance.get() : null;
        return RoutingAgentProvider.create(registry, config.defaultBackend(),
                                           modelRegistry, manifest, availabilityFilter, poolRegistry);
    }

    @Produces
    @ApplicationScoped
    @io.quarkus.arc.DefaultBean
    public ChatModel routingChatModel(RoutingAgentConfig config,
                                      @org.eclipse.microprofile.config.inject.ConfigProperty(
                                              name = "casehub.platform.agent.chat-timeout",
                                              defaultValue = "PT2M") String chatTimeout) {
        java.util.Map<String, ChatModel> backendMap = new java.util.LinkedHashMap<>();
        chatModelBackends.forEach(b -> backendMap.put(b.key(), b.chatModel()));
        ChatModel routing  = new RoutingChatModel(backendMap, modelRegistry, config.defaultBackend(), null);
        ChatModel observed = new io.casehub.platform.agent.router.ObservingChatModel(routing);
        return new io.casehub.platform.agent.router.TimeoutChatModel(observed,
                                                                     java.time.Duration.parse(chatTimeout));
    }

    @Produces
    @ApplicationScoped
    @io.quarkus.arc.DefaultBean
    public dev.langchain4j.model.embedding.EmbeddingModel routingEmbeddingModel(
            io.casehub.platform.agent.router.config.RoutingAgentConfig config) {
        List<io.casehub.platform.agent.router.EmbeddingModelBackend> backendList = new ArrayList<>();
        embeddingModelBackends.forEach(backendList::add);
        return new io.casehub.platform.agent.router.RoutingEmbeddingModel(
                backendList, modelRegistry, config.defaultBackend());
    }


}
