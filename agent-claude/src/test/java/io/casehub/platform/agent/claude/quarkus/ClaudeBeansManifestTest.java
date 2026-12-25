package io.casehub.platform.agent.claude.quarkus;

import io.casehub.platform.agent.CachePolicy;
import io.casehub.platform.agent.claude.AnthropicChatModelProperties;
import io.casehub.platform.agent.claude.config.AnthropicChatModelConfig;
import io.casehub.platform.agent.config.AgentManifestResult;
import jakarta.enterprise.inject.Instance;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClaudeBeansManifestTest {

    // --- Anthropic HTTP API helpers ---

    @Test
    void anthropic_manifestModelOverridesConfig() {
        Map<String, String> mp = Map.of("default-model", "claude-3-haiku");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.defaultModel()).isEqualTo("claude-3-haiku");
    }

    @Test
    void anthropic_configModelUsedWhenAbsentFromManifest() {
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(Map.of(), anthropicConfig());
        assertThat(props.defaultModel()).isEqualTo("claude-sonnet-4-20250514");
    }

    @Test
    void anthropic_manifestMaxTokensOverridesConfig() {
        Map<String, String> mp = Map.of("max-tokens", "4096");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.maxTokens()).isEqualTo(4096);
    }

    @Test
    void anthropic_manifestCachePolicyOverridesConfig() {
        Map<String, String> mp = Map.of("cache-policy", "NONE");
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(mp, anthropicConfig());
        assertThat(props.cachePolicy()).isEqualTo(CachePolicy.NONE);
    }

    @Test
    void anthropic_apiKeyAlwaysFromConfig() {
        AnthropicChatModelProperties props = ClaudeBeans.resolveAnthropicProperties(Map.of(), anthropicConfig());
        assertThat(props.apiKey()).contains("sk-test");
    }

    // --- manifestProps helper ---

    @Test
    void manifestProps_returnsEmptyWhenNotResolvable() {
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(false);
        assertThat(ClaudeBeans.manifestProps(inst, "anthropic")).isEmpty();
    }

    @Test
    void manifestProps_returnsVendorMapWhenResolvable() {
        AgentManifestResult result = new AgentManifestResult(
                Map.of(), null, List.of(),
                Map.of("anthropic", Map.of("default-model", "claude-3-haiku")));
        @SuppressWarnings("unchecked")
        Instance<AgentManifestResult> inst = mock(Instance.class);
        when(inst.isResolvable()).thenReturn(true);
        when(inst.get()).thenReturn(result);
        assertThat(ClaudeBeans.manifestProps(inst, "anthropic"))
                .containsEntry("default-model", "claude-3-haiku");
    }

    // --- stubs ---

    private static AnthropicChatModelConfig anthropicConfig() {
        return new AnthropicChatModelConfig() {
            public Optional<String> apiKey() {return Optional.of("sk-test");}

            public String defaultModel()     {return "claude-sonnet-4-20250514";}

            public int maxTokens()           {return 8192;}

            public CachePolicy cachePolicy() {return CachePolicy.SYSTEM_AND_TOOLS;}
        };
    }

}
