package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.StaticCredentialStore;
import io.casehub.platform.testing.authn.AbstractStaticCredentialStoreTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.time.Duration;
import java.util.Map;

class JpaStaticCredentialStoreTest extends AbstractStaticCredentialStoreTest {

    private static EntityManagerFactory emf;
    private EntityManager em;

    @BeforeAll
    static void createFactory() {
        emf = Persistence.createEntityManagerFactory("test-unit", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:h2:mem:authn_social_test;DB_CLOSE_DELAY=-1",
                "jakarta.persistence.jdbc.driver", "org.h2.Driver",
                "hibernate.hbm2ddl.auto", "create-drop",
                "hibernate.show_sql", "false"
        ));
    }

    @AfterAll
    static void closeFactory() {
        if (emf != null) emf.close();
    }

    @Override
    @BeforeEach
    protected void setUp() {
        em = emf.createEntityManager();
        em.getTransaction().begin();
        super.setUp();
    }

    @AfterEach
    void cleanUp() {
        if (em != null) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            em.close();
        }
    }

    @Override
    protected StaticCredentialStore createStore() {
        var jpaStore = new JpaStaticCredentialStore();
        try {
            var emField = JpaStaticCredentialStore.class.getDeclaredField("em");
            emField.setAccessible(true);
            emField.set(jpaStore, em);
            var ttlField = JpaStaticCredentialStore.class.getDeclaredField("gracePeriodTtl");
            ttlField.setAccessible(true);
            ttlField.set(jpaStore, Duration.ofHours(24));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        return jpaStore;
    }
}
