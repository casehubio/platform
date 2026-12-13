package io.casehub.rule.language.boundary;

public final class BoundaryRenderer {

    public String render(BoundaryExampleSet examples) {
        var sb = new StringBuilder();
        sb.append(examples.typicalCase().description()).append("\n");
        for (var row : examples.rows()) {
            sb.append("  [").append(row.conditionLabel()).append("]  ")
              .append(row.nonFiringText()).append("  |  ")
              .append(row.firingText()).append("\n");
        }
        for (var other : examples.otherCases()) {
            sb.append(other.description()).append("\n");
        }
        if (!examples.lints().isEmpty()) {
            sb.append("\nLints:\n");
            for (var lint : examples.lints()) {
                sb.append("  ").append(lint.kind()).append(": ").append(lint.detail()).append("\n");
            }
        }
        return sb.toString();
    }
}
