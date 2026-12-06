package io.casehub.rule.language;

import io.casehub.rule.language.api.*;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/**
 * Builds a {@link ModelDescriptor} from Java classes by reflection.
 * <p>
 * Scans public getters (methods starting with "get" or "is" with no parameters)
 * and infers {@link ValueKind} from return types. Discovers related types
 * through {@code List<Entity>} and entity-typed properties, following them
 * recursively to build the full model from one or more root classes.
 */
public final class ReflectionModelProvider implements ModelDescriptorProvider {

    @Override
    public ModelDescriptor build(String modelName, Class<?>... roots) {
        var typesByName = new LinkedHashMap<String, TypeDescriptor>();
        var properties = new LinkedHashMap<String, List<PropertyDescriptor>>();
        var relations = new LinkedHashMap<String, List<RelationDescriptor>>();

        // Discover types recursively
        var visited = new LinkedHashSet<Class<?>>();
        var queue = new ArrayDeque<Class<?>>();
        for (var root : roots) {
            if (!isJdkType(root)) queue.add(root);
        }

        while (!queue.isEmpty()) {
            var cls = queue.poll();
            if (!visited.add(cls)) continue;

            String typeName = cls.getSimpleName();
            String word = typeName.toLowerCase();
            String plural = Plurals.plural(word);

            typesByName.put(typeName, new TypeDescriptor(
                    typeName, word, plural, false, List.of(),
                    cls.getName(), uncapitalise(typeName)));

            var props = new ArrayList<PropertyDescriptor>();
            var rels = new ArrayList<RelationDescriptor>();

            for (var method : cls.getMethods()) {
                if (!isGetter(method)) continue;

                String javaName = getterToFieldName(method);
                Type returnType = method.getGenericReturnType();
                Class<?> rawReturn = method.getReturnType();

                // Check for List<Entity>
                if (List.class.isAssignableFrom(rawReturn) && returnType instanceof ParameterizedType pt) {
                    var typeArgs = pt.getActualTypeArguments();
                    if (typeArgs.length == 1 && typeArgs[0] instanceof Class<?> elementClass && !isJdkType(elementClass)) {
                        // This is a relation: Customer.invoices → List<Invoice>
                        var typeId = new TypeId(modelName, typeName);
                        var relId = new MemberId(typeId, javaName);
                        rels.add(new RelationDescriptor(
                                relId, typeName, elementClass.getSimpleName(),
                                RelationDescriptor.Direction.FORWARD, javaName, false));
                        queue.add(elementClass);
                        continue;
                    }
                }

                // Check for entity-typed property (single entity, not a list)
                if (!isJdkType(rawReturn) && !rawReturn.isEnum() && !rawReturn.isPrimitive()) {
                    var typeId = new TypeId(modelName, typeName);
                    var relId = new MemberId(typeId, javaName);
                    rels.add(new RelationDescriptor(
                            relId, typeName, rawReturn.getSimpleName(),
                            RelationDescriptor.Direction.FORWARD, javaName, true));
                    queue.add(rawReturn);
                    continue;
                }

                // Regular property
                ValueKind kind = inferValueKind(rawReturn);
                if (kind == null) continue;

                List<String> words = IdentifierSplitter.split(javaName);
                List<EnumValueDescriptor> enumValues = List.of();
                if (kind == ValueKind.ENUM && rawReturn.isEnum()) {
                    enumValues = Arrays.stream(rawReturn.getEnumConstants())
                            .map(e -> new EnumValueDescriptor(
                                    e.toString().toLowerCase(),
                                    List.of(),
                                    e.toString()))
                            .toList();
                }

                String currency = kind == ValueKind.MONEY ? "USD" : null;
                boolean nullable = !rawReturn.isPrimitive();

                props.add(new PropertyDescriptor(
                        new MemberId(new TypeId(modelName, typeName), javaName),
                        words, kind, null, currency, nullable,
                        javaName, rawReturn.getName(), enumValues));
            }

            properties.put(typeName, List.copyOf(props));
            relations.put(typeName, List.copyOf(rels));
        }

        registerInverseRelations(modelName, relations);

        return new SimpleModelDescriptor(modelName, typesByName, properties, relations);
    }

    private static void registerInverseRelations(String modelName,
                                                     Map<String, List<RelationDescriptor>> relations) {
        var inverses = new LinkedHashMap<String, List<RelationDescriptor>>();
        for (var entry : relations.entrySet()) {
            for (var rd : entry.getValue()) {
                if (rd.direction() == RelationDescriptor.Direction.FORWARD) {
                    var inverseId = new MemberId(new TypeId(modelName, rd.targetType()), rd.javaName());
                    var inverse = new RelationDescriptor(inverseId, rd.targetType(), rd.sourceType(),
                            RelationDescriptor.Direction.INVERSE, rd.javaName(), !rd.singleValued());
                    inverses.computeIfAbsent(rd.targetType(), k -> new ArrayList<>()).add(inverse);
                }
            }
        }
        for (var entry : inverses.entrySet()) {
            var existing = relations.getOrDefault(entry.getKey(), List.of());
            var combined = new ArrayList<>(existing);
            combined.addAll(entry.getValue());
            relations.put(entry.getKey(), List.copyOf(combined));
        }
    }

    private static boolean isGetter(Method m) {
        if (m.getParameterCount() != 0) return false;
        if (m.getReturnType() == void.class) return false;
        if (m.getDeclaringClass() == Object.class) return false;
        String name = m.getName();
        return (name.startsWith("get") && name.length() > 3 && Character.isUpperCase(name.charAt(3)))
                || (name.startsWith("is") && name.length() > 2 && Character.isUpperCase(name.charAt(2))
                && (m.getReturnType() == boolean.class || m.getReturnType() == Boolean.class));
    }

    private static String getterToFieldName(Method m) {
        String name = m.getName();
        if (name.startsWith("get")) {
            return Character.toLowerCase(name.charAt(3)) + name.substring(4);
        }
        // "is" prefix
        return Character.toLowerCase(name.charAt(2)) + name.substring(3);
    }

    private static ValueKind inferValueKind(Class<?> type) {
        if (type == String.class) return ValueKind.TEXT;
        if (type == int.class || type == Integer.class
                || type == long.class || type == Long.class) return ValueKind.NUMBER;
        if (type == BigDecimal.class) return ValueKind.MONEY;
        if (type == LocalDate.class) return ValueKind.DATE;
        if (type == Instant.class || type == LocalTime.class
                || type == LocalDateTime.class) return ValueKind.TIME;
        if (type == boolean.class || type == Boolean.class) return ValueKind.BOOLEAN;
        if (type == Duration.class) return ValueKind.DURATION;
        if (type.isEnum()) return ValueKind.ENUM;
        return null;
    }

    private static boolean isJdkType(Class<?> cls) {
        return cls.isPrimitive()
                || cls.getName().startsWith("java.")
                || cls.getName().startsWith("javax.");
    }

    private static String uncapitalise(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
}
