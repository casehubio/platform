package io.casehub.template.registry.jpa;

import io.casehub.template.registry.VariationStore;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class JpaVariationStore implements VariationStore {

    private final EntityManager em;

    public JpaVariationStore(EntityManager em) {
        this.em = Objects.requireNonNull(em, "em");
    }

    @Override
    public void save(String namespace, String templateName, String pattern) {
        boolean exists = em.createQuery(
                        "SELECT COUNT(e) FROM LearnedVariationEntity e " +
                        "WHERE e.namespace = :ns AND e.templateName = :tn AND e.pattern = :p",
                        Long.class)
                .setParameter("ns", namespace)
                .setParameter("tn", templateName)
                .setParameter("p", pattern)
                .getSingleResult() > 0;
        if (!exists) {
            var entity = new LearnedVariationEntity();
            entity.namespace = namespace;
            entity.templateName = templateName;
            entity.pattern = pattern;
            entity.learnedAt = Instant.now();
            em.persist(entity);
        }
    }

    @Override
    public List<LearnedVariation> loadAll(String namespace) {
        return em.createQuery(
                        "SELECT e FROM LearnedVariationEntity e WHERE e.namespace = :ns",
                        LearnedVariationEntity.class)
                .setParameter("ns", namespace)
                .getResultList()
                .stream()
                .map(e -> new LearnedVariation(e.namespace, e.templateName,
                        e.pattern, e.learnedAt))
                .toList();
    }

    @Override
    public void delete(String namespace, String templateName, String pattern) {
        em.createQuery(
                        "DELETE FROM LearnedVariationEntity e " +
                        "WHERE e.namespace = :ns AND e.templateName = :tn AND e.pattern = :p")
                .setParameter("ns", namespace)
                .setParameter("tn", templateName)
                .setParameter("p", pattern)
                .executeUpdate();
    }

    @Override
    public void deleteAll(String namespace) {
        em.createQuery("DELETE FROM LearnedVariationEntity e WHERE e.namespace = :ns")
                .setParameter("ns", namespace)
                .executeUpdate();
    }
}
