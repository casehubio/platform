package io.casehub.rule.language;

import io.casehub.rule.language.StructuralTree.*;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OutlineParser {

    private static final Pattern RULE_HEADER = Pattern.compile("^Rule:\\s*(.+)$");
    private static final Pattern DEFINITION_HEADER = Pattern.compile(
            "^Definition:\\s+an?\\s+(\\S+)\\s+is\\s+(\\S+)\\s+if\\s+(.+):$");
    private static final Pattern WHEN_ALL = Pattern.compile(
            "^When all of the following hold:$");
    private static final Pattern WHEN_ANY = Pattern.compile(
            "^When any of the following hold:$");
    private static final Pattern GROUP_KEYWORD = Pattern.compile(
            "^(all of|any of|none of|exactly one of|at least \\d+ of):$");
    private static final Pattern THEN = Pattern.compile("^then:$");
    private static final Pattern ITEM_LINE = Pattern.compile("^-\\s+(.+)$");

    private OutlineParser() {}

    public static StructuralParseResult parseStructure(String text) {
        var diagnostics = new ArrayList<RuleDiagnostic>();
        var rawLines = text.split("\n", -1);

        for (int i = 0; i < rawLines.length; i++) {
            if (rawLines[i].contains("\t")) {
                diagnostics.add(new RuleDiagnostic(
                        RuleDiagnosticReason.TAB_CHARACTER, i + 1,
                        "Tab characters are not allowed; use spaces"));
            }
        }

        var lines = new ArrayList<ParsedLine>();
        for (int i = 0; i < rawLines.length; i++) {
            String raw = rawLines[i];
            String trimmed = raw.stripLeading();
            if (trimmed.isEmpty()) continue;
            int indent = raw.length() - trimmed.length();
            lines.add(new ParsedLine(trimmed, indent, i + 1));
        }

        if (lines.isEmpty()) {
            diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.MISSING_WHEN, 0, "Empty input"));
            return new StructuralParseResult(null, diagnostics);
        }

        var first = lines.get(0);
        Matcher ruleMatcher = RULE_HEADER.matcher(first.text);
        Matcher defMatcher = DEFINITION_HEADER.matcher(first.text);

        if (ruleMatcher.matches()) {
            return parseRule(ruleMatcher.group(1).trim(), lines, 1, diagnostics);
        } else if (defMatcher.matches()) {
            return parseDefinition(defMatcher, lines, 1, diagnostics);
        } else {
            diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.UNKNOWN_KEYWORD,
                    first.lineNumber, "Expected 'Rule:' or 'Definition:'"));
            return new StructuralParseResult(null, diagnostics);
        }
    }

    private static StructuralParseResult parseRule(String name, List<ParsedLine> lines,
                                                    int start, List<RuleDiagnostic> diagnostics) {
        int pos = start;
        StructuralGroup whenGroup = null;
        List<String> thenLines = new ArrayList<>();

        if (pos < lines.size()) {
            var line = lines.get(pos);
            if (WHEN_ALL.matcher(line.text).matches()) {
                pos++;
                var result = parseGroupItems(lines, pos, line.indent, diagnostics);
                whenGroup = new StructuralGroup("all of", result.items);
                pos = result.nextPos;
            } else if (WHEN_ANY.matcher(line.text).matches()) {
                pos++;
                var result = parseGroupItems(lines, pos, line.indent, diagnostics);
                whenGroup = new StructuralGroup("any of", result.items);
                pos = result.nextPos;
            } else {
                diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.MISSING_WHEN,
                        line.lineNumber, "Expected 'When all/any of the following hold:'"));
            }
        } else {
            diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.MISSING_WHEN,
                    0, "Rule has no When clause"));
        }

        boolean foundThen = false;
        while (pos < lines.size()) {
            var line = lines.get(pos);
            if (THEN.matcher(line.text).matches()) {
                foundThen = true;
                pos++;
                break;
            }
            pos++;
        }

        if (!foundThen) {
            diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.MISSING_THEN,
                    0, "Rule has no 'then:' section"));
        }

        while (pos < lines.size()) {
            var line = lines.get(pos);
            Matcher itemMatcher = ITEM_LINE.matcher(line.text);
            if (itemMatcher.matches()) {
                thenLines.add(itemMatcher.group(1));
            }
            pos++;
        }

        return new StructuralParseResult(
                new StructuralTree.Rule(name, whenGroup, List.copyOf(thenLines)),
                diagnostics);
    }

    private static StructuralParseResult parseDefinition(Matcher defMatcher,
                                                          List<ParsedLine> lines, int start,
                                                          List<RuleDiagnostic> diagnostics) {
        String typeName = defMatcher.group(1).trim();
        String adjective = defMatcher.group(2).trim();
        String groupKeyword = defMatcher.group(3).trim();

        int pos = start;
        var result = parseGroupItems(lines, pos, 0, diagnostics);
        var group = new StructuralGroup(groupKeyword, result.items);

        return new StructuralParseResult(
                new StructuralTree.Definition(adjective + "-" + typeName, adjective, typeName, group),
                diagnostics);
    }

    private static GroupParseResult parseGroupItems(List<ParsedLine> lines, int start,
                                                     int parentIndent,
                                                     List<RuleDiagnostic> diagnostics) {
        var items = new ArrayList<StructuralItem>();
        int pos = start;
        int itemIndent = -1;

        while (pos < lines.size()) {
            var line = lines.get(pos);

            if (THEN.matcher(line.text).matches()) {
                break;
            }

            Matcher itemMatcher = ITEM_LINE.matcher(line.text);
            if (!itemMatcher.matches()) {
                pos++;
                continue;
            }

            if (itemIndent < 0) {
                itemIndent = line.indent;
            }

            if (line.indent < itemIndent) {
                break;
            }

            if (line.indent > itemIndent) {
                break;
            }

            String content = itemMatcher.group(1);
            Matcher groupMatcher = GROUP_KEYWORD.matcher(content);

            if (groupMatcher.matches()) {
                String keyword = groupMatcher.group(1);
                pos++;
                var subResult = parseGroupItems(lines, pos, line.indent, diagnostics);
                if (subResult.items.isEmpty()) {
                    diagnostics.add(new RuleDiagnostic(RuleDiagnosticReason.EMPTY_GROUP,
                            line.lineNumber, "Group '" + keyword + "' has no items"));
                }
                items.add(new StructuralItem.Group(
                        new StructuralGroup(keyword, subResult.items)));
                pos = subResult.nextPos;
            } else {
                items.add(new StructuralItem.Line(content, line.lineNumber));
                pos++;
            }
        }

        return new GroupParseResult(items, pos);
    }

    private record ParsedLine(String text, int indent, int lineNumber) {}
    private record GroupParseResult(List<StructuralItem> items, int nextPos) {}
}
