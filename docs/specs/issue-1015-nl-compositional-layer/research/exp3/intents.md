# Intents (experiment 3)

Plain-language requests. Each is to be written as one rule or definition in the schema.

1. Suspend any customer whose credit score drops below 500.
2. If an invoice is overdue and worth more than five thousand dollars, tell the account manager about it.
3. Escalate to legal when a customer has three or more overdue invoices.
4. A customer counts as high-risk when their credit score is under 600 or they have an overdue invoice of more than $20,000.
5. Send high-risk customers who haven't paid anything in 60 days to collections.
6. Flag accounts where there are three failed logins followed by a successful transfer request, all inside ten minutes.
7. If someone asks for a password reset and then requests a transfer within five minutes without logging out in between, flag the account.
8. Customers with a score between 600 and 700 who have a pending invoice over $50,000 should be reported to compliance.
9. Suspend a customer if they are closed or suspended already — no wait, only if they're active and have an invoice more than 120 days past its due date.
10. Notify the account manager about any customer who has no invoices at all.
11. When an invoice gets paid and the customer's other invoices are all paid too, set the customer status to active.
12. A customer is dormant if their last payment was more than a year ago and they have no pending invoices.
13. Escalate dormant customers with any overdue invoice to collections, but don't if the invoice is under $100.
14. Flag an account when a transfer is requested and approved for the same account with no login failure before it — actually, flag when either a login fails or a password reset is requested, and then a transfer is approved within 15 minutes.
15. If exactly one of these is true — credit score under 550, an overdue invoice, no payment in 90 days — notify the account manager; if two or more are true escalate to collections.
16. Tell compliance about any single payment of $100,000 or more.
17. A customer is a key account if the sum of their invoice totals is over one million dollars.
18. For key accounts, never suspend; notify the account manager instead when an invoice is overdue.
19. Flag accounts with between two and five transfer requests followed by a logout inside one minute.
20. Suspend customers whose largest overdue invoice is more than twice their last payment amount.
21. If a customer's name is "Acme Holdings" and any invoice is overdue, escalate to legal.
22. Notify the account manager when an invoice's due date is within the next 7 days and it is still pending.
23. A customer is delinquent if they have at least two overdue invoices and haven't made a payment in 30 days, unless their credit score is at least 750.
24. Escalate delinquent customers to collections and also suspend them.
25. Flag an account if a transfer is requested and not approved within 24 hours.
26. If an invoice total is not over $1,000, do nothing; otherwise if it is overdue, notify the account manager.
27. Report to compliance when a customer has payments from three different days in one week each over $9,000.
28. Suspend any active customer who has neither paid in 180 days nor has a credit score of at least 650.
29. When a login fails five or more times and then a password reset is requested and then optionally a logout, and then a transfer is requested, all within thirty minutes, flag the account.
30. Customers who are high-risk and delinquent and not key accounts should be escalated to legal.
