package io.casehub.platform.authn.social.jpa;

import io.casehub.platform.api.authn.CredentialState;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.time.Instant;

@ApplicationScoped
public class CredentialRetentionPurge {

    private static final Logger LOG = Logger.getLogger(CredentialRetentionPurge.class);

    @Inject
    EntityManager entityManager;

    @ConfigProperty(name = "casehub.authn.credential.retention.revoked-days", defaultValue = "365")
    int revokedRetentionDays;

    @ConfigProperty(name = "casehub.authn.credential.retention.expired-grace-days", defaultValue = "30")
    int expiredGraceRetentionDays;

    @Scheduled(cron = "${casehub.authn.credential.retention.revoked-purge-cron:0 0 3 * * ?}")
    @Transactional
    void purgeRevokedCredentials() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(revokedRetentionDays));
        int purged = entityManager.createQuery(
                        "DELETE FROM StaticCredentialEntity e " +
                        "WHERE e.status = :status AND e.updatedAt < :cutoff")
                .setParameter("status", CredentialState.REVOKED)
                .setParameter("cutoff", cutoff)
                .executeUpdate();
        if (purged > 0) {
            LOG.infof("Revoked credential retention purge: %d records removed", purged);
        }
    }

    @Scheduled(cron = "${casehub.authn.credential.retention.grace-purge-cron:0 30 3 * * ?}")
    @Transactional
    void purgeExpiredGracePeriodCredentials() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(expiredGraceRetentionDays));
        int purged = entityManager.createQuery(
                        "DELETE FROM StaticCredentialEntity e " +
                        "WHERE e.status = :status AND e.expiresAt IS NOT NULL AND e.expiresAt < :cutoff")
                .setParameter("status", CredentialState.GRACE_PERIOD)
                .setParameter("cutoff", cutoff)
                .executeUpdate();
        if (purged > 0) {
            LOG.infof("Expired grace-period credential retention purge: %d records removed", purged);
        }
    }
}
