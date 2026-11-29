package io.casehub.template.registry.nlp.svo.experiment1015;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** THROWAWAY experiment (#1015): tiny data model the lexicon is derived from. */
final class Model {
    private Model() {}

    enum CustomerStatus { ACTIVE, SUSPENDED, CLOSED }
    enum InvoiceStatus { PENDING, OVERDUE, PAID }
    enum Team { COLLECTIONS, LEGAL, BACK_OFFICE }

    // dateOfBirth, daysInArrears: adversarial additions (property names containing "of", "in")
    record Customer(String name, int creditScore, CustomerStatus status, List<Invoice> invoices,
                    LocalDate lastPaymentDate, LocalDate dateOfBirth, int daysInArrears) {}

    // amountOverLimit, taxAndFees, billTo: adversarial additions ("over", "and", "to")
    record Invoice(BigDecimal total, InvoiceStatus status, LocalDate dueDate, Customer customer,
                   BigDecimal amountOverLimit, BigDecimal taxAndFees, Customer billTo) {}

    record Payment(BigDecimal amount, LocalDate date, Customer customer) {}

    static final List<Class<?>> ENTITIES = List.of(Customer.class, Invoice.class, Payment.class);
    static final List<Class<? extends Enum<?>>> FREE_ENUMS = List.of(Team.class);
}
