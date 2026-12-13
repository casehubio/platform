package io.casehub.rule.language;

import io.casehub.rule.language.StructuralTree.SequenceStep;
import io.casehub.rule.language.StructuralTree.StructuralItem;
import io.casehub.rule.language.api.MemberId;
import io.casehub.rule.language.api.ModelDescriptor;
import io.casehub.rule.language.api.TypeId;
import io.casehub.rule.language.api.tree.EventSequence;
import io.casehub.rule.language.api.tree.EventSequenceStep;
import io.casehub.rule.language.api.tree.GroupKind;
import io.casehub.rule.language.api.tree.RepeatSpec;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class SequenceParser {

    private static final Pattern DURATION_PATTERN = Pattern.compile(
            "(\\d+)\\s+(second|minute|hour|day|week|month|year)s?");

    private SequenceParser() {}

    public static EventSequence parse(StructuralItem.Sequence structural,
                                      ModelDescriptor model,
                                      List<RuleDiagnostic> diagnosticsOut) {
        var steps = new ArrayList<EventSequenceStep>();
        for (var step : structural.steps()) {
            var resolved = resolveStep(step, model, diagnosticsOut);
            if (resolved != null) {steps.add(resolved);}
        }

        Duration within = parseDuration(structural.within());

        TypeId noEventBetween = null;
        if (structural.noEventBetween() != null) {
            noEventBetween = resolveEventByWord(structural.noEventBetween(), model);
            if (noEventBetween == null) {
                diagnosticsOut.add(new RuleDiagnostic(RuleDiagnosticReason.CLAUSE_REJECTED, 0,
                                                      "Unknown event type for 'with no ... in between': '"
                                                      + structural.noEventBetween() + "'"));
            }
        }

        // "_" is a sentinel namespace: correlation member has no specific owner type at this stage
        MemberId correlation = structural.forTheSame() != null
                               ? new MemberId(new TypeId(model.name(), "_"), structural.forTheSame())
                               : null;

        return new EventSequence(steps, within, noEventBetween, correlation);
    }

    private static EventSequenceStep resolveStep(SequenceStep step, ModelDescriptor model,
                                                 List<RuleDiagnostic> diags) {
        return switch (step) {
            case SequenceStep.EventLine line -> {
                var typeId = resolveEventClause(line.text(), model);
                if (typeId == null) {
                    diags.add(new RuleDiagnostic(RuleDiagnosticReason.CLAUSE_REJECTED,
                                                 line.lineNumber(), "Unknown event clause: '" + line.text() + "'"));
                    yield null;
                }
                yield new EventSequenceStep.EventStep(typeId, null);
            }
            case SequenceStep.Repetition rep -> {
                var typeId = resolveEventClause(rep.eventText(), model);
                if (typeId == null) {
                    diags.add(new RuleDiagnostic(RuleDiagnosticReason.CLAUSE_REJECTED,
                                                 rep.lineNumber(), "Unknown event clause in repetition: '" + rep.eventText() + "'"));
                    yield null;
                }
                yield new EventSequenceStep.Repetition(parseRepeatSpec(rep.repeatSpec()), typeId);
            }
            case SequenceStep.AbsenceTimeout abs -> {
                var typeId = resolveEventByWord(abs.eventName(), model);
                if (typeId == null) {
                    diags.add(new RuleDiagnostic(RuleDiagnosticReason.CLAUSE_REJECTED,
                                                 abs.lineNumber(), "Unknown event type in absence timeout: '" + abs.eventName() + "'"));
                    yield null;
                }
                yield new EventSequenceStep.AbsenceTimeout(typeId, parseDuration(abs.duration()));
            }
            case SequenceStep.EventGroup group -> {
                var members = new ArrayList<EventSequenceStep>();
                for (var m : group.members()) {
                    var r = resolveStep(m, model, diags);
                    if (r != null) {members.add(r);}
                }
                yield new EventSequenceStep.Circuit(resolveGroupKind(group.keyword()), members);
            }
            case SequenceStep.NestedSequence nested -> {
                var inner = new StructuralItem.Sequence(nested.steps(), nested.within(),
                                                        nested.noEventBetween(), nested.forTheSame(), 0);
                yield new EventSequenceStep.Nested(parse(inner, model, diags));
            }
        };
    }

    private static TypeId resolveEventClause(String clauseText, ModelDescriptor model) {
        String normalized = clauseText.trim().toLowerCase();
        for (var type : model.allTypes()) {
            if (!type.isEvent()) continue;
            for (var clause : type.eventClauses()) {
                if (clause.trim().equalsIgnoreCase(normalized)) {
                    return new TypeId(model.name(), type.name());
                }
            }
        }
        return null;
    }

    private static TypeId resolveEventByWord(String word, ModelDescriptor model) {
        for (var type : model.allTypes()) {
            if (!type.isEvent()) continue;
            if (type.word().equalsIgnoreCase(word) || type.pluralWord().equalsIgnoreCase(word)) {
                return new TypeId(model.name(), type.name());
            }
        }
        return null;
    }

    static Duration parseDuration(String text) {
        if (text == null) return null;
        var m = DURATION_PATTERN.matcher(text.trim());
        if (!m.find()) return null;
        long amount = Long.parseLong(m.group(1));
        return switch (m.group(2).toLowerCase()) {
            case "second" -> Duration.ofSeconds(amount);
            case "minute" -> Duration.ofMinutes(amount);
            case "hour" -> Duration.ofHours(amount);
            case "day" -> Duration.ofDays(amount);
            case "week" -> Duration.ofDays(amount * 7);
            case "month" -> Duration.ofDays(amount * 30);
            case "year" -> Duration.ofDays(amount * 365);
            default -> null;
        };
    }

    private static RepeatSpec parseRepeatSpec(String spec) {
        if (spec.equalsIgnoreCase("optionally")) return RepeatSpec.Optional.INSTANCE;
        if (spec.matches("\\d+ or more")) return new RepeatSpec.AtLeast(Integer.parseInt(spec.split(" ")[0]));
        if (spec.matches("\\d+ to \\d+")) {
            var parts = spec.split(" to ");
            return new RepeatSpec.Range(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        if (spec.startsWith("exactly ")) return new RepeatSpec.Exactly(Integer.parseInt(spec.substring(8).trim()));
        return new RepeatSpec.AtLeast(1);
    }

    private static GroupKind resolveGroupKind(String keyword) {
        return switch (keyword) {
            case "all of" -> GroupKind.All.INSTANCE;
            case "any of" -> GroupKind.Any.INSTANCE;
            case "none of" -> GroupKind.None.INSTANCE;
            case "exactly one of" -> GroupKind.ExactlyOne.INSTANCE;
            default -> GroupKind.All.INSTANCE;
        };
    }
}
