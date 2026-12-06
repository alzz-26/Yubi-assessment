package com.yubi.bond.pricing;

import com.yubi.bond.Bond;
import java.time.LocalDate;

/**
 * Finds the yield (YTM) that reproduces a given clean price.
 * Newton-Raphson first (fast); bisection as the fallback (always converges, because price falls
 * strictly as yield rises). Uses BondPricer; called by Main and Benchmark.
 */
public final class YieldSolver {
    private static final double PRICE_TOL = 1e-10;   // stop when the price is this close; far below a 0.0001 tick
    private static final int MAX_NEWTON = 50;
    private static final int MAX_BISECT = 300;
    private static final double H = 1e-6;            // yield nudge used to measure the slope

    // Static helpers only; never instantiated
    private YieldSolver() {}

    // Returns the annual yield at which the bond's clean price equals `cleanPrice`
    public static double solveYield(Bond bond, LocalDate settlement, double cleanPrice) {
        if (!Double.isFinite(cleanPrice) || cleanPrice <= 0)
            throw new IllegalArgumentException("Price must be a finite number > 0");
        double minYield = -bond.frequency() * 0.99;   // lowest yield allowed: keeps 1 + y/f > 0

        // 1. Newton-Raphson: follow the slope to the root
        // g = price error at y; slope = central-difference estimate of d(price)/d(yield)
        double y = bond.couponRate();                 // first guess: near par, yield ≈ coupon
        for (int i = 0; i < MAX_NEWTON; i++) {
            double g = clean(bond, settlement, y) - cleanPrice;
            if (Math.abs(g) < PRICE_TOL) return y;
            double slope = (clean(bond, settlement, y + H) - clean(bond, settlement, y - H)) / (2 * H);
            double next = y - g / slope;
            if (!Double.isFinite(next) || next <= minYield + H) break;   // overshot: switch to bisection
            y = next;
        }

        // 2. Bisection: halve [lo, hi] until the price matches
        double lo = minYield, hi = 100.0;             // from -99% x f up to 10,000%
        if (clean(bond, settlement, lo) < cleanPrice || clean(bond, settlement, hi) > cleanPrice)
            throw new IllegalArgumentException("Price outside solvable range: " + cleanPrice);
        for (int i = 0; i < MAX_BISECT; i++) {
            double mid = (lo + hi) / 2;
            double g = clean(bond, settlement, mid) - cleanPrice;
            if (Math.abs(g) < PRICE_TOL || hi - lo < 1e-15) return mid;
            if (g > 0) lo = mid;                     // price too high -> yield too low -> search right
            else hi = mid;
        }
        return (lo + hi) / 2;
    }

    // Returns the clean price at yield y
    private static double clean(Bond b, LocalDate s, double y) {
        return BondPricer.price(b, s, y).cleanPrice();
    }
}
