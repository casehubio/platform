package io.casehub.platform.subscription.engine.experiment1015h;

import io.casehub.platform.api.subscription.SubscribableEvent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * THROWAWAY experiment (#1015 round 9): the billing model of exp3/model-billing.md (+ Customer.vip) as Java records.
 * Root types implement SubscribableEvent, so one instance is one event published into the subscription engine.
 * Nested related things are plain records (no back references, records cannot form cycles).
 */
public final class Billing {
    private Billing() {}

    public static final String TENANT = "t1";

    public enum CustomerStatus { ACTIVE, SUSPENDED, CLOSED }

    public enum InvoiceStatus { PENDING, OVERDUE, PAID }

    public record Payment(BigDecimal amount, LocalDate date, Customer customer) {}

    public record Product(String name, String category) {}

    public record Customer(String tenancyId, String name, int creditScore, CustomerStatus status, boolean vip,
                           List<Invoice> invoices, List<Payment> payments, LocalDate lastPaymentDate) implements SubscribableEvent {
        @Override public String type() { return "billing.customer"; }
    }

    public record Invoice(String tenancyId, BigDecimal total, InvoiceStatus status, LocalDate dueDate, Customer customer) implements SubscribableEvent {
        @Override public String type() { return "billing.invoice"; }
    }

    public record Order(String tenancyId, BigDecimal amount, LocalDate date, Customer customer, Product product) implements SubscribableEvent {
        @Override public String type() { return "billing.order"; }
    }

    // ------------------------------------------------------------------ builders for fixtures

    /**
     * Fixtures hold lists as ArrayList and no null top-level values: the MVEL engine types each flat-map variable by
     * the runtime class of its first value (List.of gives a non-public class; null gives no class) — see the
     * engine-behaviour checks in Experiment1015hTest.
     */
    public static Customer customer() {
        return new Customer(TENANT, "Acme", 650, CustomerStatus.ACTIVE, false, new ArrayList<>(), new ArrayList<>(), LocalDate.now().minusDays(10));
    }

    public static Customer customer(Invoice... is) { return withInvoices(customer(), List.of(is)); }

    public static Customer customerPaying(Payment... ps) { return withPayments(customer(), List.of(ps)); }

    public static Customer withName(Customer c, String v) { return new Customer(c.tenancyId(), v, c.creditScore(), c.status(), c.vip(), c.invoices(), c.payments(), c.lastPaymentDate()); }

    public static Customer withScore(Customer c, int v) { return new Customer(c.tenancyId(), c.name(), v, c.status(), c.vip(), c.invoices(), c.payments(), c.lastPaymentDate()); }

    public static Customer withStatus(Customer c, CustomerStatus v) { return new Customer(c.tenancyId(), c.name(), c.creditScore(), v, c.vip(), c.invoices(), c.payments(), c.lastPaymentDate()); }

    public static Customer withVip(Customer c, boolean v) { return new Customer(c.tenancyId(), c.name(), c.creditScore(), c.status(), v, c.invoices(), c.payments(), c.lastPaymentDate()); }

    public static Customer withInvoices(Customer c, List<Invoice> v) { return new Customer(c.tenancyId(), c.name(), c.creditScore(), c.status(), c.vip(), new ArrayList<>(v), c.payments(), c.lastPaymentDate()); }

    public static Customer withPayments(Customer c, List<Payment> v) { return new Customer(c.tenancyId(), c.name(), c.creditScore(), c.status(), c.vip(), c.invoices(), new ArrayList<>(v), c.lastPaymentDate()); }

    public static Customer withLastPayment(Customer c, LocalDate v) { return new Customer(c.tenancyId(), c.name(), c.creditScore(), c.status(), c.vip(), c.invoices(), c.payments(), v); }

    /** an invoice as a nested thing (customer left null: nested values are typed by their declared type). */
    public static Invoice invoice(String total, InvoiceStatus s, LocalDate due) { return new Invoice(TENANT, new BigDecimal(total), s, due, null); }

    public static Invoice invoice(String total, InvoiceStatus s) { return invoice(total, s, daysAgo(1)); }

    /** an invoice as the root (event): a customer is always set. */
    public static Invoice rootInvoice(String total, InvoiceStatus s, LocalDate due) { return new Invoice(TENANT, new BigDecimal(total), s, due, customer()); }

    public static Invoice invoice(String total, InvoiceStatus s, LocalDate due, Customer c) { return new Invoice(TENANT, new BigDecimal(total), s, due, c); }

    public static Payment payment(String amount, LocalDate d) { return new Payment(new BigDecimal(amount), d, null); }

    public static Order order(String amount, Customer c, Product p) { return new Order(TENANT, new BigDecimal(amount), LocalDate.now(), c, p); }

    public static LocalDate daysAgo(int n) { return LocalDate.now().minusDays(n); }

    public static LocalDate daysAhead(int n) { return LocalDate.now().plusDays(n); }
}
