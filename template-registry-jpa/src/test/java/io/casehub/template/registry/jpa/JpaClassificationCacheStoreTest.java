package io.casehub.template.registry.jpa;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.template.registry.ClassificationCacheStore;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JpaClassificationCacheStoreTest {

    private static EntityManagerFactory emf;
    private EntityManager em;
    private JpaClassificationCacheStore store;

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
        store = new JpaClassificationCacheStore(em, new ObjectMapper());
        em.getTransaction().begin();
        em.createQuery("DELETE FROM ClassificationCacheEntity").executeUpdate();
        em.getTransaction().commit();
        em.getTransaction().begin();
    }

    @AfterEach
    void tearDown() {
        if (em.getTransaction().isActive()) em.getTransaction().rollback();
        em.close();
    }

    @Test
    void saveClassification_andLoadAll_roundTrips() {
        var now = Instant.now();
        store.saveClassification("ns", "input text", "template1",
                Map.of("k", "v"), 0.95, "variation ${x}", now);
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.get(0)).isInstanceOf(
                ClassificationCacheStore.CachedEntry.Classification.class);
        var c = (ClassificationCacheStore.CachedEntry.Classification) loaded.get(0);
        assertThat(c.templateName()).isEqualTo("template1");
        assertThat(c.fields()).containsEntry("k", "v");
        assertThat(c.confidence()).isEqualTo(0.95);
        assertThat(c.suggestedVariation()).isEqualTo("variation ${x}");
    }

    @Test
    void saveClassificationNegative_andLoadAll_roundTrips() {
        store.saveClassificationNegative("ns", "unmatched", Instant.now());
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.get(0)).isInstanceOf(
                ClassificationCacheStore.CachedEntry.ClassificationNegative.class);
    }

    @Test
    void saveClassification_upsertReplacesExisting() {
        store.saveClassification("ns", "input", "t1",
                Map.of(), 0.8, "v1", Instant.now());
        em.getTransaction().commit();
        em.getTransaction().begin();

        store.saveClassification("ns", "input", "t2",
                Map.of("a", "b"), 0.95, "v2", Instant.now());
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns");
        assertThat(loaded).hasSize(1);
        var c = (ClassificationCacheStore.CachedEntry.Classification) loaded.get(0);
        assertThat(c.templateName()).isEqualTo("t2");
        assertThat(c.confidence()).isEqualTo(0.95);
    }

    @Test
    void deleteExpired_removesOldEntries() {
        var old = Instant.now().minus(2, ChronoUnit.HOURS);
        var recent = Instant.now();
        store.saveClassification("ns", "old-input", "t1",
                Map.of(), 0.9, "v1", old);
        store.saveClassification("ns", "new-input", "t2",
                Map.of(), 0.9, "v2", recent);
        em.getTransaction().commit();
        em.getTransaction().begin();

        store.deleteExpired(Instant.now().minus(1, ChronoUnit.HOURS));
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns");
        assertThat(loaded).hasSize(1);
        var c = (ClassificationCacheStore.CachedEntry.Classification) loaded.get(0);
        assertThat(c.input()).isEqualTo("new-input");
    }

    @Test
    void deleteAll_removesAllForNamespace() {
        store.saveClassification("ns1", "input", "t1",
                Map.of(), 0.9, "v1", Instant.now());
        store.saveClassification("ns2", "input", "t2",
                Map.of(), 0.9, "v2", Instant.now());
        em.getTransaction().commit();
        em.getTransaction().begin();

        store.deleteAll("ns1");
        em.getTransaction().commit();
        em.getTransaction().begin();

        assertThat(store.loadAll("ns1")).isEmpty();
        assertThat(store.loadAll("ns2")).hasSize(1);
    }

    @Test
    void saveEmbedding_andLoadAll_roundTrips() {
        store.saveEmbedding("ns", "input", "template1", 2,
                Map.of("x", "y"), 0.85, Instant.now());
        em.getTransaction().commit();
        em.getTransaction().begin();

        var loaded = store.loadAll("ns");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.get(0)).isInstanceOf(
                ClassificationCacheStore.CachedEntry.Embedding.class);
        var e = (ClassificationCacheStore.CachedEntry.Embedding) loaded.get(0);
        assertThat(e.templateName()).isEqualTo("template1");
        assertThat(e.patternIndex()).isEqualTo(2);
        assertThat(e.similarity()).isEqualTo(0.85);
    }
}
