package io.casehub.platform.api.handler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

public class MatchingHandlerRegistry<C, R> {

    private final CopyOnWriteArrayList<Entry<C, R>> entries = new CopyOnWriteArrayList<>();
    private final AtomicInteger sequence = new AtomicInteger();

    public void register(Handler<C, R> handler, Predicate<C> matcher) {
        register(handler, matcher, 0);
    }

    public void register(Handler<C, R> handler, Predicate<C> matcher, int priority) {
        Objects.requireNonNull(handler, "handler");
        Objects.requireNonNull(matcher, "matcher");
        Entry<C, R> entry = new Entry<>(handler, matcher, priority, sequence.getAndIncrement());
        entries.add(entry);
        entries.sort(null);
    }

    public R dispatch(C context) {
        for (Entry<C, R> entry : entries) {
            if (entry.matcher.test(context)) {
                return entry.handler.handle(context);
            }
        }
        throw new IllegalArgumentException("No handler matches the given context");
    }

    public List<R> dispatchAll(C context) {
        List<R> results = new ArrayList<>();
        for (Entry<C, R> entry : entries) {
            if (entry.matcher.test(context)) {
                results.add(entry.handler.handle(context));
            }
        }
        return results;
    }

    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    private record Entry<C, R>(Handler<C, R> handler, Predicate<C> matcher,
                                int priority, int order) implements Comparable<Entry<C, R>> {
        @Override
        public int compareTo(Entry<C, R> other) {
            int cmp = Integer.compare(this.priority, other.priority);
            return cmp != 0 ? cmp : Integer.compare(this.order, other.order);
        }
    }
}
