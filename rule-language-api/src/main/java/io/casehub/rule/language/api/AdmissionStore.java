package io.casehub.rule.language.api;

import java.util.Optional;

public interface AdmissionStore {
    Optional<ExactStatementEntry> lookup(String canonicalKey, String tenant, String namespace);

    /**
     * Returns pending entries (GENERATED/TRANSFERRED) that have not yet been approved.
     */
    java.util.Optional<ExactStatementEntry> lookupPending(String canonicalKey, String tenant, String namespace);


    void admit(ExactStatementEntry entry, String tenant, String namespace);

    void invalidate(String canonicalKey, String tenant, String namespace);

    void remove(String canonicalKey, String tenant, String namespace);
}
