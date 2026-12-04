package io.casehub.template.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CriticalWordTableTest {

    @Test
    void loadDefault_notEmpty() {
        var table = CriticalWordTable.loadDefault();
        assertFalse(table.equivalences().isEmpty());
        assertFalse(table.contractions().isEmpty());
        assertFalse(table.verbForms().isEmpty());
    }

    @Test
    void exactMatch() {
        var table = CriticalWordTable.loadDefault();
        assertTrue(table.matches("approve", "approve"));
        assertTrue(table.matches("approve", "Approve"));
    }

    @Test
    void equivalenceMatch() {
        var table = CriticalWordTable.loadDefault();
        assertTrue(table.matches("greater than", "more than"));
        assertTrue(table.matches("more than", "greater than"));
    }

    @Test
    void contractionMatch() {
        var table = CriticalWordTable.loadDefault();
        assertTrue(table.matches("is not", "isn't"));
    }

    @Test
    void verbFormMatch() {
        var table = CriticalWordTable.loadDefault();
        assertTrue(table.matches("approve", "approves"));
        assertTrue(table.matches("approve", "approved"));
    }

    @Test
    void noMatch() {
        var table = CriticalWordTable.loadDefault();
        assertFalse(table.matches("approve", "reject"));
    }
}
