package io.casehub.rule.language.testmodel;

import java.time.LocalDate;
import java.util.List;

public class Customer {
    private final String name;
    private final int creditScore;
    private final CustomerStatus status;
    private final List<Invoice> invoices;
    private final List<Payment> payments;
    private final LocalDate lastPaymentDate;

    public Customer(String name, int creditScore, CustomerStatus status,
                    List<Invoice> invoices, List<Payment> payments, LocalDate lastPaymentDate) {
        this.name = name;
        this.creditScore = creditScore;
        this.status = status;
        this.invoices = invoices;
        this.payments = payments;
        this.lastPaymentDate = lastPaymentDate;
    }

    public String getName() { return name; }
    public int getCreditScore() { return creditScore; }
    public CustomerStatus getStatus() { return status; }
    public List<Invoice> getInvoices() { return invoices; }
    public List<Payment> getPayments() { return payments; }
    public LocalDate getLastPaymentDate() { return lastPaymentDate; }
}
