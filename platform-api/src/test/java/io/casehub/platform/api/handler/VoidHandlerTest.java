package io.casehub.platform.api.handler;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class VoidHandlerTest {

    @Test
    void accept_invokesWithContext() {
        AtomicReference<String> captured = new AtomicReference<>();
        VoidHandler<String> handler = captured::set;
        handler.accept("hello");
        assertThat(captured.get()).isEqualTo("hello");
    }

    @Test
    void handle_delegatesToAcceptAndReturnsNull() {
        AtomicReference<String> captured = new AtomicReference<>();
        VoidHandler<String> handler = captured::set;
        Void result = handler.handle("hello");
        assertThat(result).isNull();
        assertThat(captured.get()).isEqualTo("hello");
    }

    @Test
    void handler_canBeUsedAsHandlerReference() {
        AtomicReference<String> captured = new AtomicReference<>();
        Handler<String, Void> handler = (VoidHandler<String>) captured::set;
        handler.handle("hello");
        assertThat(captured.get()).isEqualTo("hello");
    }
}
