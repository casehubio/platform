package io.casehub.rule.language.api.variation;

/**
 * Provenance of a variation entry — determines initial trust level and
 * whether the variation starts in a pending state requiring approval.
 */
public enum VariationSource {
    /** Operator-authored; trusted immediately. */
    MANUAL,
    /** User-confirmed resolution; trusted immediately. */
    CONFIRMED,
    /** LLM-generated phrasing not yet confirmed; pending approval. */
    GENERATED,
    /** Copied from another namespace; unverified, pending approval. */
    TRANSFERRED
}
