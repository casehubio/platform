package io.casehub.rule.language.tutorial.model;

import java.util.List;

public class Policyholder {
    private final String name;
    private final int riskScore;
    private final List<Policy> policies;
    private final List<Claim> claims;
    private final List<Coverage> coverages;

    public Policyholder(String name, int riskScore,
                        List<Policy> policies, List<Claim> claims,
                        List<Coverage> coverages) {
        this.name = name;
        this.riskScore = riskScore;
        this.policies = policies;
        this.claims = claims;
        this.coverages = coverages;
    }

    public String getName() { return name; }
    public int getRiskScore() { return riskScore; }
    public List<Policy> getPolicies() { return policies; }
    public List<Claim> getClaims() { return claims; }
    public List<Coverage> getCoverages() { return coverages; }
}
