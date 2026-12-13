package io.casehub.rule.language.drl;

public final class DrlEmitter {

    private DrlEmitter() {}

    public static String emit(DrlPlan plan) {
        var sb = new StringBuilder();

        sb.append("package ").append(plan.packageName()).append(";\n\n");

        sb.append("rule \"").append(plan.ruleName()).append("\"\n");
        sb.append("when\n");

        for (var pattern : plan.patterns()) {
            if (pattern.existential()) {
                sb.append("    exists( ");
                sb.append(pattern.javaType()).append("( ");
                sb.append(String.join(", ", pattern.constraints()));
                sb.append(" ) )\n");
            } else {
                sb.append("    ").append(pattern.bindingVar()).append(" : ");
                sb.append(pattern.javaType()).append("(");
                if (!pattern.constraints().isEmpty()) {
                    sb.append(" ").append(String.join(", ", pattern.constraints())).append(" ");
                }
                sb.append(")\n");
            }
        }

        for (var rawLine : plan.sequencePatterns()) {
            sb.append(rawLine).append("\n");
        }

        for (var acc : plan.accumulates()) {
            sb.append("    accumulate(\n");
            sb.append("        ").append(acc.sourceType()).append("( ");
            if (acc.propertyBinding() != null) {
                sb.append(acc.propertyBinding());
                if (!acc.sourceConstraints().isEmpty()) {
                    sb.append(", ");
                }
            }
            if (!acc.sourceConstraints().isEmpty()) {
                sb.append(String.join(", ", acc.sourceConstraints()));
            }
            sb.append(" ) from ").append(acc.fromExpression()).append(",\n");
            sb.append("        ").append(acc.resultVar()).append(" : ");
            sb.append(acc.function()).append("( ").append(acc.functionArg()).append(" );\n");
            sb.append("        ").append(acc.resultVar()).append(" ");
            sb.append(acc.constraintOp()).append(" ").append(acc.constraintValue()).append("\n");
            sb.append("    )\n");
        }

        sb.append("then\n");
        for (var consequence : plan.consequences()) {
            sb.append("    ").append(consequence).append("\n");
        }
        sb.append("end\n");

        return sb.toString();
    }
}
