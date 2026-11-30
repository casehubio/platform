package io.casehub.rule.language.testmodel;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Invoice {
    private final BigDecimal total;
    private final InvoiceStatus status;
    private final LocalDate dueDate;

    public Invoice(BigDecimal total, InvoiceStatus status, LocalDate dueDate) {
        this.total = total;
        this.status = status;
        this.dueDate = dueDate;
    }

    public BigDecimal getTotal() { return total; }
    public InvoiceStatus getStatus() { return status; }
    public LocalDate getDueDate() { return dueDate; }
}
