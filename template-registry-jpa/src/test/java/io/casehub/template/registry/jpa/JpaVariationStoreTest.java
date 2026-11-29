package io.casehub.template.registry.jpa;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import static org.assertj.core.api.Assertions.assertThat;

class JpaVariationStoreTest {

    private static EntityManagerFactory emf;
    private EntityManager em;
    private JpaVariationStore store;

    @BeforeAll
    static void initEmf() {
        emf = Persistence.createEntityManagerFactory("test-template-registry");
    }

    @AfterAll
    static void closeEmf() {
        if (emf != null) emf.close();
    }

    @BeforeEach
    void setUp() {
        em = emf.createEntityManager();
        store = new JpaVariationStore(em);
        em.getTransaction().begin();
        em.createQuery("DELETE FROM LearnedVariationEntity").executeUpdate();
        em.getTransaction().commit();
        em.getTransaction().begin();
    }

    @AfterEach
    void tearDown() {
        if (em.getTransaction().isActive()) em.getTransaction().rollback();
        em.close();
    }

    @Test
    void save_andLoadAll_roundTrips() {
        store.save("ns1", "template1", "pattern ${x}");
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns1");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.get(0).namespace()).isEqualTo("ns1");
        assertThat(loaded.get(0).templateName()).isEqualTo("template1");
        assertThat(loaded.get(0).pattern()).isEqualTo("pattern ${x}");
        assertThat(loaded.get(0).learnedAt()).isNotNull();
    }

    @Test
    void save_duplicateIsIdempotent() {
        store.save("ns1", "template1", "pattern ${x}");
        store.save("ns1", "template1", "pattern ${x}");
        em.getTransaction().commit();
        em.getTransaction().begin();

        assertThat(store.loadAll("ns1")).hasSize(1);
    }

    @Test
    void loadAll_returnsEmptyForUnknownNamespace() {
        assertThat(store.loadAll("unknown")).isEmpty();
    }

    @Test
    void delete_removesSingleVariation() {
        store.save("ns1", "template1", "pattern ${x}");
        store.save("ns1", "template1", "other ${y}");
        em.getTransaction().commit();
        em.getTransaction().begin();

        store.delete("ns1", "template1", "pattern ${x}");
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns1");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.get(0).pattern()).isEqualTo("other ${y}");
    }

    @Test
    void deleteAll_removesAllForNamespace() {
        store.save("ns1", "template1", "pattern ${x}");
        store.save("ns1", "template2", "other ${y}");
        store.save("ns2", "template1", "keep ${z}");
        em.getTransaction().commit();
        em.getTransaction().begin();

        store.deleteAll("ns1");
        em.getTransaction().commit();
        em.getTransaction().begin();

        assertThat(store.loadAll("ns1")).isEmpty();
        assertThat(store.loadAll("ns2")).hasSize(1);
    }
}
