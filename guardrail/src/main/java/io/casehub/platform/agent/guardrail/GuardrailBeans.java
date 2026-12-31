package io.casehub.platform.agent.guardrail;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class GuardrailBeans {

    @Produces
    @ApplicationScoped
    MaxTokenInputGuardrail maxTokenInputGuardrail(
            @ConfigProperty(name = "casehub.guardrail.max-input-tokens", defaultValue = "100000") int maxTokens) {
        return new MaxTokenInputGuardrail(maxTokens);
    }

    @Produces
    @ApplicationScoped
    JsonSchemaOutputGuardrail jsonSchemaOutputGuardrail() {
        return new JsonSchemaOutputGuardrail();
    }
}
