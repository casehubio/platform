package io.casehub.rule.language.admission;

import io.casehub.rule.language.api.ExactStatementEntry;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.StatementKind;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.BindingId;
import io.casehub.rule.language.api.tree.Clause;
import io.casehub.rule.language.api.tree.Op;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAdmissionStoreTest {

    private final Clause sampleTree = new Clause.Compare(
            new Value.Prop(new Thing.Bound(new BindingId(0)),
                    new MemberId(new TypeId("billing", "Invoice"), "total")),
            Op.GT,
            new Value.Literal(10000, "$10,000", null));

    private ExactStatementEntry entry(String key) {
        return new ExactStatementEntry(key, sampleTree, StatementKind.CONDITION, List.of(), "v1");
    }

    @Test
    void admitAndLookup() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("the total is over $10,000"), "tenant1", "default");
        var result = store.lookup("the total is over $10,000", "tenant1", "default");
        assertTrue(result.isPresent());
        assertEquals("the total is over $10,000", result.get().canonicalKey());
    }

    @Test
    void lookupMiss() {
        var store = new InMemoryAdmissionStore();
        var result = store.lookup("nonexistent", "tenant1", "default");
        assertFalse(result.isPresent());
    }

    @Test
    void invalidatePreventsLookup() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("key1"), "t", "ns");
        store.invalidate("key1", "t", "ns");
        assertFalse(store.lookup("key1", "t", "ns").isPresent());
    }

    @Test
    void removeDeletesEntry() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("key1"), "t", "ns");
        store.remove("key1", "t", "ns");
        assertFalse(store.lookup("key1", "t", "ns").isPresent());
    }

    @Test
    void reAdmitSameTreeAfterInvalidateIsNoOp() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("key1"), "t", "ns");
        store.invalidate("key1", "t", "ns");
        store.admit(entry("key1"), "t", "ns");
        assertFalse(store.lookup("key1", "t", "ns").isPresent(),
                "Re-admission with same tree after invalidation is no-op (anti-cycling)");
    }

    @Test
    void admitDifferentTreeAfterInvalidateSucceeds() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("key1"), "t", "ns");
        store.invalidate("key1", "t", "ns");
        var differentTree = new Clause.Compare(
                new Value.Prop(new Thing.Bound(new BindingId(0)),
                        new MemberId(new TypeId("billing", "Invoice"), "total")),
                Op.GE,
                new Value.Literal(10000, "$10,000", null));
        var newEntry = new ExactStatementEntry("key1", differentTree,
                StatementKind.CONDITION, List.of(), "v1");
        store.admit(newEntry, "t", "ns");
        assertTrue(store.lookup("key1", "t", "ns").isPresent(),
                "Re-admission with different tree should succeed");
    }

    @Test
    void tenantAndNamespaceScoping() {
        var store = new InMemoryAdmissionStore();
        store.admit(entry("key1"), "tenant1", "ns1");
        assertFalse(store.lookup("key1", "tenant2", "ns1").isPresent());
        assertFalse(store.lookup("key1", "tenant1", "ns2").isPresent());
        assertTrue(store.lookup("key1", "tenant1", "ns1").isPresent());
    }

    private ExactStatementEntry entryWithSource(String key,
                                                io.casehub.rule.language.api.variation.VariationSource source) {
        return new ExactStatementEntry(key, sampleTree,
                                       StatementKind.CONDITION, List.of(), "v1", source);
    }

    @Test
    void generated_entry_is_excluded_from_active_lookup() {
        var store = new InMemoryAdmissionStore();
        store.admit(entryWithSource("the total is over $10,000",
                                    io.casehub.rule.language.api.variation.VariationSource.GENERATED), "t", "ns");
        assertFalse(store.lookup("the total is over $10,000", "t", "ns").isPresent(),
                    "GENERATED entry must not appear in active lookup");
    }

    @Test
    void generated_entry_is_accessible_via_lookup_pending() {
        var store = new InMemoryAdmissionStore();
        store.admit(entryWithSource("the total is over $10,000",
                                    io.casehub.rule.language.api.variation.VariationSource.GENERATED), "t", "ns");
        assertTrue(store.lookupPending("the total is over $10,000", "t", "ns").isPresent(),
                   "GENERATED entry must be visible via lookupPending");
    }

    @Test
    void transferred_entry_is_excluded_from_active_lookup() {
        var store = new InMemoryAdmissionStore();
        store.admit(entryWithSource("key",
                                    io.casehub.rule.language.api.variation.VariationSource.TRANSFERRED), "t", "ns");
        assertFalse(store.lookup("key", "t", "ns").isPresent());
        assertTrue(store.lookupPending("key", "t", "ns").isPresent());
    }

    @Test
    void manual_entry_is_active_immediately() {
        var store = new InMemoryAdmissionStore();
        store.admit(entryWithSource("key",
                                    io.casehub.rule.language.api.variation.VariationSource.MANUAL), "t", "ns");
        assertTrue(store.lookup("key", "t", "ns").isPresent());
        assertFalse(store.lookupPending("key", "t", "ns").isPresent());
    }

    @Test
    void confirmed_entry_is_active_immediately() {
        var store = new InMemoryAdmissionStore();
        store.admit(entryWithSource("key",
                                    io.casehub.rule.language.api.variation.VariationSource.CONFIRMED), "t", "ns");
        assertTrue(store.lookup("key", "t", "ns").isPresent());
        assertFalse(store.lookupPending("key", "t", "ns").isPresent());
    }

    @Test
    void variation_isPending_true_for_generated_and_transferred() {
        assertTrue(new io.casehub.rule.language.api.variation.Variation(
                "id", "scope", "shape", List.of(), List.of(), java.util.Map.of(), "origin",
                io.casehub.rule.language.api.variation.VariationSource.GENERATED).isPending());
        assertTrue(new io.casehub.rule.language.api.variation.Variation(
                "id", "scope", "shape", List.of(), List.of(), java.util.Map.of(), "origin",
                io.casehub.rule.language.api.variation.VariationSource.TRANSFERRED).isPending());
        assertFalse(new io.casehub.rule.language.api.variation.Variation(
                "id", "scope", "shape", List.of(), List.of(), java.util.Map.of(), "origin",
                io.casehub.rule.language.api.variation.VariationSource.MANUAL).isPending());
    }

    @Test
    void variation_default_source_is_manual() {
        var v = new io.casehub.rule.language.api.variation.Variation(
                "id", "scope", "shape", List.of(), List.of(), java.util.Map.of(), "origin");
        assertEquals(io.casehub.rule.language.api.variation.VariationSource.MANUAL, v.source());
        assertFalse(v.isPending());
    }
}
