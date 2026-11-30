package io.casehub.platform.api.handler;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ScopedHandlerRegistry<C, R, K> {

    private final ConcurrentHashMap<K, ConcurrentHashMap<String, Handler<C, R>>> scoped =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Handler<C, R>> global = new ConcurrentHashMap<>();

    public void register(K scope, String name, Handler<C, R> handler) {
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        scoped.computeIfAbsent(scope, k -> new ConcurrentHashMap<>()).put(name, handler);
    }

    public void registerGlobal(String name, Handler<C, R> handler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        global.put(name, handler);
    }

    public R dispatch(K scope, String name, C context) {
        ConcurrentHashMap<String, Handler<C, R>> scopeMap = scoped.get(scope);
        if (scopeMap != null) {
            Handler<C, R> handler = scopeMap.get(name);
            if (handler != null) {
                return handler.handle(context);
            }
        }
        Handler<C, R> handler = global.get(name);
        if (handler == null) {
            throw new IllegalArgumentException(
                    "No handler registered for: " + name + " (scope: " + scope + ")");
        }
        return handler.handle(context);
    }

    public boolean contains(K scope, String name) {
        ConcurrentHashMap<String, Handler<C, R>> scopeMap = scoped.get(scope);
        if (scopeMap != null && scopeMap.containsKey(name)) {
            return true;
        }
        return global.containsKey(name);
    }

    public Set<String> names(K scope) {
        Set<String> result = new HashSet<>(global.keySet());
        ConcurrentHashMap<String, Handler<C, R>> scopeMap = scoped.get(scope);
        if (scopeMap != null) {
            result.addAll(scopeMap.keySet());
        }
        return Collections.unmodifiableSet(result);
    }
}
