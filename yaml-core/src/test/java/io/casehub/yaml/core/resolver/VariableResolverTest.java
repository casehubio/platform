package io.casehub.yaml.core.resolver;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VariableResolverTest {

    private static VariableSource mapSource(Map<String, String> values) {
        return values::get;
    }

    @Test
    void resolves_captured_list_indexes_with_map_sources() {
        Map<String, Object> capture = Map.of("items", List.of(
                Map.of("id", "first", "location", Map.of("lat", 51.4430))));
        var resolver = new VariableResolver(Map.of(), Set.of()).withObjectScope("restaurants", capture::get);
        assertThat(resolver.resolve("${restaurants.items[0].id}")).isEqualTo("first");
        assertThat(resolver.resolve("${restaurants.items[0].location.lat}")).isEqualTo(51.4430);
        assertThat(resolver.resolveString("Place ${restaurants.items[0].id}", "test"))
                .isEqualTo("Place first");
    }

    @Test
    void resolves_prefixed_variable() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("batch", "500"))), Set.of());
        assertThat(resolver.resolveString("${var.batch}", "test"))
                .isEqualTo("500");
    }

    @Test
    void passes_plain_strings_through() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        assertThat(resolver.resolve("plain-string")).isEqualTo("plain-string");
    }

    @Test
    void resolves_embedded_variable() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("bucket", "prod"))), Set.of());
        assertThat(resolver.resolveString("s3://${var.bucket}/data", "node"))
                .isEqualTo("s3://prod/data");
    }

    @Test
    void resolves_multiple_variables() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("proto", "s3", "bucket", "data"))), Set.of());
        assertThat(resolver.resolveString("${var.proto}://${var.bucket}/path", "node"))
                .isEqualTo("s3://data/path");
    }

    @Test
    void resolves_map_values() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("uri", "s3://data"))), Set.of());
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("destination", "${var.uri}");
        input.put("count", 42);
        var resolved = resolver.resolveMap(input, "node");
        assertThat(resolved).containsEntry("destination", "s3://data");
        assertThat(resolved).containsEntry("count", 42);
    }

    @Test
    void resolves_nested_map_values() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("uri", "s3://data"))), Set.of());
        Map<String, Object> nested = Map.of("target", "${var.uri}");
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("config", nested);
        var resolved = resolver.resolveMap(input, "node");
        @SuppressWarnings("unchecked")
        Map<String, Object> resolvedNested = (Map<String, Object>) resolved.get("config");
        assertThat(resolvedNested.get("target")).isEqualTo("s3://data");
    }

    @Test
    void resolves_list_values() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("field", "email"))), Set.of());
        @SuppressWarnings("unchecked")
        List<Object> resolved = (List<Object>) resolver.resolveList(List.of("name", "${var.field}"), "node");
        assertThat(resolved).containsExactly("name", "email");
    }

    @Test
    void resolves_maps_in_lists() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("x", "1"))), Set.of());
        var input = List.of(Map.of("val", "${var.x}"));
        var resolved = resolver.resolveList(input, "node");
        @SuppressWarnings("unchecked")
        Map<String, Object> resolvedMap = (Map<String, Object>) resolved.get(0);
        assertThat(resolvedMap.get("val")).isEqualTo("1");
    }

    @Test
    void resolve_object_dispatches_by_type() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("x", "1"))), Set.of());
        assertThat(resolver.resolve("${var.x}")).isEqualTo("1");
        assertThat(resolver.resolve(42)).isEqualTo(42);
        assertThat(resolver.resolve(true)).isEqualTo(true);
    }

    @Test
    void non_string_values_pass_through() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        assertThat(resolver.resolve(42)).isEqualTo(42);
        assertThat(resolver.resolve(3.14)).isEqualTo(3.14);
    }

    @Test
    void bare_name_throws_with_guidance() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("x", "1"))), Set.of());
        assertThatThrownBy(() -> resolver.resolveString("${x}", "test"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("${var.x}");
    }

    @Test
    void unknown_prefix_throws_listing_available() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of())), Set.of());
        assertThatThrownBy(() -> resolver.resolveString("${nope.x}", "test"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("nope")
                .hasMessageContaining("var");
    }

    @Test
    void unresolved_variable_throws() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("batch_size", "100"))), Set.of());
        assertThatThrownBy(() -> resolver.resolveString("${var.bacth_size}", "node"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("bacth_size");
    }

    // --- Deferred prefixes ---

    @Test
    void deferred_prefix_passes_through() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("region", "us-east"))),
                Set.of("match", "fault"));
        String result = resolver.resolveString(
                "${match.sink.id}-${var.region}", "rule");
        assertThat(result).isEqualTo("${match.sink.id}-us-east");
    }

    @Test
    void deferred_all_refs_passes_through() {
        var resolver = new VariableResolver(Map.of(), Set.of("match"));
        assertThat(resolver.resolveString("${match.sink.id}", "rule"))
                .isEqualTo("${match.sink.id}");
    }

    @Test
    void deferred_fault_prefix() {
        var resolver = new VariableResolver(Map.of(), Set.of("fault"));
        assertThat(resolver.resolveString("${fault.nodeId}", "rule"))
                .isEqualTo("${fault.nodeId}");
    }

    // --- Each context (via VariableSource.forEachContext) ---

    @Test
    void each_context_resolves() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("batch", "1000"))), Set.of());
        var eachResolver = resolver.withScope("each",
                VariableSource.forEachContext(Map.of("region", "us-east"), null));
        assertThat(eachResolver.resolveString("s3://${each.region}/${var.batch}", "node"))
                .isEqualTo("s3://us-east/1000");
    }

    @Test
    void each_unknown_variable_throws() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        var eachResolver = resolver.withScope("each",
                VariableSource.forEachContext(Map.of("region", "us-east"), null));
        assertThatThrownBy(() -> eachResolver.resolveString("${each.zone}", "node"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("zone");
    }

    @Test
    void each_without_context_throws() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        assertThatThrownBy(() -> resolver.resolveString("${each.region}", "node"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("each");
    }

    // --- Each row context (CSV, via VariableSource.forEachContext) ---

    @Test
    void each_row_context_drills_into_field() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        var rowResolver = resolver.withScope("each",
                VariableSource.forEachContext(null,
                        Map.of("env", Map.of("name", "staging", "region", "us-east"))));
        assertThat(rowResolver.resolveString("${each.env.name}", "node"))
                .isEqualTo("staging");
        assertThat(rowResolver.resolveString("${each.env.region}", "node"))
                .isEqualTo("us-east");
    }

    @Test
    void each_row_missing_field_throws() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        var rowResolver = resolver.withScope("each",
                VariableSource.forEachContext(null,
                        Map.of("env", Map.of("name", "staging"))));
        assertThatThrownBy(() -> rowResolver.resolveString("${each.env.missing}", "node"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing")
                .hasMessageContaining("name");
    }

    @Test
    void each_row_without_field_throws_with_guidance() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        var rowResolver = resolver.withScope("each",
                VariableSource.forEachContext(null,
                        Map.of("env", Map.of("name", "staging"))));
        assertThatThrownBy(() -> rowResolver.resolveString("${each.env}", "node"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("field access");
    }

    // --- Chain ---

    @Test
    void chain_tries_sources_in_order() {
        var primary = mapSource(Map.of("email", "module@test.com"));
        var fallback = mapSource(Map.of("email", "global@test.com", "batch", "1000"));
        var resolver = new VariableResolver(
                Map.of("var", VariableSource.chain(primary, fallback)), Set.of());
        assertThat(resolver.resolveString("${var.email}", "test"))
                .isEqualTo("module@test.com");
        assertThat(resolver.resolveString("${var.batch}", "test"))
                .isEqualTo("1000");
    }

    // --- withScope ---

    @Test
    void withScope_adds_prefix_source() {
        var resolver = new VariableResolver(
                Map.of("var", mapSource(Map.of("x", "1"))), Set.of());
        var scoped = resolver.withScope("step", mapSource(Map.of("result", "ok")));
        assertThat(scoped.resolveString("${step.result}", "test")).isEqualTo("ok");
        assertThat(scoped.resolveString("${var.x}", "test")).isEqualTo("1");
    }

    // --- Default values ---

    @Test
    void default_value_used_when_variable_missing() {
        var resolver = new VariableResolver(
                Map.of("env", mapSource(Map.of())), Set.of());
        assertThat(resolver.resolveString("${env.MISSING:-fallback}", "test"))
                .isEqualTo("fallback");
    }

    @Test
    void default_value_ignored_when_variable_present() {
        var resolver = new VariableResolver(
                Map.of("env", mapSource(Map.of("HOST", "prod.example.com"))), Set.of());
        assertThat(resolver.resolveString("${env.HOST:-localhost}", "test"))
                .isEqualTo("prod.example.com");
    }

    @Test
    void empty_default_value() {
        var resolver = new VariableResolver(
                Map.of("env", mapSource(Map.of())), Set.of());
        assertThat(resolver.resolveString("${env.MISSING:-}", "test"))
                .isEqualTo("");
    }

    @Test
    void default_value_with_embedded_text() {
        var resolver = new VariableResolver(
                Map.of("env", mapSource(Map.of())), Set.of());
        assertThat(resolver.resolveString("host=${env.DB_HOST:-localhost}:5432", "test"))
                .isEqualTo("host=localhost:5432");
    }

    @Test
    void no_default_still_throws() {
        var resolver = new VariableResolver(
                Map.of("env", mapSource(Map.of())), Set.of());
        assertThatThrownBy(() -> resolver.resolveString("${env.MISSING}", "test"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("MISSING");
    }

    // --- Built-in sources ---

    @Test
    void env_source_resolves_real_env_var() {
        var resolver = new VariableResolver(
                Map.of("env", VariableSource.env()), Set.of());
        String path = resolver.resolveString("${env.PATH}", "test");
        assertThat(path).isNotEmpty();
    }

    @Test
    void systemProperty_source_resolves() {
        var resolver = new VariableResolver(
                Map.of("sys", VariableSource.systemProperty()), Set.of());
        assertThat(resolver.resolveString("${sys.java.version}", "test"))
                .isNotEmpty();
    }

// --- DeferredPrefixHandler ---

    @Test
    void deferred_prefix_handler_invoked_on_hit() {
        var captured = new java.util.concurrent.atomic.AtomicReference<String>();
        var resolver = new VariableResolver(Map.of(), Set.of("match"))
                               .withDeferredPrefixHandler((prefix, key, ctx) ->
                                                                  captured.set(prefix + ":" + key));
        resolver.resolveString("${match.sink.id}", "rule");
        assertThat(captured.get()).isEqualTo("match:match.sink.id");
    }

    @Test
    void deferred_prefix_handler_can_throw() {
        var resolver = new VariableResolver(Map.of(), Set.of("match"))
                               .withDeferredPrefixHandler((prefix, key, ctx) -> {
                                   throw new UnresolvedVariableException(key, ctx,
                                                                         prefix + " refs resolved at runtime");
                               });
        assertThatThrownBy(() -> resolver.resolveString("${match.sink.id}", "node"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("runtime");
    }

    @Test
    void no_handler_deferred_passes_through_silently() {
        var resolver = new VariableResolver(Map.of(), Set.of("match"));
        assertThat(resolver.resolveString("${match.sink.id}", "rule"))
                .isEqualTo("${match.sink.id}");
    }

    @Test
    void handler_survives_withForEachContext() {
        var captured = new java.util.concurrent.atomic.AtomicReference<String>();
        var resolver = new VariableResolver(Map.of(), Set.of("match"))
                               .withDeferredPrefixHandler((prefix, key, ctx) ->
                                                                  captured.set(prefix));
        var child = resolver.withScope("each",
                                       VariableSource.forEachContext(Map.of("region", "us-east"), null));
        child.resolveString("${match.x}", "test");
        assertThat(captured.get()).isEqualTo("match");
    }

    @Test
    void handler_survives_withScope() {
        var captured = new java.util.concurrent.atomic.AtomicReference<String>();
        var resolver = new VariableResolver(Map.of(), Set.of("fault"))
                               .withDeferredPrefixHandler((prefix, key, ctx) ->
                                                                  captured.set(prefix));
        var child = resolver.withScope("var", name -> "val");
        child.resolveString("${fault.nodeId}", "test");
        assertThat(captured.get()).isEqualTo("fault");
    }

    @Test
    void handler_survives_withForEachRowContext() {
        var captured = new java.util.concurrent.atomic.AtomicReference<String>();
        var resolver = new VariableResolver(Map.of(), Set.of("match"))
                               .withDeferredPrefixHandler((prefix, key, ctx) ->
                                                                  captured.set(prefix));
        var child = resolver.withScope("each",
                                       VariableSource.forEachContext(null, Map.of("env", Map.of("name", "prod"))));
        child.resolveString("${match.x}", "test");
        assertThat(captured.get()).isEqualTo("match");
    }

// --- sourceFor ---

    @Test
    void sourceFor_returns_registered_source() {
        VariableSource source   = name -> "val";
        var            resolver = new VariableResolver(Map.of("var", source), Set.of());
        assertThat(resolver.sourceFor("var")).isSameAs(source);
    }

    @Test
    void sourceFor_returns_null_for_unknown() {
        var resolver = new VariableResolver(Map.of(), Set.of());
        assertThat(resolver.sourceFor("var")).isNull();
    }

// --- withChainedScope ---

    @Test
    void withChainedScope_layers_ahead_of_existing() {
        VariableSource base     = name -> "region".equals(name) ? "us-east" : null;
        var            resolver = new VariableResolver(Map.of("var", base), Set.of());
        VariableSource module   = name -> "region".equals(name) ? "eu-west" : null;
        var            scoped   = resolver.withChainedScope("var", module);
        assertThat(scoped.resolveString("${var.region}", "test")).isEqualTo("eu-west");
    }

    @Test
    void withChainedScope_falls_through_to_existing() {
        VariableSource base     = name -> "batch".equals(name) ? "500" : null;
        var            resolver = new VariableResolver(Map.of("var", base), Set.of());
        VariableSource module   = name -> null;
        var            scoped   = resolver.withChainedScope("var", module);
        assertThat(scoped.resolveString("${var.batch}", "test")).isEqualTo("500");
    }

    @Test
    void withChainedScope_no_existing_registers_directly() {
        var            resolver = new VariableResolver(Map.of(), Set.of());
        VariableSource module   = name -> "region".equals(name) ? "us-east" : null;
        var            scoped   = resolver.withChainedScope("var", module);
        assertThat(scoped.resolveString("${var.region}", "test")).isEqualTo("us-east");
    }

    @Test
    void withChainedScope_propagates_handler() {
        var captured = new java.util.concurrent.atomic.AtomicReference<String>();
        var resolver = new VariableResolver(Map.of(), Set.of("match"))
                               .withDeferredPrefixHandler((p, k, c) -> captured.set(p));
        var scoped = resolver.withChainedScope("var", name -> "val");
        scoped.resolveString("${match.x}", "test");
        assertThat(captured.get()).isEqualTo("match");
    }

// --- forParams factory ---

    @Test
    void forParams_resolves_callerParam() {
        var declared = java.util.Map.of("name", io.casehub.yaml.core.module.YamlModuleParameter.builder()
                                                                                               .type(io.casehub.yaml.plugin.api.ParameterType.STRING).required(true).build());
        var resolver = VariableResolver.forParams(declared, java.util.Map.of("name", "Alice"), java.util.Set.of());
        assertThat(resolver.resolveString("${params.name}", "test")).isEqualTo("Alice");
    }

    @Test
    void forParams_resolves_default() {
        var declared = java.util.Map.of("env", io.casehub.yaml.core.module.YamlModuleParameter.builder()
                                                                                              .type(io.casehub.yaml.plugin.api.ParameterType.STRING).defaultValue("prod").build());
        var resolver = VariableResolver.forParams(declared, java.util.Map.of(), java.util.Set.of());
        assertThat(resolver.resolveString("${params.env}", "test")).isEqualTo("prod");
    }

    @Test
    void forParams_caller_overrides_default() {
        var declared = java.util.Map.of("env", io.casehub.yaml.core.module.YamlModuleParameter.builder()
                                                                                              .type(io.casehub.yaml.plugin.api.ParameterType.STRING).defaultValue("prod").build());
        var resolver = VariableResolver.forParams(declared, java.util.Map.of("env", "staging"), java.util.Set.of());
        assertThat(resolver.resolveString("${params.env}", "test")).isEqualTo("staging");
    }

    @Test
    void forParams_var_prefix_aliases_params() {
        var declared = java.util.Map.of("x", io.casehub.yaml.core.module.YamlModuleParameter.builder()
                                                                                            .type(io.casehub.yaml.plugin.api.ParameterType.STRING).required(true).build());
        var resolver = VariableResolver.forParams(declared, java.util.Map.of("x", "val"), java.util.Set.of());
        assertThat(resolver.resolveString("${var.x}", "test")).isEqualTo("val");
    }

    @Test
    void forParams_deferred_prefixes_preserved() {
        var declared = java.util.Map.of("x", io.casehub.yaml.core.module.YamlModuleParameter.builder()
                                                                                            .type(io.casehub.yaml.plugin.api.ParameterType.STRING).required(true).build());
        var resolver = VariableResolver.forParams(declared, java.util.Map.of("x", "val"), java.util.Set.of("step"));
        var result   = resolver.resolveString("${step.something}", "test");
        assertThat(result).isEqualTo("${step.something}");
    }

// --- VariableSource.nested ---

    @Test
    void nested_resolves_topLevelField() {
        var data = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        data.put("login", java.util.Map.of("userId", "alice", "role", "admin"));
        var source = VariableSource.nested(data);
        assertThat(source.resolve("login.userId")).isEqualTo("alice");
        assertThat(source.resolve("login.role")).isEqualTo("admin");
    }

    @Test
    void nested_resolves_deeplyNestedField() {
        var data = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        data.put("step1", java.util.Map.of("result", java.util.Map.of("id", 42)));
        var source = VariableSource.nested(data);
        assertThat(source.resolve("step1.result.id")).isEqualTo("42");
    }

    @Test
    void nested_returnsNull_forUnknownKey() {
        var data   = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        var source = VariableSource.nested(data);
        assertThat(source.resolve("missing.field")).isNull();
    }

    @Test
    void nested_returnsNull_forMissingField() {
        var data = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        data.put("step1", java.util.Map.of("name", "Alice"));
        var source = VariableSource.nested(data);
        assertThat(source.resolve("step1.missingField")).isNull();
    }

    @Test
    void nested_reflectsMutations() {
        var data   = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        var source = VariableSource.nested(data);
        assertThat(source.resolve("step1.name")).isNull();
        data.put("step1", java.util.Map.of("name", "Bob"));
        assertThat(source.resolve("step1.name")).isEqualTo("Bob");
    }

    @Test
    void nested_keyOnlyReturnsMapToString() {
        var data = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        data.put("step1", java.util.Map.of("a", "1"));
        var source = VariableSource.nested(data);
        assertThat(source.resolve("step1")).isNotNull();
    }

    @Test
    void nested_worksWithVariableResolver() {
        var data = new java.util.LinkedHashMap<String, java.util.Map<String, Object>>();
        data.put("login", java.util.Map.of("token", "abc123"));
        var resolver = new VariableResolver(
                java.util.Map.of("step", VariableSource.nested(data)),
                java.util.Set.of());
        assertThat(resolver.resolveString("Bearer ${step.login.token}", "test"))
                .isEqualTo("Bearer abc123");
    }

// --- Runtime: ObjectVariableSource typed resolution ---

    @Test
    void withObjectScope_soleReference_returnsObject() {
        Map<String, Object>  data      = Map.of("count", 42, "items", List.of("a", "b"));
        ObjectVariableSource objSource = name -> "step".equals(name) ? data : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("result", objSource);

        Object resolved = resolver.resolve("${result.step}");
        assertThat(resolved).isEqualTo(data);
        assertThat(resolved).isInstanceOf(Map.class);
    }

    @Test
    void withObjectScope_interpolation_usesStringFallback() {
        ObjectVariableSource objSource = name -> "step".equals(name) ? Map.of("val", 99) : null;
        VariableSource       strSource = name -> "step.val".equals(name) ? "99" : null;
        var resolver = new VariableResolver(Map.of("result", strSource), Set.of())
                               .withObjectScope("result", objSource);

        Object resolved = resolver.resolve("value is ${result.step.val} ok");
        assertThat(resolved).isEqualTo("value is 99 ok");
    }

    @Test
    void withObjectScope_andStringScope_objectTakesPrecedence() {
        ObjectVariableSource objSource = name -> "step".equals(name) ? Map.of("k", "from-obj") : null;
        VariableSource       strSource = name -> "step".equals(name) ? "from-string" : null;
        var resolver = new VariableResolver(Map.of("result", strSource), Set.of())
                               .withObjectScope("result", objSource);

        Object resolved = resolver.resolve("${result.step}");
        assertThat(resolved).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) resolved).get("k")).isEqualTo("from-obj");
    }

    @Test
    void withObjectScope_drillsIntoNestedResult() {
        Map<String, Object>  nested    = Map.of("data", Map.of("score", 0.95));
        ObjectVariableSource objSource = name -> "analysis".equals(name) ? nested : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("result", objSource);

        Object resolved = resolver.resolve("${result.analysis.data.score}");
        assertThat(resolved).isEqualTo(0.95);
    }

    @Test
    void withObjectScope_runtimePrefixes_coexistWithStringPrefixes() {
        ObjectVariableSource objSource = name -> "step1".equals(name) ? Map.of("output", "typed") : null;
        VariableSource       varSource = name -> "setting".equals(name) ? "static" : null;
        var resolver = new VariableResolver(Map.of("var", varSource), Set.of())
                               .withObjectScope("result", objSource);

        assertThat(resolver.resolve("${result.step1}")).isInstanceOf(Map.class);
        assertThat(resolver.resolve("${var.setting}")).isEqualTo("static");
    }

    @org.junit.jupiter.api.Test
    void objectSourceOnly_resolveString_fallsThroughToObjectSource() {
        var resolver = new VariableResolver(java.util.Map.of(), java.util.Set.of())
                               .withObjectScope("data", name -> switch (name) {
                                   case "count" -> 42;
                                   case "label" -> "hello";
                                   default -> null;
                               });
        String result = resolver.resolveString("count=${data.count}, label=${data.label}", "<test>");
        org.assertj.core.api.Assertions.assertThat(result).isEqualTo("count=42, label=hello");
    }

    @org.junit.jupiter.api.Test
    void objectSourceOnly_unresolved_throwsWithDefaultValue() {
        var resolver = new VariableResolver(java.util.Map.of(), java.util.Set.of())
                               .withObjectScope("data", name -> null);
        String result = resolver.resolveString("${data.missing:-fallback}", "<test>");
        org.assertj.core.api.Assertions.assertThat(result).isEqualTo("fallback");
    }

    @org.junit.jupiter.api.Test
    void objectSourceOnly_unresolved_noDefault_throws() {
        var resolver = new VariableResolver(java.util.Map.of(), java.util.Set.of())
                               .withObjectScope("data", name -> null);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                   () -> resolver.resolveString("${data.missing}", "<test>"))
                                       .isInstanceOf(UnresolvedVariableException.class)
                                       .hasMessageContaining("missing");
    }


// --- objectPrefixSources full integration (#426) ---

    @Test
    void lookupVariable_samePrefixNull_fallsThroughToObjectSource() {
        VariableSource       strSource = name -> null;
        ObjectVariableSource objSource = name -> "count".equals(name) ? 42 : null;
        var resolver = new VariableResolver(Map.of("data", strSource), Set.of())
                               .withObjectScope("data", objSource);
        String result = resolver.resolveString("${data.count}", "test");
        assertThat(result).isEqualTo("42");
    }

    @Test
    void lookupVariable_samePrefixNull_usesDefaultBeforeFallthrough() {
        VariableSource       strSource = name -> null;
        ObjectVariableSource objSource = name -> null;
        var resolver = new VariableResolver(Map.of("data", strSource), Set.of())
                               .withObjectScope("data", objSource);
        String result = resolver.resolveString("${data.missing:-fallback}", "test");
        assertThat(result).isEqualTo("fallback");
    }

    @Test
    void lookupVariable_samePrefixNull_bothNull_throws() {
        VariableSource       strSource = name -> null;
        ObjectVariableSource objSource = name -> null;
        var resolver = new VariableResolver(Map.of("data", strSource), Set.of())
                               .withObjectScope("data", objSource);
        assertThatThrownBy(() -> resolver.resolveString("${data.missing}", "test"))
                .isInstanceOf(UnresolvedVariableException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void withChainedScope_derivesFromObjectPrefixSources() {
        ObjectVariableSource objSource = name -> "count".equals(name) ? 42 : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("data", objSource);
        VariableSource newSource = name -> "label".equals(name) ? "hello" : null;
        var            chained   = resolver.withChainedScope("data", newSource);
        assertThat(chained.resolveString("${data.label}", "test")).isEqualTo("hello");
        assertThat(chained.resolveString("${data.count}", "test")).isEqualTo("42");
    }

    @Test
    void resolveMap_soleReference_returnsTypedValue() {
        ObjectVariableSource objSource = name -> "batch_size".equals(name) ? 500 : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("var", objSource);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("batch_size", "${var.batch_size}");
        var resolved = resolver.resolveMap(input, "node");
        assertThat(resolved.get("batch_size")).isEqualTo(500);
        assertThat(resolved.get("batch_size")).isInstanceOf(Integer.class);
    }

    @Test
    void resolveMap_embeddedReference_returnsString() {
        ObjectVariableSource objSource = name -> "bucket".equals(name) ? "prod-data" : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("var", objSource);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("path", "s3://${var.bucket}/data");
        var resolved = resolver.resolveMap(input, "node");
        assertThat(resolved.get("path")).isEqualTo("s3://prod-data/data");
        assertThat(resolved.get("path")).isInstanceOf(String.class);
    }

    @Test
    void resolveList_soleReference_returnsTypedValue() {
        ObjectVariableSource objSource = name -> "count".equals(name) ? 42 : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("var", objSource);
        var resolved = resolver.resolveList(List.of("${var.count}"), "node");
        assertThat(resolved.get(0)).isEqualTo(42);
        assertThat(resolved.get(0)).isInstanceOf(Integer.class);
    }

    @Test
    void resolveList_embeddedReference_returnsString() {
        ObjectVariableSource objSource = name -> "region".equals(name) ? "us-east" : null;
        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("var", objSource);
        var resolved = resolver.resolveList(List.of("region-${var.region}-cluster"), "node");
        assertThat(resolved.get(0)).isEqualTo("region-us-east-cluster");
        assertThat(resolved.get(0)).isInstanceOf(String.class);
    }

    @org.junit.jupiter.api.Test
    void availablePrefixes_includesObjectSources() {
        var resolver = new VariableResolver(java.util.Map.of("str", (VariableSource) k -> k), java.util.Set.of())
                               .withObjectScope("obj", name -> null);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                   () -> resolver.resolveString("${unknown.x}", "<test>"))
                                       .isInstanceOf(UnresolvedVariableException.class)
                                       .hasMessageContaining("obj")
                                       .hasMessageContaining("str");
    }

// --- Expression context (scope containers) ---

    @Test
    void withObjectScope_map_appearsInExpressionContext() {
        Map<String, Object> data = Map.of("name", "Alice", "age", 30);
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withObjectScope("user", data);
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx).hasSize(1);
        assertThat(ctx.get("user")).isSameAs(data);
    }

    @Test
    void withObjectScope_functional_notInExpressionContext() {
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withObjectScope("user", name -> "value");
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx).isEmpty();
    }

    @Test
    void buildExpressionContext_excludesDeferredPrefixes() {
        Map<String, Object> data = Map.of("x", 1);
        var resolver = new VariableResolver(Map.of(), Set.of("events"))
                .withObjectScope("events", data);
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx).doesNotContainKey("events");
    }

    @Test
    void scopeContainers_preservedAcross_withScope() {
        Map<String, Object> data = Map.of("x", 1);
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withObjectScope("result", data)
                .withScope("var", name -> "val");
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx.get("result")).isSameAs(data);
    }

    @Test
    void scopeContainers_preservedAcross_withObjectScope_functional() {
        Map<String, Object> data = Map.of("x", 1);
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withObjectScope("result", data)
                .withObjectScope("other", name -> "val");
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx).hasSize(1);
        assertThat(ctx.get("result")).isSameAs(data);
    }

    @Test
    void withExpressionContext_addsToContainersOnly() {
        Map<String, Object> data = Map.of("x", 1);
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withExpressionContext("result", data);
        Map<String, Object> ctx = resolver.buildExpressionContext();
        assertThat(ctx.get("result")).isSameAs(data);
        assertThatThrownBy(() -> resolver.resolveString("${result.x}", "test"))
                .isInstanceOf(UnresolvedVariableException.class);
    }

    @Test
    void withObjectScope_map_alsoResolvesStrings() {
        Map<String, Object> data = Map.of("name", "Alice");
        var resolver = new VariableResolver(Map.of(), Set.of())
                .withObjectScope("user", data);
        Object result = resolver.resolve("${user.name}");
        assertThat(result).isEqualTo("Alice");
    }
// --- withDomainSources ---

    @Test
    void withDomainSources_registersEachPrefixAsObjectScope() {
        io.casehub.yaml.plugin.api.DomainVariableSource specSource = new io.casehub.yaml.plugin.api.DomainVariableSource() {
            @Override
            public String prefix() {return "spec";}

            @Override
            public Object resolve(String path) {
                return Map.of("name", "test-service", "port", (Object) 8080).get(path);
            }
        };
        io.casehub.yaml.plugin.api.DomainVariableSource authSource = new io.casehub.yaml.plugin.api.DomainVariableSource() {
            @Override
            public String prefix() {return "auth";}

            @Override
            public Object resolve(String path) {
                return Map.of("token", (Object) "secret-123").get(path);
            }
        };

        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withDomainSources(List.of(specSource, authSource));

        assertThat(resolver.resolve("${spec.name}")).isEqualTo("test-service");
        assertThat(resolver.resolve("${spec.port}")).isEqualTo(8080);
        assertThat(resolver.resolve("${auth.token}")).isEqualTo("secret-123");
    }

    @Test
    void withDomainSources_composesWithExistingScopes() {
        io.casehub.yaml.plugin.api.DomainVariableSource specSource = new io.casehub.yaml.plugin.api.DomainVariableSource() {
            @Override
            public String prefix()             {return "spec";}

            @Override
            public Object resolve(String path) {return "spec-value";}
        };

        var resolver = new VariableResolver(Map.of(), Set.of())
                               .withObjectScope("existing", name -> "existing-value")
                               .withDomainSources(List.of(specSource));

        assertThat(resolver.resolve("${spec.anything}")).isEqualTo("spec-value");
        assertThat(resolver.resolveString("${existing.anything}", "test")).isEqualTo("existing-value");
    }

    @Test
    void withDomainSources_emptyListIsNoOp() {
        var base   = new VariableResolver(Map.of(), Set.of());
        var result = base.withDomainSources(List.of());
        assertThat(result).isNotNull();
    }

}
