package io.casehub.template.registry.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "learned_variation",
       uniqueConstraints = @UniqueConstraint(
               name = "uq_learned_variation",
               columnNames = {"namespace", "template_name", "pattern"}),
       indexes = @Index(name = "idx_lv_namespace", columnList = "namespace"))
public class LearnedVariationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(nullable = false)
    public String namespace;

    @Column(name = "template_name", nullable = false)
    public String templateName;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String pattern;

    @Column(name = "learned_at", nullable = false)
    public Instant learnedAt;
}
