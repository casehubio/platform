package io.casehub.template.registry.nlp.svo.experiment1015;

import java.util.ArrayList;
import java.util.List;

/** THROWAWAY experiment (#1015): clauses with expectations written BEFORE the first run. */
final class Corpus {
    static final String REJECT = "REJECT";

    record Case(String id, char group, String clause, String expected) {}

    static List<Case> all() {
        List<Case> c = new ArrayList<>();
        String gt10k = "GT(Invoice.total,money:10000)";
        String overdue = "STATE(Invoice.status,enum:InvoiceStatus.OVERDUE)";
        String notPaid = "NOT_STATE(Invoice.status,enum:InvoiceStatus.PAID)";
        String hasOverdue = "HAS(Customer.invoices[status=OVERDUE])";
        String win90 = "NO_IN_WINDOW(Customer,Payment,dur:90day)";

        // (a) valid canonical
        a(c, 'A', "the invoice total is over $10,000", gt10k);
        a(c, 'A', "the customer credit score is under 600", "LT(Customer.creditScore,num:600)");
        a(c, 'A', "the customer credit score is at least 700", "GE(Customer.creditScore,num:700)");
        a(c, 'A', "the invoice total is at most $500", "LE(Invoice.total,money:500)");
        a(c, 'A', "the payment amount equals the invoice total", "EQ(Payment.amount,Invoice.total)");
        a(c, 'A', "the invoice is overdue", overdue);
        a(c, 'A', "the invoice is not paid", notPaid);
        a(c, 'A', "a customer has an overdue invoice", hasOverdue);
        a(c, 'A', "a customer has no invoices", "HAS_NO(Customer.invoices)");
        a(c, 'A', "the customer credit score is between 500 and 700", "BETWEEN(Customer.creditScore,num:500,num:700)");
        a(c, 'A', "the customer has had no payment in 90 days", win90);
        a(c, 'A', "escalate the invoice to collections", "ESCALATE(Invoice,enum:Team.COLLECTIONS)");
        a(c, 'A', "the invoice total is over $500 and under $1,000", "RANGE(Invoice.total,money:500,money:1000)");
        a(c, 'A', "the customer status is suspended", "STATE(Customer.status,enum:CustomerStatus.SUSPENDED)");
        a(c, 'A', "the invoice total exceeds $10,000", gt10k);
        a(c, 'A', "the customer credit score is 700", "EQ(Customer.creditScore,num:700)");

        // (b) valid minor variations
        a(c, 'B', "the total of the invoice is over $10,000", gt10k);
        a(c, 'B', "the invoice's total is over $10,000", gt10k);
        a(c, 'B', "the invoice total is more than $10,000", gt10k);
        a(c, 'B', "the invoice total is greater than $10,000", gt10k);
        a(c, 'B', "invoice total exceeds $10,000", gt10k);
        a(c, 'B', "the credit score of the customer is less than 600", "LT(Customer.creditScore,num:600)");
        a(c, 'B', "the customer's credit score is below 600", "LT(Customer.creditScore,num:600)");
        a(c, 'B', "the customer credit score is no less than 700", "GE(Customer.creditScore,num:700)");
        a(c, 'B', "the customer credit score is 700 or more", "GE(Customer.creditScore,num:700)");
        a(c, 'B', "the invoice total is no more than $500", "LE(Invoice.total,money:500)");
        a(c, 'B', "the invoice total is $500 or less", "LE(Invoice.total,money:500)");
        a(c, 'B', "the payment amount is equal to the invoice total", "EQ(Payment.amount,Invoice.total)");
        a(c, 'B', "the customer credit score is exactly 700", "EQ(Customer.creditScore,num:700)");
        a(c, 'B', "the invoice is currently overdue", overdue);
        a(c, 'B', "the invoice is marked as overdue", overdue);
        a(c, 'B', "the invoice status is overdue", overdue);
        a(c, 'B', "the status of the invoice is not paid", notPaid);
        a(c, 'B', "the invoice is no longer pending", "NOT_STATE(Invoice.status,enum:InvoiceStatus.PENDING)");
        a(c, 'B', "a customer has at least one overdue invoice", hasOverdue);
        a(c, 'B', "the customer does not have any invoices", "HAS_NO(Customer.invoices)");
        a(c, 'B', "the customer credit score is from 500 to 700", "BETWEEN(Customer.creditScore,num:500,num:700)");
        a(c, 'B', "the customer has had no payment in the last 90 days", win90);
        a(c, 'B', "the customer has not had a payment for 3 months", "NO_IN_WINDOW(Customer,Payment,dur:3month)");
        a(c, 'B', "escalate the invoice to the back office team", "ESCALATE(Invoice,enum:Team.BACK_OFFICE)");
        a(c, 'B', "the due date of the invoice is under the last payment date of the customer of the invoice",
                "LT(Invoice.dueDate,Invoice.customer.lastPaymentDate)");
        a(c, 'B', "the invoice was overdue", overdue);
        a(c, 'B', "the invoice total exceeded $10,000", gt10k);
        a(c, 'B', "the credit score is under 600", "LT(Customer.creditScore,num:600)");
        a(c, 'B', "the customer doesn't have any invoices", "HAS_NO(Customer.invoices)");
        a(c, 'B', "the invoice's customer's credit score is at least 700", "GE(Invoice.customer.creditScore,num:700)");

        // (c) must reject
        a(c, 'C', "the invoice total is over pending", REJECT);               // type error: enum vs money
        a(c, 'C', "the invoice status is over $500", REJECT);                 // enum not comparable
        a(c, 'C', "the customer credit score is over $500", REJECT);          // money vs number
        a(c, 'C', "the invoice total is over 10000", REJECT);                 // number vs money (strict by design choice)
        a(c, 'C', "the invoice is suspended", REJECT);                        // not an InvoiceStatus
        a(c, 'C', "the customer is paid", REJECT);                            // not a CustomerStatus
        a(c, 'C', "the invoice colour is over $500", REJECT);                 // unknown property
        a(c, 'C', "the shipment total is over $500", REJECT);                 // unknown type
        a(c, 'C', "the invoice total is over", REJECT);                       // missing value
        a(c, 'C', "is over $500", REJECT);                                    // missing subject
        a(c, 'C', "the invoice total over $500", REJECT);                     // no verb
        a(c, 'C', "the invoice total is between $500", REJECT);               // incomplete between
        a(c, 'C', "a customer has an overdue payment", REJECT);               // Customer has no payments property
        a(c, 'C', "the customer has had no payment in ninety days", REJECT);  // not a duration
        a(c, 'C', "escalate the invoice to marketing", REJECT);               // unknown team
        a(c, 'C', "escalate the invoice total to collections", REJECT);       // not an entity
        a(c, 'C', "the status is overdue", REJECT);                           // ambiguous bare property (2 owners)
        a(c, 'C', "the invoice total is over $500 and the customer is suspended", REJECT); // two clauses on one line
        a(c, 'C', "the invoice total is over $10,00", REJECT);                // malformed money
        a(c, 'C', "the invoice total is not over $500", REJECT);              // negated comparison: no shape
        a(c, 'C', "the invoice is overdue today", REJECT);                    // trailing junk
        a(c, 'C', "the customer of the customer is suspended", REJECT);       // no Customer.customer
        a(c, 'C', "the invoice total is over the customer name", REJECT);     // money vs string
        a(c, 'C', "the customer has had no payment in the last 90", REJECT);  // truncated: unit missing
        a(c, 'C', "the customer has had no payment in the last 90 days and the invoice total is over $500", REJECT); // trailing clause
        a(c, 'C', "the customer credit score is 700 or more or less", REJECT); // trailing words after final literal
        a(c, 'C', "escalate the invoice to the collections team immediately", REJECT); // trailing word after final literal
        a(c, 'C', "the customer credit score is 700 or", REJECT);             // truncated

        // (d) adversarial for greedy capture
        a(c, 'D', "the amount over the limit is over $500", "GT(Invoice.amountOverLimit,money:500)");
        a(c, 'D', "the invoice amount over limit exceeds $500", "GT(Invoice.amountOverLimit,money:500)");
        a(c, 'D', "the amount over limit of the invoice is over the invoice total", "GT(Invoice.amountOverLimit,Invoice.total)");
        a(c, 'D', "the date of birth of the customer of the invoice is under the invoice due date",
                "LT(Invoice.customer.dateOfBirth,Invoice.dueDate)");
        a(c, 'D', "the customer days in arrears is over 30", "GT(Customer.daysInArrears,num:30)");
        a(c, 'D', "the invoice total is between the invoice tax and fees and $500", "BETWEEN(Invoice.total,Invoice.taxAndFees,money:500)");
        a(c, 'D', "the invoice total is between $100 and the invoice tax and fees", "BETWEEN(Invoice.total,money:100,Invoice.taxAndFees)");
        a(c, 'D', "escalate the invoice bill to to legal", "ESCALATE(Invoice.billTo,enum:Team.LEGAL)");
        a(c, 'D', "escalate the bill to of the invoice to legal", "ESCALATE(Invoice.billTo,enum:Team.LEGAL)");
        a(c, 'D', "the invoice total is more than $500 and less than $1,000", "RANGE(Invoice.total,money:500,money:1000)");
        a(c, 'D', "the invoice total is over the invoice tax and fees", "GT(Invoice.total,Invoice.taxAndFees)");
        a(c, 'D', "the invoice total is over the invoice tax and fees and under $1,000", "RANGE(Invoice.total,Invoice.taxAndFees,money:1000)");
        a(c, 'D', "the invoice is not overdue", "NOT_STATE(Invoice.status,enum:InvoiceStatus.OVERDUE)");
        a(c, 'D', "the customer days in arrears is 30 or more", "GE(Customer.daysInArrears,num:30)");
        a(c, 'D', "the customer days in arrears is at least the customer credit score", "GE(Customer.daysInArrears,Customer.creditScore)");
        a(c, 'D', "the invoice tax and fees is between $100 and $500", "BETWEEN(Invoice.taxAndFees,money:100,money:500)");
        a(c, 'D', "the invoice tax and fees is $100 or more", "GE(Invoice.taxAndFees,money:100)");
        a(c, 'D', "the invoice bill to is suspended", "STATE(Invoice.billTo.status,enum:CustomerStatus.SUSPENDED)");
        a(c, 'D', "the invoice is not marked as paid", notPaid);
        a(c, 'D', "the invoice total is at least $500 or more", REJECT);      // two shapes glued
        a(c, 'D', "the customer has no overdue invoices", "HAS_NO(Customer.invoices[status=OVERDUE])");
        a(c, 'D', "the invoice total is over $500 or more", REJECT);
        a(c, 'D', "the invoice total is $500", "EQ(Invoice.total,money:500)"); // EQ vs STATE share '${s} is ${x}'
        a(c, 'D', "the customer is active and the invoice is overdue", REJECT);
        a(c, 'D', "the invoice is overdue or paid", REJECT);                  // embedded disjunction
        a(c, 'D', "the invoice total is under $1,000 and over $500", REJECT); // no such shape (reverse of RANGE)
        return c;
    }

    private static void a(List<Case> c, char group, String clause, String expected) {
        long n = c.stream().filter(x -> x.group() == group).count() + 1;
        c.add(new Case(group + String.valueOf(n), group, clause, expected));
    }
}
