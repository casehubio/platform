package io.casehub.rule.language.verification;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DiscreteTest {

    @Test
    void intersectEmptyForContradiction() {
        var a = new Discrete(Set.of("PAID"));
        var b = new Discrete(Set.of("OVERDUE"));
        assertTrue(a.intersect(b).isEmpty());
    }

    @Test
    void intersectSameValuePasses() {
        var a = new Discrete(Set.of("PAID"));
        var b = new Discrete(Set.of("PAID", "OVERDUE"));
        var result = a.intersect(b);
        assertFalse(result.isEmpty());
        assertEquals(Set.of("PAID"), result.values());
    }

    @Test
    void complementWithDomain() {
        var a = new Discrete(Set.of("PAID"));
        var domain = Set.of("PAID", "OVERDUE", "PENDING");
        var result = a.complement(domain);
        assertEquals(Set.of("OVERDUE", "PENDING"), result.values());
    }

    @Test
    void unionCombinesSets() {
        var a = new Discrete(Set.of("PAID"));
        var b = new Discrete(Set.of("OVERDUE"));
        assertEquals(Set.of("PAID", "OVERDUE"), a.union(b).values());
    }

    @Test
    void containsDetectsSubset() {
        var wider = new Discrete(Set.of("PAID", "OVERDUE", "PENDING"));
        var narrower = new Discrete(Set.of("PAID"));
        assertTrue(wider.contains(narrower));
        assertFalse(narrower.contains(wider));
    }

    @Test
    void emptyDiscreteIsEmpty() {
        assertTrue(new Discrete(Set.of()).isEmpty());
    }
}
