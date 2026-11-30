package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RuleModelLockTest {

    @TempDir Path tmp;

    @Test
    void lock_roundtrip() throws Exception {
        var descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        var lockFile = tmp.resolve("lock.json");
        RuleModelLock.write(descriptor, lockFile);
        assertTrue(Files.exists(lockFile));
        var lock = RuleModelLock.load("billing", lockFile);
        assertDoesNotThrow(() -> lock.verify(descriptor));
    }

    @Test
    void lock_detects_removed_member() throws Exception {
        var full = new ReflectionModelProvider().build("billing", Customer.class);
        var lockFile = tmp.resolve("lock.json");
        RuleModelLock.write(full, lockFile);
        var lock = RuleModelLock.load("billing", lockFile);

        var reduced = new SimpleModelDescriptor(
                "billing",
                Map.of("Invoice", full.type("Invoice")),
                Map.of("Invoice", List.of()),
                Map.of());
        var ex = assertThrows(IdentityLockViolation.class, () -> lock.verify(reduced));
        assertFalse(ex.violations().isEmpty());
    }

    @Test
    void lock_detects_removed_type() throws Exception {
        var full = new ReflectionModelProvider().build("billing", Customer.class);
        var lockFile = tmp.resolve("lock.json");
        RuleModelLock.write(full, lockFile);
        var lock = RuleModelLock.load("billing", lockFile);

        var reduced = new SimpleModelDescriptor(
                "billing",
                Map.of("Invoice", full.type("Invoice")),
                Map.of("Invoice", full.propertiesOf("Invoice")),
                Map.of());
        var ex = assertThrows(IdentityLockViolation.class, () -> lock.verify(reduced));
        assertTrue(ex.violations().stream().anyMatch(v -> v.contains("Customer")));
    }

    @Test
    void lock_file_is_readable_text() throws Exception {
        var descriptor = new ReflectionModelProvider().build("billing", Customer.class);
        var lockFile = tmp.resolve("lock.json");
        RuleModelLock.write(descriptor, lockFile);
        var content = Files.readString(lockFile);
        assertTrue(content.contains("Customer"));
        assertTrue(content.contains("Invoice"));
        assertTrue(content.contains("total"));
    }
}
