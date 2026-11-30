package io.casehub.platform.callback.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.casehub.platform.api.handler.Handler;
import io.casehub.platform.api.handler.ScopedHandlerRegistry;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class CallbackDispatcher {

    private final ObjectMapper objectMapper;
    private final ScopedHandlerRegistry<CallbackInvocation, DispatchResult, String> registry =
            new ScopedHandlerRegistry<>();

    public CallbackDispatcher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void registerSpi(String spiName, Object bean) {
        for (Method method : bean.getClass().getMethods()) {
            if (method.isSynthetic() || method.getDeclaringClass() == Object.class) continue;
            String methodName = method.getName();
            Handler<CallbackInvocation, DispatchResult> handler =
                    invocation -> invokeMethod(bean, method, invocation);
            registry.register(spiName, methodName, handler);
        }
    }

    public DispatchResult dispatch(String spiName, String methodName,
                                   String spiHeader, JsonNode argsNode) {
        if (spiHeader == null || spiHeader.isBlank()) {
            return DispatchResult.forbidden("Missing X-CaseHub-SPI header");
        }
        if (!registry.contains(spiName, methodName)) {
            return DispatchResult.notFound(
                    "No method '" + methodName + "' on SPI " + spiName);
        }
        return registry.dispatch(spiName, methodName,
                new CallbackInvocation(spiHeader, argsNode));
    }

    private DispatchResult invokeMethod(Object bean, Method method,
                                        CallbackInvocation invocation) {
        try {
            Object[] args = deserializeArgs(invocation.argsNode(), method);
            Object result = method.invoke(bean, args);
            return method.getReturnType() == void.class
                    ? DispatchResult.noContent() : DispatchResult.ok(result);
        } catch (InvocationTargetException e) {
            return DispatchResult.error(e.getCause().getMessage());
        } catch (Exception e) {
            return DispatchResult.error(e.getMessage());
        }
    }

    private Object[] deserializeArgs(JsonNode argsNode, Method method) throws Exception {
        Class<?>[] paramTypes = method.getParameterTypes();
        Object[] args = new Object[paramTypes.length];
        if (argsNode == null || argsNode.isNull() || !argsNode.isArray()) return args;
        for (int i = 0; i < paramTypes.length && i < argsNode.size(); i++) {
            args[i] = objectMapper.treeToValue(argsNode.get(i), paramTypes[i]);
        }
        return args;
    }
}
