package io.casehub.template.registry;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NamespaceMatchConfigTest {

    @Test
    void defaults() {
        var config = new NamespaceMatchConfig();
        assertFalse(config.completeMatchMode());
        assertFalse(config.governance());
        assertEquals(NamespaceMatchConfig.LiteralMode.LEMMA, config.literalMode());
    }

    @Test
    void customValues() {
        var config = new NamespaceMatchConfig(true, true, NamespaceMatchConfig.LiteralMode.SURFACE);
        assertTrue(config.completeMatchMode());
        assertTrue(config.governance());
        assertEquals(NamespaceMatchConfig.LiteralMode.SURFACE, config.literalMode());
    }

    @Test
    void approvalRequiredDefaultsFalse() {
        var config = new NamespaceMatchConfig();
        assertFalse(config.approvalRequired());
    }

    @Test
    void approvalRequiredExplicitViaThreeArgConstructor() {
        var config = new NamespaceMatchConfig(false, false, NamespaceMatchConfig.LiteralMode.LEMMA);
        assertFalse(config.approvalRequired());
    }

    @Test
    void approvalRequiredExplicit() {
        var config = new NamespaceMatchConfig(false, false, NamespaceMatchConfig.LiteralMode.LEMMA, true);
        assertTrue(config.approvalRequired());
    }


    @Test
    void matchedComplete() {
        var matched = new TemplateMatch.Matched("ns", "t", 0, Map.of(), 1.0, 0, true);
        assertTrue(matched.complete());
    }

    @Test
    void matchedNotComplete() {
        var matched = new TemplateMatch.Matched("ns", "t", 0, Map.of(), 1.0, 0, false);
        assertFalse(matched.complete());
    }

    @Test
    void matchedBackwardCompatConstructor() {
        var matched = new TemplateMatch.Matched("ns", "t", 0, Map.of(), 1.0, 0);
        assertFalse(matched.complete());
    }

    @Test
    void namespaceWithConfig() {
        var config = new NamespaceMatchConfig(true, false, NamespaceMatchConfig.LiteralMode.SURFACE);
        var ns = new TemplateNamespace("test",
                Map.of("t", new TemplateDefinition("t", List.of("hello"), Map.of())),
                "en", 0, config);
        assertEquals(config, ns.config());
    }

    @Test
    void namespaceWithNullConfig() {
        var ns = new TemplateNamespace("test",
                Map.of("t", new TemplateDefinition("t", List.of("hello"), Map.of())));
        assertNull(ns.config());
    }
}
