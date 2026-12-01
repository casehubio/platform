package io.casehub.rule.language;

import io.casehub.rule.language.api.*;
import io.casehub.rule.language.testmodel.Customer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReversePossessionTest {

    static ModelDescriptor billing;
    static ClauseChecker checker;

    @BeforeAll
    static void setup() {
        billing = new ReflectionModelProvider().build("billing", Customer.class);
        checker = ClauseChecker.forModel(billing);
    }

    @Test
    void inverse_relation_registered() {
        var invoiceRels = billing.relationsOf("Invoice");
        assertTrue(invoiceRels.stream().anyMatch(r ->
                        r.targetType().equals("Customer") &&
                        r.direction() == RelationDescriptor.Direction.INVERSE),
                "Invoice should have inverse relation to Customer: " + invoiceRels);
    }

    @Test
    void forward_relation_still_works() {
        var result = checker.check("the customer has an overdue invoice",
                billing.type("Customer"));
        assertInstanceOf(ClauseResult.Accepted.class, result,
                "Forward possession should still work: " + result);
    }

    @Test
    void payment_has_inverse_to_customer() {
        var paymentRels = billing.relationsOf("Payment");
        assertTrue(paymentRels.stream().anyMatch(r ->
                        r.targetType().equals("Customer") &&
                        r.direction() == RelationDescriptor.Direction.INVERSE),
                "Payment should have inverse relation to Customer: " + paymentRels);
    }
}
