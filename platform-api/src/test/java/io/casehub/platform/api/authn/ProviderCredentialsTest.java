package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProviderCredentialsTest {

    @Test
    void fourArgConstructorPreservesTenantId() {
        var creds = new ProviderCredentials("cid", "secret", "https://redirect", "tenant-123");
        assertEquals("tenant-123", creds.tenantId());
    }

    @Test
    void threeArgConstructorSetsTenantIdNull() {
        var creds = new ProviderCredentials("cid", "secret", "https://redirect");
        assertNull(creds.tenantId());
    }
}
