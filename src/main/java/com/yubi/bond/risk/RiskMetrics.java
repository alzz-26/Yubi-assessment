package com.yubi.bond.risk;

/**
 * Output of RiskCalculator: how sensitive the price is to the yield.
 * macaulayDuration = average time (years) until the money comes back;
 * modifiedDuration = % price change per unit change in yield;
 * convexity = curvature of the price-yield curve;
 * dv01 = money change for a 1 basis point (0.01%) yield move.
 */
public record RiskMetrics(double macaulayDuration, double modifiedDuration, double convexity, double dv01) {
}
