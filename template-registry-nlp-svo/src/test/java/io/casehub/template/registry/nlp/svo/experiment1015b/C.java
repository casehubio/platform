package io.casehub.template.registry.nlp.svo.experiment1015b;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** THROWAWAY experiment (#1015 round 2): corpora. Gold for the independent corpus was hand-written BEFORE the first run. */
final class C {
    static final String REJECT = "REJECT";
    /** schema promises it, this experiment did not implement it: a reject is a known gap, an accept is suspicious. */
    static final String GAP = "GAP";

    record Case(String id, String src, String clause, String gold, String tag) {}

    record Item(String file, String kind, String clause) {}   // kind: cond | action | event | group

    // ---------- round 1 corpus, via reflection (round 1 classes are package-private) ----------

    static List<Case> round1() throws Exception {
        Class<?> corpus = Class.forName("io.casehub.template.registry.nlp.svo.experiment1015.Corpus");
        Method all = corpus.getDeclaredMethod("all");
        all.setAccessible(true);
        List<Case> out = new ArrayList<>();
        for (Object o : (List<?>) all.invoke(null)) {
            out.add(new Case("R1-" + acc(o, "id"), "R1", (String) acc(o, "clause"), (String) acc(o, "expected"), "-"));
        }
        return out;
    }

    private static Object acc(Object rec, String name) throws Exception {
        Method m = rec.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(rec);
    }

    // ---------- independent corpus: extraction ----------

    static List<Item> extract(Path file) throws Exception {
        List<Item> out = new ArrayList<>();
        boolean inThen = false;
        String f = file.getFileName().toString();
        for (String line : Files.readAllLines(file)) {
            String t = line.trim();
            if (t.equals("then:")) { inThen = true; continue; }
            if (t.startsWith("Rule:") || t.startsWith("Definition:") || t.startsWith("When") || t.startsWith("## ")) { inThen = false; continue; }
            if (!t.startsWith("- ")) continue;
            String body = t.substring(2).trim();
            if (body.endsWith(":")) { out.add(new Item(f, "group", body)); continue; }
            if (body.matches("(\\d+ or more times|\\d+ to \\d+ times|exactly \\d+ times|optionally): .*")) { out.add(new Item(f, "event", body)); continue; }
            if (body.startsWith("not: ")) { out.add(new Item(f, "group", "not:")); body = body.substring(5).trim(); }
            if (inThen) { out.add(new Item(f, "action", body)); continue; }
            if (body.matches(".*(login fails|is requested|is approved|logout occurs).*") || body.matches("no .* within .*")) {
                out.add(new Item(f, "event", body));
                continue;
            }
            out.add(new Item(f, "cond", body));
        }
        return out;
    }

    /** clause => gold ## tag.  tag: '-' needs nothing beyond round 1; shape:X; resolver:X; stray:X; stray0+shape:X = stray under v0, promised by v1. */
    static final String GOLD = """
            a customer credit score is under 500 => LT(Customer.creditScore,num:500) ## -
            an invoice is overdue => STATE(Invoice.status,enum:InvoiceStatus.OVERDUE) ## -
            the invoice total is over $5,000 => GT(Invoice.total,money:5000) ## -
            a customer has at least 3 overdue invoices => HAS_GE(Customer.invoices[status=OVERDUE],3) ## shape:HAS_GE
            the customer credit score is under 600 => LT(Customer.creditScore,num:600) ## -
            the customer has an overdue invoice => HAS(Customer.invoices[status=OVERDUE]) ## -
            the invoice total is over $20,000 => GT(Invoice.total,money:20000) ## -
            the customer is high-risk => TERM(Customer,term:high-risk) ## shape:TERM
            the customer has had no payment in 60 days => NO_IN_WINDOW(Customer,Payment,dur:60day) ## -
            a customer has a pending invoice => HAS(Customer.invoices[status=PENDING]) ## -
            a customer has an overdue invoice => HAS(Customer.invoices[status=OVERDUE]) ## -
            the customer credit score is between 600 and 700 => BETWEEN(Customer.creditScore,num:600,num:700) ## -
            the invoice total is over $50,000 => GT(Invoice.total,money:50000) ## -
            a customer has an invoice => HAS(Customer.invoices) ## -
            the customer status is active => STATE(Customer.status,enum:CustomerStatus.ACTIVE) ## -
            the invoice due date is more than 120 days ago => AGO_GT(Invoice.dueDate,dur:120day) ## shape:AGO_GT
            a customer has no invoices => HAS_NO(Customer.invoices) ## -
            the invoice is paid => STATE(Invoice.status,enum:InvoiceStatus.PAID) ## -
            the customer has a pending invoice => HAS(Customer.invoices[status=PENDING]) ## -
            the customer last payment date is more than 365 days ago => AGO_GT(Customer.lastPaymentDate,dur:365day) ## shape:AGO_GT
            the customer has no pending invoices => HAS_NO(Customer.invoices[status=PENDING]) ## -
            the customer is dormant => TERM(Customer,term:dormant) ## shape:TERM
            the invoice total is at least $100 => GE(Invoice.total,money:100) ## -
            the customer credit score is under 550 => LT(Customer.creditScore,num:550) ## -
            the customer has had no payment in 90 days => NO_IN_WINDOW(Customer,Payment,dur:90day) ## -
            a payment amount is at least $100,000 => GE(Payment.amount,money:100000) ## -
            the total of the customer invoices is over $1,000,000 => REJECT ## stray:aggregate-invented
            the customer is key-account => TERM(Customer,term:key-account) ## shape:TERM
            the invoice total is more than the customer last payment amount => REJECT ## stray:unknown-property
            a customer name is "Acme Holdings" => EQ(Customer.name,str:Acme Holdings) ## resolver:quoted-text
            an invoice is pending => STATE(Invoice.status,enum:InvoiceStatus.PENDING) ## -
            the invoice due date is within the next 7 days => WITHIN_NEXT(Invoice.dueDate,dur:7day) ## stray0+shape:WITHIN_NEXT
            the customer has at least 2 overdue invoices => HAS_GE(Customer.invoices[status=OVERDUE],2) ## shape:HAS_GE
            the customer credit score is at least 750 => GE(Customer.creditScore,num:750) ## -
            the customer is delinquent => TERM(Customer,term:delinquent) ## shape:TERM
            an invoice total is over $1,000 => GT(Invoice.total,money:1000) ## -
            a payment amount is over $9,000 => GT(Payment.amount,money:9000) ## -
            the payment date is within the last 7 days => WITHIN_LAST(Payment.date,dur:7day) ## shape:WITHIN_LAST
            the customer has at least 3 payments => HAS_GE(Customer.payments,3) ## stray0+shape:HAS_GE
            a customer status is active => STATE(Customer.status,enum:CustomerStatus.ACTIVE) ## -
            the customer has had no payment in 180 days => NO_IN_WINDOW(Customer,Payment,dur:180day) ## -
            the customer credit score is under 650 => LT(Customer.creditScore,num:650) ## -
            the customer has had no payment in 30 days => NO_IN_WINDOW(Customer,Payment,dur:30day) ## -
            suspend the customer => SUSPEND(Customer) ## shape:SUSPEND
            notify account manager about the invoice => NOTIFY(enum:Recipient.ACCOUNT_MANAGER,Invoice) ## shape:NOTIFY
            notify account manager about the customer => NOTIFY(enum:Recipient.ACCOUNT_MANAGER,Customer) ## shape:NOTIFY
            notify compliance about the customer => NOTIFY(enum:Recipient.COMPLIANCE,Customer) ## shape:NOTIFY
            escalate the customer to legal => ESCALATE(Customer,enum:Team.LEGAL) ## -
            escalate the customer to collections => ESCALATE(Customer,enum:Team.COLLECTIONS) ## -
            flag the account for review => FLAG(Account) ## shape:FLAG
            set the customer status to active => SET(Customer.status,enum:CustomerStatus.ACTIVE) ## shape:SET
            a customer's credit score is under 500 => LT(Customer.creditScore,num:500) ## -
            the customer's credit score is under 600 => LT(Customer.creditScore,num:600) ## -
            a customer is high-risk => TERM(Customer,term:high-risk) ## shape:TERM
            a customer's credit score is between 600 and 700 => BETWEEN(Customer.creditScore,num:600,num:700) ## -
            a customer is active => STATE(Customer.status,enum:CustomerStatus.ACTIVE) ## -
            the customer has an invoice => HAS(Customer.invoices) ## -
            the invoice's due date is more than 120 days ago => AGO_GT(Invoice.dueDate,dur:120day) ## shape:AGO_GT
            there is a customer => EXISTS(Customer) ## shape:EXISTS
            the customer has no invoices => HAS_NO(Customer.invoices) ## -
            the invoice becomes paid => BECOMES(Invoice.status,enum:InvoiceStatus.PAID) ## shape:BECOMES
            the customer has no overdue invoices => HAS_NO(Customer.invoices[status=OVERDUE]) ## -
            the customer's last payment date is more than 1 year ago => AGO_GT(Customer.lastPaymentDate,dur:1year) ## shape:AGO_GT
            a customer is dormant => TERM(Customer,term:dormant) ## shape:TERM
            the customer's credit score is under 550 => LT(Customer.creditScore,num:550) ## -
            there is a payment => EXISTS(Payment) ## shape:EXISTS
            the payment amount is at least $100,000 => GE(Payment.amount,money:100000) ## -
            the sum of the invoice totals of the customer is over $1,000,000 => GAP ## resolver:aggregate
            a customer is a key account => TERM(Customer,term:key account) ## shape:TERM
            the highest overdue invoice total of the customer is over 2 times the highest payment amount of the customer => GAP ## resolver:aggregate
            a customer's name is "Acme Holdings" => EQ(Customer.name,str:Acme Holdings) ## resolver:quoted-text
            an invoice's due date is within the next 7 days => WITHIN_NEXT(Invoice.dueDate,dur:7day) ## shape:WITHIN_NEXT
            the invoice is pending => STATE(Invoice.status,enum:InvoiceStatus.PENDING) ## -
            the customer's credit score is at least 750 => GE(Customer.creditScore,num:750) ## -
            a customer is delinquent => TERM(Customer,term:delinquent) ## shape:TERM
            an invoice's total is over $1,000 => GT(Invoice.total,money:1000) ## -
            the invoice is overdue => STATE(Invoice.status,enum:InvoiceStatus.OVERDUE) ## -
            the customer has a payment A => HAS(Customer.payments#A) ## resolver:label
            the customer has a payment B => HAS(Customer.payments#B) ## resolver:label
            the customer has a payment C => HAS(Customer.payments#C) ## resolver:label
            payment A's amount is over $9,000 => GT(Payment#A.amount,money:9000) ## resolver:label
            payment B's amount is over $9,000 => GT(Payment#B.amount,money:9000) ## resolver:label
            payment C's amount is over $9,000 => GT(Payment#C.amount,money:9000) ## resolver:label
            payment A's date is within the last 7 days => WITHIN_LAST(Payment#A.date,dur:7day) ## shape:WITHIN_LAST
            payment B's date is within the last 7 days => WITHIN_LAST(Payment#B.date,dur:7day) ## shape:WITHIN_LAST
            payment C's date is within the last 7 days => WITHIN_LAST(Payment#C.date,dur:7day) ## shape:WITHIN_LAST
            the customer has had a payment in 180 days => IN_WINDOW(Customer,Payment,dur:180day) ## shape:IN_WINDOW
            the customer's credit score is at least 650 => GE(Customer.creditScore,num:650) ## -
            the customer is a key account => TERM(Customer,term:key account) ## shape:TERM
            there is a product => EXISTS(Product) ## shape:EXISTS
            the number of distinct customers of the orders of the product is at least 3 => GAP ## resolver:aggregate
            the number of distinct customers of the orders of the product is at least 10 => GAP ## resolver:aggregate
            a customer has an order => REJECT ## stray:reverse-possession
            a customer has an order A => REJECT ## stray:reverse-possession
            the customer has an order B => REJECT ## stray:reverse-possession
            a customer A has an order C => REJECT ## stray:reverse-possession
            a customer B has an order D => REJECT ## stray:reverse-possession
            the product of the order is the product => EQ(Order.product,Product) ## resolver:entity-equality
            the product of order A is the product of order B => EQ(Order#A.product,Order#B.product) ## resolver:entity-equality
            the product of order C is the product of order D => EQ(Order#C.product,Order#D.product) ## resolver:entity-equality
            a customer A has an overdue invoice C => HAS(Customer#A.invoices[status=OVERDUE]#C) ## resolver:label
            a customer B has an overdue invoice D => HAS(Customer#B.invoices[status=OVERDUE]#D) ## resolver:label
            invoice C's total equals invoice D's total => EQ(Invoice#C.total,Invoice#D.total) ## resolver:label
            order A's date is within the last 7 days => WITHIN_LAST(Order#A.date,dur:7day) ## shape:WITHIN_LAST
            order B's date is within the last 7 days => WITHIN_LAST(Order#B.date,dur:7day) ## shape:WITHIN_LAST
            a customer A has a payment C => HAS(Customer#A.payments#C) ## resolver:label
            a customer B has an invoice D => HAS(Customer#B.invoices#D) ## resolver:label
            payment C's amount equals invoice D's total => EQ(Payment#C.amount,Invoice#D.total) ## resolver:label
            customer A is suspended => STATE(Customer#A.status,enum:CustomerStatus.SUSPENDED) ## resolver:label
            customer B is suspended => STATE(Customer#B.status,enum:CustomerStatus.SUSPENDED) ## resolver:label
            notify compliance about the payment => NOTIFY(enum:Recipient.COMPLIANCE,Payment) ## shape:NOTIFY
            notify account manager about customer A => NOTIFY(enum:Recipient.ACCOUNT_MANAGER,Customer#A) ## shape:NOTIFY
            notify account manager about customer B => NOTIFY(enum:Recipient.ACCOUNT_MANAGER,Customer#B) ## shape:NOTIFY
            notify compliance about payment C => NOTIFY(enum:Recipient.COMPLIANCE,Payment#C) ## shape:NOTIFY
            escalate customer A to legal => ESCALATE(Customer#A,enum:Team.LEGAL) ## resolver:label
            escalate customer B to legal => ESCALATE(Customer#B,enum:Team.LEGAL) ## resolver:label
            """;

    static Map<String, String[]> gold() {
        Map<String, String[]> m = new LinkedHashMap<>();
        for (String line : GOLD.split("\n")) {
            if (line.isBlank()) continue;
            String[] a = line.split(" => ");
            String[] b = a[1].split(" ## ");
            m.put(a[0].trim(), new String[] {b[0].trim(), b[1].trim()});
        }
        return m;
    }

    /** Unique cond + action clauses of the given files, with gold. */
    static List<Case> independent(List<Item> items) {
        Map<String, String[]> gold = gold();
        Map<String, Case> out = new LinkedHashMap<>();
        for (Item it : items) {
            if (!it.kind().equals("cond") && !it.kind().equals("action")) continue;
            if (out.containsKey(it.clause())) continue;
            String[] g = gold.getOrDefault(it.clause(), new String[] {"NO_GOLD", "?"});
            String src = (it.file().contains("round1") ? "I1" : "I2") + (it.kind().equals("action") ? "act" : "");
            out.put(it.clause(), new Case(src + "-" + (out.size() + 1), src, it.clause(), g[0], g[1]));
        }
        return new ArrayList<>(out.values());
    }

    // ---------- harsh-model corpus (self-written, gold written before the first run) ----------

    static List<Case> harsh() {
        List<Case> c = new ArrayList<>();
        h(c, "the customer number of employees is over 50", "GT(Customer.numberOfEmployees,num:50)");
        h(c, "the number of employees of the customer is at least 10", "GE(Customer.numberOfEmployees,num:10)");
        h(c, "the customer time to pay is under 30", "LT(Customer.timeToPay,num:30)");
        h(c, "the customer time to pay is from 10 to 30", "BETWEEN(Customer.timeToPay,num:10,num:30)");
        h(c, "the customer orders in progress is 5 or more", "GE(Customer.ordersInProgress,num:5)");
        h(c, "the customer not before is under the invoice due date", "LT(Customer.notBefore,Invoice.dueDate)");
        h(c, "the invoice pay at least is at least $50", "GE(Invoice.payAtLeast,money:50)");
        h(c, "the invoice pay at least is at least the invoice vat amount", "GE(Invoice.payAtLeast,Invoice.vatAmount)");
        h(c, "the invoice amount between tiers is between $100 and $500", "BETWEEN(Invoice.amountBetweenTiers,money:100,money:500)");
        h(c, "the invoice total is between the invoice amount between tiers and the invoice tax and fees",
                "BETWEEN(Invoice.total,Invoice.amountBetweenTiers,Invoice.taxAndFees)");
        h(c, "the invoice balance under review is under $1,000", "LT(Invoice.balanceUnderReview,money:1000)");
        h(c, "the invoice total is over $500 and under the invoice balance under review", "RANGE(Invoice.total,money:500,Invoice.balanceUnderReview)");
        h(c, "the invoice as is value is $500", "EQ(Invoice.asIsValue,money:500)");
        h(c, "the invoice as is value is not $500", "NE(Invoice.asIsValue,money:500)");
        h(c, "the as is value of the invoice is over the invoice total", "GT(Invoice.asIsValue,Invoice.total)");
        h(c, "the invoice vat amount exceeds $100", "GT(Invoice.vatAmount,money:100)");
        h(c, "the invoice due date utc is under the invoice due date", "LT(Invoice.dueDateUTC,Invoice.dueDate)");
        h(c, "the invoice url path is \"home\"", "EQ(Invoice.URLPath,str:home)");
        h(c, "the invoice carried over is over $500", "GT(Invoice.carriedOver,money:500)");
        h(c, "the invoice carried over is over the invoice amount over limit", "GT(Invoice.carriedOver,Invoice.amountOverLimit)");
        h(c, "the customer to do count is 3 or less", "LE(Customer.toDoCount,num:3)");
        h(c, "set the customer to do count to 0", "SET(Customer.toDoCount,num:0)");
        h(c, "set the customer time to pay to the customer to do count", "SET(Customer.timeToPay,Customer.toDoCount)");
        h(c, "the customer terms and conditions date is between the customer date of birth and the invoice due date",
                "BETWEEN(Customer.termsAndConditionsDate,Customer.dateOfBirth,Invoice.dueDate)");
        h(c, "the customer has no addresses", "HAS_NO(Customer.addresses)");
        h(c, "a customer has an address", "HAS(Customer.addresses)");
        h(c, "the customer has at least 2 addresses", "HAS_GE(Customer.addresses,2)");
        h(c, "the customer has no people", "HAS_NO(Customer.contacts)");
        h(c, "the customer has no contacts", "HAS_NO(Customer.contacts)");
        h(c, "a customer has a contact", "HAS(Customer.contacts)");
        h(c, "a customer has a person", "HAS(Customer.contacts)");
        h(c, "the invoice has a category", "HAS(Invoice.categories)");
        h(c, "the invoice has no categories", "HAS_NO(Invoice.categories)");
        h(c, "the customer is active", "STATE(Customer.status,enum:CustomerStatus.ACTIVE)");
        h(c, "the customer is active is \"yes\"", "EQ(Customer.isActive,str:yes)");
        h(c, "the invoice bill to is active", "STATE(Invoice.billTo.status,enum:CustomerStatus.ACTIVE)");
        h(c, "the invoice pay at least $50", REJECT);
        h(c, "the customer time to pay is under", REJECT);
        h(c, "the invoice amount between tiers is between $100", REJECT);
        h(c, "the customer orders in progress", REJECT);
        h(c, "the invoice balance under review", REJECT);
        h(c, "the invoice carried over $500", REJECT);
        h(c, "the customer time to pay", REJECT);
        h(c, "set the customer to do count", REJECT);
        h(c, "the invoice total is over the invoice carried", REJECT);
        h(c, "the customer number of employees is over 50 or more", REJECT);
        h(c, "the customer not before is not more than 30 days ago", REJECT);
        return c;
    }

    private static void h(List<Case> c, String clause, String gold) {
        c.add(new Case("H" + (c.size() + 1), "H", clause, gold, "-"));
    }

    static String verdict(String gold, D.Outcome o) {
        if (gold.equals("NO_GOLD")) return "NO_GOLD";
        if (gold.equals(REJECT)) return o.accepted() ? "WRONG_ACCEPT" : "CORRECT";
        if (gold.equals(GAP)) return o.accepted() ? "MISBIND" : "KNOWN_GAP";
        if (o.status().equals("AMBIGUOUS")) return "AMBIGUOUS";
        if (!o.accepted()) return "WRONG_REJECT";
        return o.binding().equals(gold) ? "CORRECT" : "MISBIND";
    }
}
