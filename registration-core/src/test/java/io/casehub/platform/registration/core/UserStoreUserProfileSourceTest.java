package io.casehub.platform.registration.core;

import io.casehub.platform.registration.UserRecord;
import io.casehub.platform.registration.UserStatus;
import io.casehub.platform.registration.UserStore;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class UserStoreUserProfileSourceTest {

    @Test
    void lookupReturnsDisplayNameAndEmailFromUserStore() {
        var user = new UserRecord("user-1", "jane@example.com", "Jane Doe",
                "tenant-1", UserStatus.ACTIVE, "password", Instant.now(), Instant.now());
        var store = new StubUserStore(Optional.of(user));
        var source = new UserStoreUserProfileSource(store);

        var result = source.lookup("user-1", "tenant-1");

        assertThat(result).isPresent();
        assertThat(result.get().displayName()).isEqualTo("Jane Doe");
        assertThat(result.get().email()).isEqualTo("jane@example.com");
    }

    @Test
    void lookupReturnsEmptyWhenUserNotFound() {
        var store = new StubUserStore(Optional.empty());
        var source = new UserStoreUserProfileSource(store);

        var result = source.lookup("missing-user", "tenant-1");

        assertThat(result).isEmpty();
    }

    @Test
    void lookupReturnsNullDisplayNameWhenUserHasNone() {
        var user = new UserRecord("user-1", "jane@example.com", null,
                "tenant-1", UserStatus.ACTIVE, "password", Instant.now(), null);
        var store = new StubUserStore(Optional.of(user));
        var source = new UserStoreUserProfileSource(store);

        var result = source.lookup("user-1", "tenant-1");

        assertThat(result).isPresent();
        assertThat(result.get().displayName()).isNull();
        assertThat(result.get().email()).isEqualTo("jane@example.com");
    }

    private record StubUserStore(Optional<UserRecord> user) implements UserStore {
        @Override
        public UserRecord create(UserRecord user) { throw new UnsupportedOperationException(); }

        @Override
        public Optional<UserRecord> findById(String id, String tenancyId) { return user; }

        @Override
        public Optional<UserRecord> findByEmail(String email, String tenancyId) { return user; }

        @Override
        public UserRecord updateStatus(String id, String tenancyId, UserStatus newStatus) { throw new UnsupportedOperationException(); }

        @Override
        public void delete(String id, String tenancyId) { throw new UnsupportedOperationException(); }
    }
}
