package com.yubi.bond.risk;

public record RiskMetrics(double macaulayDuration, double modifiedDuration, double convexity, double dv01) {
}
