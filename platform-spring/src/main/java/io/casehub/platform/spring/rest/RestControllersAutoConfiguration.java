package io.casehub.platform.spring.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.platform.acl.admin.AclServiceCore;
import io.casehub.platform.api.acl.AccessControlProvider;
import io.casehub.platform.api.identity.CurrentPrincipal;
import io.casehub.platform.api.preferences.PreferenceSchemaRegistry;
import io.casehub.platform.callback.client.CallbackDispatcher;
import io.casehub.platform.preferences.editor.PreferenceSchemaService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class RestControllersAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(PreferenceSchemaRegistry.class)
    public PreferenceSchemaService preferenceSchemaService(PreferenceSchemaRegistry registry) {
        return new PreferenceSchemaService(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public CallbackDispatcher callbackDispatcher(ObjectMapper objectMapper) {
        return new CallbackDispatcher(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(AccessControlProvider.class)
    public AclServiceCore aclServiceCore(AccessControlProvider acl, CurrentPrincipal principal) {
        return new AclServiceCore(acl, principal);
    }
}
