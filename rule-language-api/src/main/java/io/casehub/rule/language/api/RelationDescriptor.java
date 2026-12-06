package io.casehub.rule.language.api;

import java.util.Objects;

/**
 * A relation between two types in the data model.
 *
 * @param memberId   stable identity of this relation
 * @param sourceType the type that owns the relation (e.g. "Customer")
 * @param targetType the type at the other end (e.g. "Invoice")
 * @param direction  whether this is a forward or inverse relation
 * @param javaName   the Java field/getter name (e.g. "invoices")
 */
public record RelationDescriptor(
        MemberId memberId,
        String sourceType,
        String targetType,
        Direction direction,
        String javaName,
        boolean singleValued
) {
    public enum Direction { FORWARD, INVERSE }

    public RelationDescriptor {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(sourceType, "sourceType");
        Objects.requireNonNull(targetType, "targetType");
        Objects.requireNonNull(direction, "direction");
    }

    public RelationDescriptor(MemberId memberId, String sourceType, String targetType,
                              Direction direction, String javaName) {
        this(memberId, sourceType, targetType, direction, javaName, false);
    }
}
