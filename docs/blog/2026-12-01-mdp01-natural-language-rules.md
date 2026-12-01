---
layout: post
title: "Rules in Plain English: Building an Adaptive NLP Layer That Actually Checks What You Write"
date: 2026-12-01
entry_type: note
subtype: diary
projects: [casehubio/platform]
tags: [rule-language, nlp, drools, authoring, drl]
series: issue-1015-nl-compositional-layer
---

# Rules in Plain English: Building an Adaptive NLP Layer That Actually Checks What You Write

Business rules written as code are opaque to the people who own the business logic. A domain expert staring at a DRL file or a Java condition tree has no way to verify that what they asked for is what the rule actually does. The usual answer is a template system — fill-in-the-blank forms that constrain the author to a fixed set of patterns. Templates work until they don't. The moment someone needs a pattern the template designer didn't anticipate, they're back to asking a developer.

I wanted something different. A system where domain experts write rules in structured English, the machine verifies them against the data model, and the vocabulary grows as the model evolves. Not templates. Real NLP — tokenisation, shape matching, phrase resolution, type checking, tree normalisation. If the sentence is unambiguous and type-correct, it's accepted. If it's ambiguous or references something that doesn't exist in the model, it's rejected with a diagnostic.

## One Structure, Many Variations

The simplest way to see why this isn't a template system is to look at comparisons. One underlying structure — compare a property against a value — produces six natural-language variations:

```
the invoice total is over $10,000
the invoice total is under $1,000
the invoice total is at least $5,000
the invoice total is at most $500
the customer credit score is over 700
the invoice total is between $1,000 and $5,000
```

Each of these resolves to the same tree type (`Clause.Compare`) with different operators. The checker doesn't match the text against six templates — it matches against a shape pattern with named slots (`${property} is over ${value}`), resolves each slot against the data model, type-checks the result, and normalises the tree so that equivalent forms compare as equal. "Is over" and "is more than" normalise to the same operator. "Over 500" and "at least 501" normalise to the same tree for whole numbers.

The model drives what's accepted. Write `the invoice total is over $10,000` and the checker knows `total` is a money property on `Invoice`, `$10,000` is a currency literal, and the comparison is valid. Write `the invoice name is over $10,000` and it's rejected — `name` is a text property, and text can't be compared with "over".

## Ten Structures, Full Coverage

Comparisons are one structure. The system has ten, each covering a different kind of business rule clause:

| Structure | Example | What it checks |
|-----------|---------|---------------|
| Comparison | `the invoice total is over $10,000` | Property vs value with operator |
| Range | `the invoice total is between $1,000 and $5,000` | Inclusive range check |
| State | `the invoice is overdue` | Enum property matches a known value |
| Possession | `the customer has an overdue invoice` | Related entity exists with a filter |
| Negated possession | `the customer has no pending invoices` | No related entity matches |
| Counted possession | `the customer has at least 3 overdue invoices` | Count of related entities |
| Windowed possession | `the customer has had no payment in 90 days` | Existence within a time window |
| Date (against now) | `the invoice due date is more than 30 days ago` | Date property vs current time |
| Date (relative) | `the invoice due date is within 7 days of the payment date` | Date property vs another date |
| Change detection | `the customer credit score drops below 500` | Threshold crossing on a property |

24 clauses across these ten structures, all accepted by the checker, all type-checked against the billing model (Customer, Invoice, Payment with their properties, enum values, and relations). Each structure understands negation — `the invoice is not paid`, `the customer has no overdue invoices`, `the customer is not active` — without special negation templates.

![The NLP pipeline: seven stages from text to typed tree](images/nlp-pipeline.svg)

## Multi-Line Rules

Single clauses are the building blocks. The outline parser combines them into multi-line rules with group logic:

```
Rule: escalate large or stale debts
When all of the following hold:
- a customer has an overdue invoice
- any of:
  - the invoice total is over $10,000
  - the customer has had no payment in 90 days
then:
- escalate the customer to collections
```

The structural parser handles the indentation, the group keywords (`all of`, `any of`, `none of`, `exactly one of`, `at least N of`), and the `When`/`then` sections. The scope walker then checks each condition line against the clause checker, tracks which entities have been introduced (the customer, the invoice), and builds a fully typed `RuleTree`.

The rule tree feeds into a firing analysis that determines which bindings are "for-each" (the rule fires once per matching combination) and which are "existential" (checked for existence but not iterated). Then a DRL generator compiles the tree to Drools rule text that actually runs in a KieBase.

## Adaptive: How It Learns

The vocabulary isn't static. Three mechanisms extend it over time:

**The model drives the lexicon.** Register a new entity type, property, or enum value in the data model, and the lexicon and clause shapes update automatically. Add a `Priority` enum with values `LOW`, `MEDIUM`, `HIGH` to Invoice, and "the invoice is high priority" starts working. No template to update.

**Definitions extend the vocabulary with domain concepts.** A definition teaches the system a new adjective:

```
Definition: an invoice is large if all of the following hold:
- the invoice total is over $5,000
```

After this, "a customer has a large invoice" works in rules. Definitions compose — they can reference other definitions, with cycle detection preventing circular dependencies.

**New structures register new clause shapes.** Each shape is a pattern with named slots that the phrase resolver fills from the data model. Adding a new shape (say, "occurs within N of" for event correlation) extends what the checker accepts without changing the checker itself. The shape system is a registry, not hard-coded logic.

## The Authoring Loop: LLM + Checker

The structured English is designed to work with LLM-based authoring. The schema generator produces a description of the data model, clause forms, and examples. An author model (Claude Sonnet 4.6 on Vertex AI in our experiment) reads the schema, writes a rule, and submits it to the checker.

![The authoring loop: schema + request → author → checker → accept or retry with diagnostics](images/authoring-loop.svg)

If the rule is accepted, it's done. If rejected, the diagnostics guide the next attempt. We ran this loop against 10 natural-language requests and got an **80% first-attempt acceptance rate**:

| Request | Attempts | Result |
|---------|----------|--------|
| Flag any invoice where the total exceeds $10,000 | 1 | Accepted |
| Notify when a customer has an overdue invoice | 1 | Accepted |
| Escalate if the customer credit score drops below 500 | 1 | Accepted |
| Alert when the invoice due date is more than 30 days ago | 1 | Accepted |
| Flag customers with no payment in the last 90 days | 1 | Accepted |
| Notify when an invoice total is between $5,000 and $10,000 | 1 | Accepted |
| Escalate when the customer has at least 3 overdue invoices | 5 | Rejected |
| Alert if the customer is suspended | 1 | Accepted |
| Flag invoices that are not paid | 1 | Accepted |
| Notify when the customer has no pending invoices | 5 | Rejected |

8 out of 10 on the first attempt. The two failures are instructive: the author model wrote "has at least 3 invoices where the invoice status is overdue" instead of the simpler "has at least 3 overdue invoices". The checker accepts the correct form — the existing tests prove it. The model just couldn't find it. The diagnostic said `NO_SHAPE_MATCHED` but didn't show the nearest accepted example. With example lines in the diagnostic (#1029), the retry loop should converge.

The important point: the checker is the authority. The LLM proposes, the checker disposes. No hallucinated rules get through. If the checker accepts it, it's type-correct, unambiguous, and compilable to DRL.

## From English to Drools

Accepted rules don't just sit in a tree. The DRL generator compiles them to Drools rule text:

```drl
rule "escalate large or stale debts"
when
    $b0 : Customer()
    exists( Invoice( this memberOf $b0.invoices,
                     status == InvoiceStatus.OVERDUE ) )
then
    channels["actions"].send("escalate-to-collections");
end
```

The generated DRL builds and fires in a real Drools 10.1.0 KieBase. The firing analysis determines that Customer is "for-each" (the rule fires once per customer) and Invoice is "existential" (checked for existence but not iterated). The join uses `this memberOf $b0.invoices` because the data model expresses the relationship as a collection on Customer, not a foreign key on Invoice.

## What's Next

The checker handles 10 clause structures covering comparisons, state, possession, dates, and change detection. The immediate next step is enriching diagnostics with example lines from the nearest shape match (#1029) — this should push the authoring loop convergence toward 100%.

After that: run-time statement matching for event-driven rules (#1022), boundary examples for training data (#1023), and temporal sequences with inference (#1024). Each sub-project follows the same pattern — design spec with decisions, implementation plan, TDD, and an experiment against real data before claiming it works.

The underlying principle hasn't changed from when I first designed Drools: rules should be readable by the people who own the business logic. The difference is that "readable" now means "writable" — and the machine verifies every word.
