package io.casehub.template.registry.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "classification_cache",
       uniqueConstraints = @UniqueConstraint(
               name = "uq_classification_cache",
               columnNames = {"namespace", "input", "entry_type"}),
       indexes = {
               @Index(name = "idx_cc_namespace", columnList = "namespace"),
               @Index(name = "idx_cc_inserted_at", columnList = "inserted_at")
       })
public class ClassificationCacheEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(nullable = false)
    public String namespace;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String input;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 30)
    public CacheEntryType entryType;

    @Column(name = "template_name")
    public String templateName;

    @Column(name = "pattern_index")
    public Integer patternIndex;

    @Column(columnDefinition = "TEXT")
    public String fields;

    public Double confidence;

    @Column(name = "suggested_variation")
    public String suggestedVariation;

    public Double similarity;

    @Column(name = "inserted_at", nullable = false)
    public Instant insertedAt;
}
