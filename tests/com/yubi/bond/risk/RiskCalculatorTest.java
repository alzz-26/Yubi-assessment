package com.yubi.bond.risk;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import com.yubi.bond.pricing.BondPricer;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests duration and convexity: closed-form zero-coupon values, the convexity correction, and bond rules of thumb.
 */
class RiskCalculatorTest {
    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }
    private static final LocalDate S = d(2026, 6, 1);
    private static Bond bond(double coupon, int years) {
        return new Bond("R", 100, coupon, 2, d(2025,1,15), d(2025 + years, 1, 15), DayCountConvention.ACT_365F);
    }

    @Test void zeroCouponMatchesClosedForm() {
        // P = 100 / (1+y)^10  →  Macaulay = 10, D_mod = 10/(1+y), C = 10·11/(1+y)²
        Bond z = new Bond("Z", 100, 0.0, 1, d(2025,1,1), d(2035,1,1), DayCountConvention.ACT_365F);
        double y = 0.07;
        RiskMetrics r = RiskCalculator.compute(z, d(2025,1,1), y);
        assertEquals(10.0, r.macaulayDuration(), 1e-5);
        assertEquals(10 / (1 + y), r.modifiedDuration(), 1e-5);
        assertEquals(110 / Math.pow(1 + y, 2), r.convexity(), 1e-3);
    }

    @Test void durationPlusConvexityPredictsLargeMoveBetterThanDurationAlone() {
        Bond b = bond(0.08, 10);
        double y = 0.08, dy = 0.02;                          // a big 200 bp shock
        RiskMetrics r = RiskCalculator.compute(b, S, y);
        double p0 = BondPricer.price(b, S, y).dirtyPrice();
        double actual = BondPricer.price(b, S, y + dy).dirtyPrice() / p0 - 1;
        double durOnly = -r.modifiedDuration() * dy;
        double withConvexity = durOnly + 0.5 * r.convexity() * dy * dy;
        assertTrue(Math.abs(actual - withConvexity) < Math.abs(actual - durOnly));
    }

    @Test void bondRulesOfThumb() {
        double y = 0.08;
        RiskMetrics short5 = RiskCalculator.compute(bond(0.08, 5), S, y);
        RiskMetrics long20 = RiskCalculator.compute(bond(0.08, 20), S, y);
        RiskMetrics highCpn = RiskCalculator.compute(bond(0.12, 10), S, y);
        RiskMetrics lowCpn  = RiskCalculator.compute(bond(0.02, 10), S, y);

        assertTrue(long20.modifiedDuration() > short5.modifiedDuration(), "longer maturity → more duration");
        assertTrue(lowCpn.modifiedDuration() > highCpn.modifiedDuration(), "lower coupon → more duration");
        assertTrue(short5.convexity() > 0 && short5.dv01() > 0);
        double yearsLeft = (LocalDate.of(2030,1,15).toEpochDay() - S.toEpochDay()) / 365.0;
        assertTrue(short5.macaulayDuration() <= yearsLeft, "Macaulay can't exceed time to maturity");
    }
}