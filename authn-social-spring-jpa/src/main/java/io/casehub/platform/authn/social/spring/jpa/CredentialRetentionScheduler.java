package io.casehub.platform.authn.social.spring.jpa;

import io.casehub.platform.api.authn.CredentialState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Component
public class CredentialRetentionScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(CredentialRetentionScheduler.class);

    private final StaticCredentialRepository repo;
    private final int revokedRetentionDays;
    private final int expiredGraceDays;

    public CredentialRetentionScheduler(
            StaticCredentialRepository repo,
            @Value("${casehub.authn.credential.retention.revoked-days:365}") int revokedRetentionDays,
            @Value("${casehub.authn.credential.retention.expired-grace-days:30}") int expiredGraceDays) {
        this.repo = repo;
        this.revokedRetentionDays = revokedRetentionDays;
        this.expiredGraceDays = expiredGraceDays;
    }

    @Scheduled(cron = "${casehub.authn.credential.retention.revoked-purge-cron:0 0 3 * * ?}")
    @Transactional
    public void purgeRevokedCredentials() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(revokedRetentionDays));
        int purged = repo.deleteByStatusAndUpdatedAtBefore(CredentialState.REVOKED, cutoff);
        if (purged > 0) {
            LOG.info("Revoked credential retention purge: {} records removed", purged);
        }
    }

    @Scheduled(cron = "${casehub.authn.credential.retention.grace-purge-cron:0 30 3 * * ?}")
    @Transactional
    public void purgeExpiredGracePeriodCredentials() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(expiredGraceDays));
        int purged = repo.deleteByStatusAndExpiredBefore(CredentialState.GRACE_PERIOD, cutoff);
        if (purged > 0) {
            LOG.info("Expired grace-period credential retention purge: {} records removed", purged);
        }
    }
}
