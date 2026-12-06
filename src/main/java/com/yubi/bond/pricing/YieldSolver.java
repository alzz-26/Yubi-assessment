package com.yubi.bond.pricing;

import com.yubi.bond.Bond;
import java.time.LocalDate;

public final class YieldSolver {
    private static final double PRICE_TOL = 1e-10;   // far below the smallest quoted tick (0.0001)
    private static final int MAX_NEWTON = 50;
    private static final int MAX_BISECT = 300;
    private static final double H = 1e-6;            // nudge for the slope

    private YieldSolver() {}

    public static double solveYield(Bond bond, LocalDate settlement, double cleanPrice) {
        if (!Double.isFinite(cleanPrice) || cleanPrice <= 0)
            throw new IllegalArgumentException("Price must be a finite number > 0");
        double minYield = -bond.frequency() * 0.99;   // keeps 1 + y/f > 0

        // 1. Newton-Raphson (fast path)
        double y = bond.couponRate();                 // a good first guess: near par, yield ≈ coupon
        for (int i = 0; i < MAX_NEWTON; i++) {
            double g = clean(bond, settlement, y) - cleanPrice;
            if (Math.abs(g) < PRICE_TOL) return y;
            double slope = (clean(bond, settlement, y + H) - clean(bond, settlement, y - H)) / (2 * H);
            double next = y - g / slope;
            if (!Double.isFinite(next) || next <= minYield + H) break;   // overshot → give up on Newton
            y = next;
        }

        // 2. Bisection (safe path)
        double lo = minYield, hi = 100.0;             // -99%·f … 10,000%
        if (clean(bond, settlement, lo) < cleanPrice || clean(bond, settlement, hi) > cleanPrice)
            throw new IllegalArgumentException("Price outside solvable range: " + cleanPrice);
        for (int i = 0; i < MAX_BISECT; i++) {
            double mid = (lo + hi) / 2;
            double g = clean(bond, settlement, mid) - cleanPrice;
            if (Math.abs(g) < PRICE_TOL || hi - lo < 1e-15) return mid;
            if (g > 0) lo = mid;                     // price too high → yield too low → move which bound?
            else hi = mid;
        }
        return (lo + hi) / 2;
    }

    private static double clean(Bond b, LocalDate s, double y) {
        return BondPricer.price(b, s, y).cleanPrice();
    }
}