package io.casehub.rule.language.testmodel;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Payment {
    private final BigDecimal amount;
    private final LocalDate date;

    public Payment(BigDecimal amount, LocalDate date) {
        this.amount = amount;
        this.date = date;
    }

    public BigDecimal getAmount() { return amount; }
    public LocalDate getDate() { return date; }
}
