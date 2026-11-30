package io.casehub.rule.language;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.PropertyDescriptor;
import io.casehub.rule.language.api.RelationDescriptor;
import io.casehub.rule.language.api.TypeDescriptor;
import io.casehub.rule.language.api.tree.AggregateKind;
import io.casehub.rule.language.api.tree.Filter;
import io.casehub.rule.language.api.tree.Order;
import io.casehub.rule.language.api.tree.Thing;
import io.casehub.rule.language.api.tree.Value;
import io.casehub.rule.language.api.tree.Window;

/**
 * The result of resolving one slot's text against the lexicon and the data model.
 * <p>
 * A slot can resolve to different kinds depending on the clause shape:
 * a property of a thing, a navigation path, a literal value, a state word,
 * a count, or a thing introduction/reference.
 */
public sealed interface ResolvedPhrase {

    /** A property of a thing: "the invoice total", "the customer's credit score". */
    record PropAccess(Thing thing, PropertyDescriptor property) implements ResolvedPhrase {}

    /** A literal value: "$10,000", "90 days", "\"Acme\"". */
    record LiteralValue(Value.Literal literal) implements ResolvedPhrase {}

    /** A state/enum word: "overdue", "paid", "suspended". */
    record StateWord(String word, PropertyDescriptor property) implements ResolvedPhrase {}

    /** A thing introduction: "a customer", "an overdue invoice". */
    record ThingIntro(TypeDescriptor type, String stateWord, RelationDescriptor relation) implements ResolvedPhrase {}

    /** A thing reference: "the invoice", "the customer". */
    record ThingRef(TypeDescriptor type, Thing thing) implements ResolvedPhrase {}

    /** A count with things: "3 overdue invoices". */
    record CountThings(int count, TypeDescriptor type, String stateWord, RelationDescriptor relation) implements ResolvedPhrase {}

    /** A duration value: "90 days", "7 hours". */
    record DurationValue(java.time.Duration duration, String text) implements ResolvedPhrase {}

    /** A date property access. */
    record DateAccess(Thing thing, PropertyDescriptor property) implements ResolvedPhrase {}

    /** An aggregate: "the number of overdue invoices of the customer". */
    record AggregateAccess(AggregateKind kind, Thing owner, RelationDescriptor relation,
                           MemberId property, Filter filter, Window window) implements ResolvedPhrase {}
}
