package io.casehub.platform.api.handler;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class NamedHandlerRegistry<C, R> {

    private final ConcurrentHashMap<String, Handler<C, R>> handlers = new ConcurrentHashMap<>();

    public void register(String name, Handler<C, R> handler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        handlers.put(name, handler);
    }

    public R dispatch(String name, C context) {
        Handler<C, R> handler = handlers.get(name);
        if (handler == null) {
            throw new IllegalArgumentException("No handler registered for: " + name);
        }
        return handler.handle(context);
    }

    public boolean contains(String name) {
        return handlers.containsKey(name);
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(handlers.keySet());
    }

    public int size() {
        return handlers.size();
    }

    public boolean isEmpty() {
        return handlers.isEmpty();
    }
}
