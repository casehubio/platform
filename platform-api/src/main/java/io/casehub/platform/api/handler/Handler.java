package io.casehub.platform.api.handler;

@FunctionalInterface
public interface Handler<C, R> {
    R handle(C context);
}
