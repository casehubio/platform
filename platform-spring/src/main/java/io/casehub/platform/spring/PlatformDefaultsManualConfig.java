package io.casehub.platform.spring;

import io.casehub.platform.api.identity.CurrentPrincipal;
import io.casehub.platform.api.preferences.PreferenceProvider;
import io.casehub.platform.api.process.CommandPattern;
import io.casehub.platform.api.process.DefaultProcessExecutor;
import io.casehub.platform.api.process.ProcessExecutor;
import io.casehub.platform.mock.MockCurrentPrincipal;
import io.casehub.platform.mock.MockPreferenceProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import java.util.List;

@AutoConfiguration
@AutoConfigureBefore(name = "io.casehub.platform.spring.PlatformAutoConfiguration")
public class PlatformDefaultsManualConfig {

    @Bean
    @ConditionalOnMissingBean(CurrentPrincipal.class)
    public MockCurrentPrincipal mockCurrentPrincipal(
            @Value("${casehub.platform.principal.actorId:system}") String actorId,
            @Value("${casehub.platform.principal.groups:}") List<String> groups,
            @Value("${casehub.tenancy.default-id:278776f9-e1b0-46fb-9032-8bddebdcf9ce}") String tenancyId,
            @Value("${casehub.platform.principal.crossTenantAdmin:false}") boolean crossTenantAdmin) {
        return new MockCurrentPrincipal(actorId, groups, tenancyId, crossTenantAdmin);
    }

    @Bean
    @ConditionalOnMissingBean(PreferenceProvider.class)
    public MockPreferenceProvider mockPreferenceProvider() {
        return new MockPreferenceProvider();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.authn.ServiceConnectionProvider.class)
    public io.casehub.platform.mock.NoOpServiceConnectionProvider noOpServiceConnectionProvider() {
        return new io.casehub.platform.mock.NoOpServiceConnectionProvider();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.identity.UserProfileSource.class)
    public io.casehub.platform.mock.NoOpUserProfileSource noOpUserProfileSource() {
        return new io.casehub.platform.mock.NoOpUserProfileSource();
    }


    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.preferences.PreferenceStore.class)
    public io.casehub.platform.mock.NoOpPreferenceStore noOpPreferenceStore() {
        return new io.casehub.platform.mock.NoOpPreferenceStore();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.acl.AccessControlProvider.class)
    public io.casehub.platform.acl.NoOpAccessControlProvider noOpAccessControlProvider() {
        return new io.casehub.platform.acl.NoOpAccessControlProvider();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.expression.ExpressionEngineRegistry.class)
    public io.casehub.platform.expression.NoOpExpressionEngineRegistry noOpExpressionEngineRegistry() {
        return new io.casehub.platform.expression.NoOpExpressionEngineRegistry();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.agent.AgentConcurrencyGate.class)
    public io.casehub.platform.agent.AgentConcurrencyGate noOpAgentConcurrencyGate() {
        return () -> false;
    }


    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.credentials.LlmCredentialStore.class)
    public io.casehub.platform.credentials.NoOpLlmCredentialStore noOpLlmCredentialStore() {
        return new io.casehub.platform.credentials.NoOpLlmCredentialStore();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.authn.StaticCredentialStore.class)
    public io.casehub.platform.authn.NoOpStaticCredentialStore noOpStaticCredentialStore() {
        return new io.casehub.platform.authn.NoOpStaticCredentialStore();
    }

    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.credentials.AppCredentialProvider.class)
    public io.casehub.platform.credentials.NoOpAppCredentialProvider noOpAppCredentialProvider() {
        return new io.casehub.platform.credentials.NoOpAppCredentialProvider();
    }


    @Bean
    @ConditionalOnMissingBean(io.casehub.platform.api.nlp.TextNormaliser.class)
    public io.casehub.platform.api.nlp.TextNormaliser textNormaliser() {
        return new io.casehub.platform.api.nlp.CaseFoldingTextNormaliser();
    }

    @Bean
    @ConditionalOnMissingBean(ProcessExecutor.class)
    public ProcessExecutor processExecutor(
            @Value("${casehub.invoke.process.allowed-commands:}") List<String> allowedCommands) {
        if (allowedCommands.isEmpty()) {
            return new DefaultProcessExecutor();
        }
        var patterns = allowedCommands.stream()
                .map(PlatformDefaultsManualConfig::parseCommandPattern)
                .toList();
        return new DefaultProcessExecutor(patterns);
    }

    private static CommandPattern parseCommandPattern(String spec) {
        var segments = List.of(spec.split("\\s+"));
        boolean hasGlob = segments.stream().anyMatch(s -> s.contains("*"));
        return new CommandPattern(segments,
                hasGlob ? CommandPattern.MatchMode.GLOB : CommandPattern.MatchMode.EXACT);
    }
}
