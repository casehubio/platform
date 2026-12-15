package io.casehub.rule.language.api.tree;

import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.TypeId;
import java.time.Duration;
import java.util.List;

public record EventSequence(
        List<EventSequenceStep> steps,
        Duration within,
        TypeId noEventBetween,
        MemberId correlation
) {
    public EventSequence { steps = List.copyOf(steps); }
}
