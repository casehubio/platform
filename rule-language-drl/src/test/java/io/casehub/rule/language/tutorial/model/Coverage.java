package io.casehub.rule.language.tutorial.model;

import java.math.BigDecimal;

public class Coverage {
    private final CoverageType type;
    private final BigDecimal limit;
    private final BigDecimal deductible;

    public Coverage(CoverageType type, BigDecimal limit, BigDecimal deductible) {
        this.type = type;
        this.limit = limit;
        this.deductible = deductible;
    }

    public CoverageType getType() { return type; }
    public BigDecimal getLimit() { return limit; }
    public BigDecimal getDeductible() { return deductible; }
}
