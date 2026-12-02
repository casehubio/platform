package io.casehub.rule.language.tutorial.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Policy {
    private final BigDecimal premium;
    private final LocalDate expiryDate;
    private final PolicyStatus status;

    public Policy(BigDecimal premium, LocalDate expiryDate, PolicyStatus status) {
        this.premium = premium;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    public BigDecimal getPremium() { return premium; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public PolicyStatus getStatus() { return status; }
}
