package io.casehub.yaml.step.catalog;

import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.plugin.api.Action;
import io.casehub.yaml.plugin.api.Definition;
import io.casehub.yaml.plugin.api.Execute;
import io.casehub.yaml.plugin.api.Optional;
import io.casehub.yaml.plugin.api.Parameter;
import io.casehub.yaml.plugin.api.ParameterType;
import io.casehub.yaml.plugin.api.Plugin;
import io.casehub.yaml.plugin.api.PluginRegistry;
import io.casehub.yaml.plugin.api.Portability;
import io.casehub.yaml.plugin.api.Required;
import io.casehub.yaml.plugin.api.Result;
import io.casehub.yaml.plugin.api.StreamingStep;
import io.casehub.yaml.plugin.api.StreamingStepFactory;
import io.casehub.yaml.plugin.api.StreamingTypeInfo;
import io.casehub.yaml.step.ValidatingAction;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PluginScanner {

    public void scanAndRegister(Class<?> pluginClass, PluginRegistry registry) {
        Plugin annotation = pluginClass.getAnnotation(Plugin.class);
        if (annotation == null) {
            throw new IllegalArgumentException(pluginClass.getName() + " is not annotated with @Plugin");
        }
        if (!pluginClass.isRecord()) {
            throw new IllegalArgumentException(pluginClass.getName() + " must be a record");
        }

        String name = annotation.value();
        String description = annotation.description().isEmpty() ? null : annotation.description();
        Portability portability = annotation.portability();
        String capability = annotation.capability();

        Method executeMethod = findExecuteMethod(pluginClass);
        Map<String, Parameter> inputs = buildInputs(pluginClass);

        String streamingInputKey = null;
        if (annotation.streaming()) {
            streamingInputKey = primaryInputKey(inputs);
            if (streamingInputKey == null) {
                streamingInputKey = "_value";
            }
        }
        Action rawAction = createAction(pluginClass, executeMethod, inputs, streamingInputKey);

        // Components with a Java type that has no YAML shape (byte[], domain objects) are declared
        // as OBJECT, but ParameterType.OBJECT only accepts a Map. Validate those against their
        // Java type here and leave the rest to the declaration-based validator.
        Map<String, Class<?>> javaTypedInputs = javaTypedInputs(pluginClass);
        Map<String, Parameter> declaredInputs = new LinkedHashMap<>(inputs);
        declaredInputs.keySet().removeAll(javaTypedInputs.keySet());

        Declaration declaration = new Declaration(name, description, declaredInputs, Map.of(), null);
        ValidatingAction validatingAction = new ValidatingAction(declaration, rawAction, event -> {});
        Map<String, Parameter> inputsCopy = Map.copyOf(inputs);
        Action action = (params, services) -> {
            Map<String, Object> coerced = coerceParams(params, inputsCopy);
            List<String> javaTypeErrors = validateJavaTypedInputs(name, coerced, inputsCopy, javaTypedInputs);
            if (!javaTypeErrors.isEmpty()) {
                return Result.failed("Input validation: " + String.join("; ", javaTypeErrors));
            }
            return validatingAction.execute(coerced, services);
        };

        java.util.Optional<StreamingTypeInfo> streamingType = java.util.Optional.empty();
        if (annotation.streaming()) {
            streamingType = buildStreamingTypeInfo(pluginClass, executeMethod, name, inputsCopy, declaration, javaTypedInputs);
        }
        registry.register(new Definition(name, description, inputs, Map.of(), portability, action, capability, streamingType, annotation.absorbSiblings()));
    }

    private Method findExecuteMethod(Class<?> pluginClass) {
        for (Method m : pluginClass.getDeclaredMethods()) {
            if (m.isAnnotationPresent(Execute.class)) {
                return m;
            }
        }
        throw new IllegalArgumentException(pluginClass.getName() + " has no @Execute method");
    }

    private Map<String, Parameter> buildInputs(Class<?> pluginClass) {
        Map<String, Parameter> inputs = new LinkedHashMap<>();
        for (RecordComponent rc : pluginClass.getRecordComponents()) {
            String key = toKebabCase(rc.getName());
            ParameterType type = mapType(rc.getType());
            boolean required = rc.isAnnotationPresent(Required.class)
                    || rc.getType().isPrimitive();
            boolean optional = rc.isAnnotationPresent(Optional.class);
            if (optional) required = false;

            inputs.put(key, new Parameter(type, required, null, null, null, null));
        }
        return inputs;
    }

    private Action createAction(Class<?> pluginClass, Method executeMethod,
                                Map<String, Parameter> inputs, String streamingInputKey) {
        return (params, services) -> {
            try {
                RecordComponent[] components = pluginClass.getRecordComponents();
                Object[]          args       = new Object[components.length];
                Class<?>[]        ctorTypes  = new Class<?>[components.length];

                for (int i = 0; i < components.length; i++) {
                    ctorTypes[i] = components[i].getType();
                    String key = toKebabCase(components[i].getName());
                    args[i] = extractParam(params, key, components[i].getType());
                }

                Constructor<?> ctor     = pluginClass.getDeclaredConstructor(ctorTypes);
                Object         instance = ctor.newInstance(args);

                Class<?>[] execParamTypes = executeMethod.getParameterTypes();
                Object[]   execArgs       = new Object[execParamTypes.length];
                for (int i = 0; i < execParamTypes.length; i++) {
                    if (i == 0 && streamingInputKey != null) {
                        execArgs[i] = extractParam(params, streamingInputKey, execParamTypes[i]);
                        if (execArgs[i] == null) {
                            String inputKey = toKebabCase(executeMethod.getParameters()[i].getName());
                            execArgs[i] = extractParam(params, inputKey, execParamTypes[i]);
                        }
                    } else if (services != null) {
                        execArgs[i] = services.lookup(execParamTypes[i]);
                    }
                }

                Object rawResult = executeMethod.invoke(instance, execArgs);
                if (rawResult instanceof Result r) {
                    return r;
                }
                if (rawResult != null && rawResult.getClass().isRecord()) {
                    var map = new LinkedHashMap<String, Object>();
                    for (var rc : rawResult.getClass().getRecordComponents()) {
                        map.put(toKebabCase(rc.getName()), rc.getAccessor().invoke(rawResult));
                    }
                    return Result.of(map);
                }
                return Result.of(Map.of("_output", rawResult));
            } catch (Exception e) {
                return Result.failed("Plugin execution failed: " + e.getMessage());
            }
        };
    }

    private static String primaryInputKey(Map<String, Parameter> inputs) {
        for (var entry : inputs.entrySet()) {
            if (entry.getValue().required()) {
                return entry.getKey();
            }
        }
        return null;
    }


    @SuppressWarnings({"unchecked", "rawtypes"})
    private java.util.Optional<StreamingTypeInfo> buildStreamingTypeInfo(Class<?> pluginClass, Method executeMethod,
                                                                         String actionName, Map<String, Parameter> inputs,
                                                                         Declaration declaration,
                                                                         Map<String, Class<?>> javaTypedInputs) {
        java.lang.reflect.Parameter[] params = executeMethod.getParameters();
        if (params.length == 0) {return java.util.Optional.empty();}

        Class<?> inputType  = params[0].getType();
        Class<?> outputType = executeMethod.getReturnType();
        String   inputKey   = toKebabCase(params[0].getName());

        StreamingStepFactory<?, ?> factory = (resolvedParams, services) -> {
            try {
                Map<String, Object> coerced = coerceParams(resolvedParams, inputs);
                List<String> validationErrors = io.casehub.yaml.core.step.Validator.validateStep(actionName, coerced, declaration);
                List<String> javaTypeErrors = validateJavaTypedInputs(actionName, coerced, inputs, javaTypedInputs);
                validationErrors.addAll(javaTypeErrors);
                if (!validationErrors.isEmpty()) {
                    throw new IllegalStateException("Input validation: " + String.join("; ", validationErrors));
                }

                RecordComponent[] components = pluginClass.getRecordComponents();
                Object[]          ctorArgs   = new Object[components.length];
                Class<?>[]        ctorTypes  = new Class<?>[components.length];
                for (int i = 0; i < components.length; i++) {
                    ctorTypes[i] = components[i].getType();
                    ctorArgs[i]  = extractParam(coerced, toKebabCase(components[i].getName()), components[i].getType());
                }
                Constructor<?> ctor     = pluginClass.getDeclaredConstructor(ctorTypes);
                Object         instance = ctor.newInstance(ctorArgs);

                Object[] serviceArgs = new Object[params.length - 1];
                for (int i = 1; i < params.length; i++) {
                    serviceArgs[i - 1] = services.lookup(params[i].getType());
                }

                return new StreamingStep() {
                    @Override
                    public Class inputType()  {return inputType;}

                    @Override
                    public Class outputType() {return outputType;}

                    @Override
                    public Object apply(Object input) {
                        try {
                            Object[] allArgs = new Object[params.length];
                            allArgs[0] = input;
                            System.arraycopy(serviceArgs, 0, allArgs, 1, serviceArgs.length);
                            return executeMethod.invoke(instance, allArgs);
                        } catch (Exception e) {
                            throw new RuntimeException("Streaming step execution failed", e);
                        }
                    }
                };
            } catch (IllegalStateException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Failed to create streaming step for " + pluginClass.getName(), e);
            }
        };

        return java.util.Optional.of(new StreamingTypeInfo(inputType, outputType, inputKey, factory));
    }


    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object extractParam(Map<String, Object> params, String key, Class<?> type) {
        Object value = params.get(key);
        if (value == null) {
            if (type == int.class) {return 0;}
            if (type == long.class) {return 0L;}
            if (type == double.class) {return 0.0;}
            if (type == float.class) {return 0.0f;}
            if (type == boolean.class) {return false;}
            return null;
        }
        if (type == int.class || type == Integer.class) {
            if (value instanceof Number n) {return n.intValue();}
            return Integer.parseInt(value.toString());
        }
        if (type == long.class || type == Long.class) {
            if (value instanceof Number n) {return n.longValue();}
            return Long.parseLong(value.toString());
        }
        if (type == double.class || type == Double.class) {
            if (value instanceof Number n) {return n.doubleValue();}
            return Double.parseDouble(value.toString());
        }
        if (type == float.class || type == Float.class) {
            if (value instanceof Number n) {return n.floatValue();}
            return Float.parseFloat(value.toString());
        }
        if (type == boolean.class || type == Boolean.class) {
            if (value instanceof Boolean b) {return b;}
            return Boolean.parseBoolean(value.toString());
        }
        if (type.isEnum()) {
            String name = value.toString();
            try {
                return Enum.valueOf((Class<Enum>) type, name);
            } catch (IllegalArgumentException e) {
                return Enum.valueOf((Class<Enum>) type, name.toUpperCase(java.util.Locale.ROOT));
            }
        }
        if (type == java.time.LocalDate.class) {
            if (value instanceof java.time.LocalDate) {return value;}
            return java.time.LocalDate.parse(value.toString());
        }
        if (type == java.time.LocalDateTime.class) {
            if (value instanceof java.time.LocalDateTime) {return value;}
            return java.time.LocalDateTime.parse(value.toString());
        }
        if (type == java.time.Instant.class) {
            if (value instanceof java.time.Instant) {return value;}
            return java.time.Instant.parse(value.toString());
        }
        if (type == java.time.ZonedDateTime.class) {
            if (value instanceof java.time.ZonedDateTime) {return value;}
            return java.time.ZonedDateTime.parse(value.toString());
        }
        if (type == java.time.LocalTime.class) {
            if (value instanceof java.time.LocalTime) {return value;}
            return java.time.LocalTime.parse(value.toString());
        }
        if (type == java.time.Duration.class) {
            if (value instanceof java.time.Duration) {return value;}
            return java.time.Duration.parse(value.toString());
        }
        return value;
    }

    private static Map<String, Object> coerceParams(Map<String, Object> params, Map<String, Parameter> inputs) {
        Map<String, Object> coerced = new LinkedHashMap<>(params);
        for (var entry : inputs.entrySet()) {
            Object val = coerced.get(entry.getKey());
            if (val instanceof java.time.temporal.Temporal && entry.getValue().type() == ParameterType.STRING) {
                coerced.put(entry.getKey(), val.toString());
                continue;
            }
            if (val instanceof java.time.Duration && entry.getValue().type() == ParameterType.STRING) {
                coerced.put(entry.getKey(), val.toString());
                continue;
            }
            if (val instanceof String s && entry.getValue().type().isScalar()
                && entry.getValue().type() != ParameterType.STRING
                && entry.getValue().type() != ParameterType.EXPRESSION) {
                try {
                    coerced.put(entry.getKey(), entry.getValue().type().parseScalar(s));
                } catch (IllegalArgumentException e) {
                    java.util.logging.Logger.getLogger(PluginScanner.class.getName())
                                            .log(java.util.logging.Level.WARNING,
                                                 "Cannot coerce ''{0}'' to {1} for parameter ''{2}'': {3}",
                                                 new Object[]{s, entry.getValue().type(), entry.getKey(), e.getMessage()});
                }
            }
        }
        return coerced;
    }

    private static Map<String, Class<?>> javaTypedInputs(Class<?> pluginClass) {
        Map<String, Class<?>> result = new LinkedHashMap<>();
        for (RecordComponent rc : pluginClass.getRecordComponents()) {
            Class<?> type = rc.getType();
            if (mapType(type) == ParameterType.OBJECT && !java.util.Map.class.isAssignableFrom(type)) {
                result.put(toKebabCase(rc.getName()), type);
            }
        }
        return result;
    }

    private static List<String> validateJavaTypedInputs(String actionName, Map<String, Object> params,
                                                        Map<String, Parameter> inputs,
                                                        Map<String, Class<?>> javaTypedInputs) {
        List<String> errors = new java.util.ArrayList<>();
        for (var entry : javaTypedInputs.entrySet()) {
            String key = entry.getKey();
            Object value = params.get(key);
            if (value == null) {
                if (inputs.get(key).required()) {
                    errors.add(actionName + ": input '" + key + "' is required but missing");
                }
            } else if (!entry.getValue().isInstance(value)) {
                errors.add(actionName + ": input '" + key + "' expected type "
                        + entry.getValue().getSimpleName() + " but got " + value.getClass().getSimpleName());
            }
        }
        return errors;
    }

    static ParameterType mapType(Class<?> type) {
        if (type == String.class) {return ParameterType.STRING;}
        if (type == int.class || type == Integer.class
            || type == long.class || type == Long.class) {return ParameterType.INTEGER;}
        if (type == double.class || type == Double.class
            || type == float.class || type == Float.class) {return ParameterType.NUMBER;}
        if (type == boolean.class || type == Boolean.class) {return ParameterType.BOOLEAN;}
        if (type.isEnum()) {return ParameterType.STRING;}
        if (type == java.time.LocalDate.class
            || type == java.time.LocalDateTime.class
            || type == java.time.Instant.class
            || type == java.time.ZonedDateTime.class
            || type == java.time.LocalTime.class
            || type == java.time.Duration.class) {return ParameterType.STRING;}
        if (java.util.List.class.isAssignableFrom(type)) {return ParameterType.ARRAY;}
        if (java.util.Map.class.isAssignableFrom(type)) {return ParameterType.OBJECT;}
        return ParameterType.OBJECT;
    }

    static String toKebabCase(String camelCase) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                sb.append('-');
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
