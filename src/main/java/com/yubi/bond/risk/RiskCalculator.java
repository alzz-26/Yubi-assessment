package com.yubi.bond.risk;

import com.yubi.bond.Bond;
import com.yubi.bond.pricing.BondPricer;
import java.time.LocalDate;

/**
 * Computes duration, convexity and DV01 by "bump and reprice": price the bond at the yield
 * and 1 bp either side, then use finite differences. Uses BondPricer; called by Main and Benchmark.
 */
public final class RiskCalculator {
    // 1 basis point. Smaller bumps make convexity noisy: rounding error grows as 1 / BUMP^2
    private static final double BUMP = 1e-4;

    // Static helpers only; never instantiated
    private RiskCalculator() {}

    // Returns the risk metrics at `yield`, measured on the dirty price
    // (accrued interest doesn't depend on yield, so it would only distort the percentages)
    public static RiskMetrics compute(Bond bond, LocalDate settlement, double yield) {
        double p0 = dirty(bond, settlement, yield);
        double pUp = dirty(bond, settlement, yield + BUMP);      // yield up -> price down
        double pDown = dirty(bond, settlement, yield - BUMP);

        double modified = (pDown - pUp) / (2 * BUMP * p0);
        double convexity = (pUp + pDown - 2 * p0) / (BUMP * BUMP * p0);
        double macaulay = modified * (1 + yield / bond.frequency());
        double dv01 = modified * p0 * 0.0001;
        return new RiskMetrics(macaulay, modified, convexity, dv01);
    }

    // Returns the dirty price at yield y
    private static double dirty(Bond b, LocalDate s, double y) {
        return BondPricer.price(b, s, y).dirtyPrice();
    }
}
