package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.CredentialState;
import io.casehub.platform.api.authn.CredentialType;
import io.casehub.platform.api.authn.StaticCredentialRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class StaticCredentialEntityTest {

    @Test
    void fromRecordMapsNameAndDefault() {
        var now = Instant.now();
        var record = new StaticCredentialRecord("actor1", "tenant1", "openai",
                "sk-abc", CredentialType.API_KEY, now, now,
                CredentialState.ACTIVE, null, "work", false);
        var entity = StaticCredentialEntity.fromRecord(record);
        assertThat(entity.name).isEqualTo("work");
        assertThat(entity.isDefault).isFalse();
    }

    @Test
    void toRecordMapsNameAndDefault() {
        var entity = new StaticCredentialEntity();
        entity.actorId = "actor1";
        entity.tenancyId = "tenant1";
        entity.provider = "openai";
        entity.credentialHash = "abc123";
        entity.type = CredentialType.API_KEY;
        entity.status = CredentialState.ACTIVE;
        entity.createdAt = Instant.now();
        entity.updatedAt = Instant.now();
        entity.name = "personal";
        entity.isDefault = true;

        var record = entity.toRecord();
        assertThat(record.name()).isEqualTo("personal");
        assertThat(record.isDefault()).isTrue();
    }

    @Test
    void fromRecordWithLegacyConstructorDefaultsNameAndDefault() {
        var now = Instant.now();
        var record = new StaticCredentialRecord("actor1", "tenant1", "openai",
                "sk-abc", CredentialType.API_KEY, now, now);
        var entity = StaticCredentialEntity.fromRecord(record);
        assertThat(entity.name).isEqualTo("default");
        assertThat(entity.isDefault).isTrue();
    }
}
