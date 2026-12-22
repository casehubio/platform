package io.casehub.platform.api.authn;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class OAuthTokenRecordTest {

    @Test
    void rejectsAppAsConnectionName() {
        assertThrows(IllegalArgumentException.class, () ->
            new OAuthTokenRecord("actor1", "tenant1", "microsoft",
                "token", "refresh", Set.of("scope"), Instant.now().plusSeconds(3600),
                Instant.now(), "app", false, "user@example.com"));
    }

    @Test
    void acceptsOtherConnectionNames() {
        var record = new OAuthTokenRecord("actor1", "tenant1", "microsoft",
            "token", "refresh", Set.of("scope"), Instant.now().plusSeconds(3600),
            Instant.now(), "my-connection", false, "user@example.com");
        assertEquals("my-connection", record.name());
    }
}
