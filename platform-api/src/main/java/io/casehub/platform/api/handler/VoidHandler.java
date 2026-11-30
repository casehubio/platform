package io.casehub.platform.api.handler;

@FunctionalInterface
public interface VoidHandler<C> extends Handler<C, Void> {

    void accept(C context);

    @Override
    default Void handle(C context) {
        accept(context);
        return null;
    }
}
