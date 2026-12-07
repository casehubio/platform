package io.casehub.platform.expression;

import io.casehub.platform.api.expression.CompiledExpression;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings({"unchecked", "rawtypes"})
class MvelExpressionEngineTest {

    private final MvelExpressionEngine engine = new MvelExpressionEngine();

    private <R> CompiledExpression<Map<String, Object>, R> compileMap(
            String expression, Class<R> resultType) {
        return (CompiledExpression) engine.compile(expression, Map.class, resultType);
    }

    private <R> CompiledExpression<Map<String, Object>, R> compileMap(
            String expression, Class<R> resultType, Map<String, Object> variables) {
        return (CompiledExpression) engine.compile(expression, Map.class, resultType, variables);
    }

    private <R> CompiledExpression<Map<String, Object>, R> compileMap(
            String expression, Class<R> resultType,
            Map<String, Object> variables, Map<String, Class<?>> variableTypes) {
        return (CompiledExpression) engine.compile(
                expression, Map.class, resultType, variables, variableTypes);
    }

    @Test
    void simpleMapExpression() {
        var expr = compileMap("amount > 100", Boolean.class);
        assertThat(expr.eval(Map.of("amount", 200))).isTrue();
        assertThat(expr.eval(Map.of("amount", 50))).isFalse();
    }

    @Test
    void expressionWithBoundVariables() {
        var expr = compileMap("amount > threshold", Boolean.class,
                              Map.of("threshold", 100));
        assertThat(expr.eval(Map.of("amount", 200))).isTrue();
        assertThat(expr.eval(Map.of("amount", 50))).isFalse();
    }

    @Test
    void typedVariablesPreventNullPropertyFailure() {
        var expr = compileMap(
                "amount.compareTo(new BigDecimal(\"100\")) > 0", Boolean.class,
                Map.of("$me", "user1"),
                Map.of("amount", BigDecimal.class, "$me", String.class));

        Map<String, Object> context = new HashMap<>();
        context.put("amount", new BigDecimal("200"));
        assertThat(expr.eval(context)).isTrue();

        Map<String, Object> context2 = new HashMap<>();
        context2.put("amount", new BigDecimal("50"));
        assertThat(expr.eval(context2)).isFalse();
    }

    @Test
    void typedVariablesWithNullFirstEval() {
        var expr = compileMap(
                "amount.compareTo(new BigDecimal(\"100\")) > 0",
                Boolean.class, Map.of(),
                Map.of("amount", BigDecimal.class));

        Map<String, Object> context = new HashMap<>();
        context.put("amount", new BigDecimal("200"));
        assertThat(expr.eval(context)).isTrue();

        Map<String, Object> context2 = new HashMap<>();
        context2.put("amount", new BigDecimal("50"));
        assertThat(expr.eval(context2)).isFalse();
    }

    @Test
    void compileWithoutTypesStillWorks() {
        var expr = compileMap("name.toUpperCase()", String.class);
        assertThat(expr.eval(Map.of("name", "hello"))).isEqualTo("HELLO");
    }
}
