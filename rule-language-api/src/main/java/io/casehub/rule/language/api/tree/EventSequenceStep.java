package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.TypeId;
import java.time.Duration;
import java.util.List;

public sealed interface EventSequenceStep {

    /** A single event occurrence. binding is null when the clause has no letter label. */
    record EventStep(TypeId eventType, BindingId binding) implements EventSequenceStep {}

    record Circuit(GroupKind kind, List<EventSequenceStep> members) implements EventSequenceStep {
        public Circuit { members = List.copyOf(members); }
    }

    record Nested(EventSequence inner) implements EventSequenceStep {}

    record Repetition(RepeatSpec repeat, TypeId eventType) implements EventSequenceStep {}

    record AbsenceTimeout(TypeId eventType, Duration window) implements EventSequenceStep {}
}
