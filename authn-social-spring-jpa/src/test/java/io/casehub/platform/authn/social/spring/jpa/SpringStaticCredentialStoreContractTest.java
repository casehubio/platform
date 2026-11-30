package io.casehub.platform.authn.social.spring.jpa;

import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.authn.social.jpa.StaticCredentialEntity;
import io.casehub.platform.testing.authn.AbstractStaticCredentialStoreTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Duration;

@DataJpaTest
@Import(SpringStaticCredentialStoreContractTest.TestConfig.class)
class SpringStaticCredentialStoreContractTest extends AbstractStaticCredentialStoreTest {

    @Configuration
    @AutoConfigurationPackage
    @EnableJpaRepositories(basePackageClasses = StaticCredentialRepository.class)
    @EntityScan(basePackageClasses = StaticCredentialEntity.class)
    static class TestConfig {
        @Bean
        SpringStaticCredentialStore springStaticCredentialStore(StaticCredentialRepository repo) {
            return new SpringStaticCredentialStore(repo, Duration.ofHours(24));
        }
    }

    @Autowired
    private StaticCredentialStore springStore;

    @Autowired
    private StaticCredentialRepository repo;

    @Override
    protected StaticCredentialStore createStore() {
        return springStore;
    }

    @BeforeEach
    void cleanTable() {
        repo.deleteAll();
        repo.flush();
    }
}
