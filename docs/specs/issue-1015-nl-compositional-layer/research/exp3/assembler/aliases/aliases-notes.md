# Alias lexicon notes

## Method

Went through every type, property, value and relation of each model, writing only phrases that name exactly that member in that model. Under the revised rule (concept.md, Alias file), a phrase that fits several members gets one line per member, and every member it can mean is listed: a missing target is the dangerous case. The thing a phrase is said of then picks the target. A phrase was still dropped if (a) its candidates sit on one type and nothing in a statement can tell them apart, or (b) it contains a critical word and its kind does not carry that logic. Events and actions are not aliased, because there is no kind for them. Yes/no properties use `property Type.prop` for the positive word and `notvalue Type.prop=yes` for the negative word.

Target choice in multi-target lines:
- A target is included only where the phrase is idiomatic for that member. For example, "cheaper than" covers Ticket.price, Item.price and Order.total, but not Item.cost, because "cheaper" refers to selling price.
- A member where the phrase would be ambiguous within its own type is excluded entirely. For example, "costs" and "worth" have no Item target, because an item has both a price and a cost, so statements about items using them are rejected.
- Place and time readings on one Flight ("departs at", "arrives at", "lands at") are both listed. The operand (an airport, or a time) type-checks only one of them.

## Deliberate omissions

- **travel: "mileage"**: this could mean the odometer or the service mileage of the same Car.
- **travel: "returned to", "dropped off at", "left at"**: these could mean the return branch or the drop-off branch of the same Rental. Also, "returned" is a value word and "dropped" is close to the critical word "drops".
- **travel: "costs", "worth", "valued at" for Item**: these could mean the item's price or its cost (see above).
- **travel: amount phrases ("worth", "is worth") for events**: event attributes such as purchase, return or withdrawal amount have no alias target format. Statements like "a purchase worth 100" therefore find no candidate and are rejected.
- **travel: "purchase" for Order**: this collides with the purchase event, which would make every purchase-event statement ambiguous.
- **travel: "arrives in", "flies on"**: "arrives in" could take a duration ("in 2 hours"). "flies on" could take a date, and Flight has no date property for it.
- **people: "white hair", "dark", "silver"**: aliasing these would change the meaning of the model's own colour words.
- **billing: "paid by", "paid on", "last paid", "most recent payment"**: these swallow the value word "paid" in "an invoice paid by ..." or contain critical words.
- **billing: "pending" synonyms ("awaiting payment", "due")**: "awaiting payment" contains the type word Payment, and "due" collides with due date and overdue.
- **billing: "payer"**: this would be both a type and a relation word.
- **travel: "number", "balance", "price", "country"**: these are already model words on each type that has them, so they need no alias.
