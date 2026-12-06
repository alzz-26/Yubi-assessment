package com.yubi.bond.risk;

import com.yubi.bond.Bond;
import com.yubi.bond.pricing.BondPricer;
import java.time.LocalDate;

public final class RiskCalculator {
    private static final double BUMP = 1e-4;   // 1 basis point: balances truncation vs rounding error

    private RiskCalculator() {}

    public static RiskMetrics compute(Bond bond, LocalDate settlement, double yield) {
        double p0 = dirty(bond, settlement, yield);
        double pUp = dirty(bond, settlement, yield + BUMP);
        double pDown = dirty(bond, settlement, yield - BUMP);

        double modified = (pDown - pUp) / (2 * BUMP * p0);
        double convexity = (pUp + pDown - 2 * p0) / (BUMP * BUMP * p0);
        double macaulay = modified * (1 + yield / bond.frequency());
        double dv01 = modified * p0 * 0.0001;
        return new RiskMetrics(macaulay, modified, convexity, dv01);
    }

    private static double dirty(Bond b, LocalDate s, double y) {
        return BondPricer.price(b, s, y).dirtyPrice();
    }
}