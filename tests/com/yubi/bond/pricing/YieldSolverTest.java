package com.yubi.bond.pricing;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the yield solver: price -> yield -> price round trips, par bonds, a closed-form zero coupon, bad prices.
 */
class YieldSolverTest {
    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }
    private static final Bond SEMI = new Bond("S", 100, 0.075, 2, d(2025,3,10), d(2035,3,10), DayCountConvention.THIRTY_360_US);
    private static final LocalDate MID = d(2027,5,20);   // mid-period: accrued and fractional w are both in play

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 0.0, 0.03, 0.075, 0.12, 0.25, 0.60})
    void roundTripYieldToPriceToYield(double y) {           // the core invariant
        double p = BondPricer.price(SEMI, MID, y).cleanPrice();
        double solved = YieldSolver.solveYield(SEMI, MID, p);
        assertEquals(y, solved, 1e-8);
        assertEquals(p, BondPricer.price(SEMI, MID, solved).cleanPrice(), 1e-8);
    }

    @Test void parBondYieldEqualsCoupon() {
        Bond b = new Bond("P", 100, 0.08, 1, d(2025,1,15), d(2028,1,15), DayCountConvention.ACT_365F);
        assertEquals(0.08, YieldSolver.solveYield(b, d(2026,1,15), 100.0), 1e-10);
    }

    @Test void deepDiscountZeroCouponMatchesClosedForm() {
        // 30y zero coupon priced at 5: 100 / (1+y)^30 = 5  →  y = 20^(1/30) − 1
        Bond z = new Bond("Z", 100, 0.0, 1, d(2025,1,1), d(2055,1,1), DayCountConvention.ACT_365F);
        assertEquals(Math.pow(20, 1.0 / 30) - 1, YieldSolver.solveYield(z, d(2025,1,1), 5.0), 1e-9);
    }

    @Test void rejectsInvalidPrices() {
        assertThrows(IllegalArgumentException.class, () -> YieldSolver.solveYield(SEMI, MID, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> YieldSolver.solveYield(SEMI, MID, 0));
        assertThrows(IllegalArgumentException.class, () -> YieldSolver.solveYield(SEMI, MID, -5));
    }
}