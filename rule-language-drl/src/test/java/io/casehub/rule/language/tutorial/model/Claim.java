package io.casehub.rule.language.tutorial.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Claim {
    private final BigDecimal amount;
    private final LocalDate filingDate;
    private final ClaimStatus status;

    public Claim(BigDecimal amount, LocalDate filingDate, ClaimStatus status) {
        this.amount = amount;
        this.filingDate = filingDate;
        this.status = status;
    }

    public BigDecimal getAmount() { return amount; }
    public LocalDate getFilingDate() { return filingDate; }
    public ClaimStatus getStatus() { return status; }
}
