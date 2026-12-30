package io.casehub.platform.agent;

import io.quarkus.arc.DefaultBean;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@DefaultBean
@ApplicationScoped
public class NoOpAgentProvider implements AgentProvider {

    private static final Logger LOG = Logger.getLogger(NoOpAgentProvider.class);

    @Override
    public Multi<AgentEvent> invoke(final AgentSessionConfig config) {
        LOG.warn("NoOpAgentProvider is active — add a real agent backend to the classpath");
        return Multi.createFrom().empty();
    }

    @Override
    public AgentSession openSession(final AgentSessionInit init) {
        LOG.warn("NoOpAgentProvider is active — add a real agent backend to the classpath");
        return new NoOpAgentSession();
    }
}
