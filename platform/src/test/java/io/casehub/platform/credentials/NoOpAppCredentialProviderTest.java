package io.casehub.platform.credentials;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NoOpAppCredentialProviderTest {

    private final NoOpAppCredentialProvider provider = new NoOpAppCredentialProvider();

    @Test
    void getAppTokenReturnsEmpty() {
        assertTrue(provider.getAppToken("microsoft", "tenant1").isEmpty());
    }

    @Test
    void listAvailableReturnsEmpty() {
        assertTrue(provider.listAvailable("tenant1").isEmpty());
    }

    @Test
    void invalidateDoesNotThrow() {
        assertDoesNotThrow(() -> provider.invalidate("microsoft", "tenant1"));
    }
}
