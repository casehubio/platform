package io.casehub.template.registry.jpa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.template.registry.ClassificationCacheStore;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class JpaClassificationCacheStore implements ClassificationCacheStore {

    private static final TypeReference<Map<String, String>> MAP_TYPE =
            new TypeReference<>() {};

    private final EntityManager em;
    private final ObjectMapper objectMapper;

    public JpaClassificationCacheStore(EntityManager em, ObjectMapper objectMapper) {
        this.em = Objects.requireNonNull(em, "em");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public void saveClassification(String namespace, String input,
                                   String templateName, Map<String, String> fields,
                                   double confidence, String suggestedVariation,
                                   Instant insertedAt) {
        upsert(namespace, input, CacheEntryType.CLASSIFICATION,
                templateName, null, serializeFields(fields),
                confidence, suggestedVariation, null, insertedAt);
    }

    @Override
    public void saveClassificationNegative(String namespace, String input,
                                           Instant insertedAt) {
        upsert(namespace, input, CacheEntryType.CLASSIFICATION_NEGATIVE,
                null, null, null, null, null, null, insertedAt);
    }

    @Override
    public void saveEmbedding(String namespace, String input,
                              String templateName, int patternIndex,
                              Map<String, String> fields, double similarity,
                              Instant insertedAt) {
        upsert(namespace, input, CacheEntryType.EMBEDDING,
                templateName, patternIndex, serializeFields(fields),
                null, null, similarity, insertedAt);
    }

    @Override
    public void saveEmbeddingNegative(String namespace, String input,
                                      Instant insertedAt) {
        upsert(namespace, input, CacheEntryType.EMBEDDING_NEGATIVE,
                null, null, null, null, null, null, insertedAt);
    }

    @Override
    public List<CachedEntry> loadAll(String namespace) {
        return em.createQuery(
                        "SELECT e FROM ClassificationCacheEntity e WHERE e.namespace = :ns",
                        ClassificationCacheEntity.class)
                .setParameter("ns", namespace)
                .getResultList()
                .stream()
                .map(this::toEntry)
                .toList();
    }

    @Override
    public void deleteExpired(Instant cutoff) {
        em.createQuery("DELETE FROM ClassificationCacheEntity e WHERE e.insertedAt < :cutoff")
                .setParameter("cutoff", cutoff)
                .executeUpdate();
    }

    @Override
    public void deleteAll(String namespace) {
        em.createQuery("DELETE FROM ClassificationCacheEntity e WHERE e.namespace = :ns")
                .setParameter("ns", namespace)
                .executeUpdate();
    }

    private void upsert(String namespace, String input, CacheEntryType entryType,
                        String templateName, Integer patternIndex, String fields,
                        Double confidence, String suggestedVariation, Double similarity,
                        Instant insertedAt) {
        var existing = em.createQuery(
                        "SELECT e FROM ClassificationCacheEntity e " +
                        "WHERE e.namespace = :ns AND e.input = :inp AND e.entryType = :et",
                        ClassificationCacheEntity.class)
                .setParameter("ns", namespace)
                .setParameter("inp", input)
                .setParameter("et", entryType)
                .getResultList();
        ClassificationCacheEntity entity;
        if (existing.isEmpty()) {
            entity = new ClassificationCacheEntity();
            entity.namespace = namespace;
            entity.input = input;
            entity.entryType = entryType;
        } else {
            entity = existing.get(0);
        }
        entity.templateName = templateName;
        entity.patternIndex = patternIndex;
        entity.fields = fields;
        entity.confidence = confidence;
        entity.suggestedVariation = suggestedVariation;
        entity.similarity = similarity;
        entity.insertedAt = insertedAt;
        if (existing.isEmpty()) {
            em.persist(entity);
        } else {
            em.merge(entity);
        }
    }

    private CachedEntry toEntry(ClassificationCacheEntity e) {
        return switch (e.entryType) {
            case CLASSIFICATION -> new CachedEntry.Classification(
                    e.namespace, e.input, e.templateName,
                    deserializeFields(e.fields), e.confidence,
                    e.suggestedVariation, e.insertedAt);
            case CLASSIFICATION_NEGATIVE -> new CachedEntry.ClassificationNegative(
                    e.namespace, e.input, e.insertedAt);
            case EMBEDDING -> new CachedEntry.Embedding(
                    e.namespace, e.input, e.templateName,
                    e.patternIndex != null ? e.patternIndex : -1,
                    deserializeFields(e.fields),
                    e.similarity != null ? e.similarity : -1.0,
                    e.insertedAt);
            case EMBEDDING_NEGATIVE -> new CachedEntry.EmbeddingNegative(
                    e.namespace, e.input, e.insertedAt);
        };
    }

    private String serializeFields(Map<String, String> fields) {
        if (fields == null || fields.isEmpty()) {return null;}
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize fields", e);
        }
    }

    private Map<String, String> deserializeFields(String json) {
        if (json == null || json.isBlank()) {return Map.of();}
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize fields", e);
        }
    }
}
