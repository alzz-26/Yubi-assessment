package com.yubi.bond.pricing;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests pricing: hand-calculated prices, par at coupon = yield, mid-period accrued interest, and price/yield invariants.
 */
class BondPricerTest {
    private static final double EPS = 1e-9;
    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }
    // The warmup bond: 3 years, 8% annual
    private static final Bond WARMUP = new Bond("W", 100, 0.08, 1, d(2025,1,15), d(2028,1,15), DayCountConvention.ACT_365F);

    @Test void matchesHandCalculationOnCouponDate() {
        double at10 = 8 / 1.10 + 8 / Math.pow(1.10, 2) + 108 / Math.pow(1.10, 3);
        double at6  = 8 / 1.06 + 8 / Math.pow(1.06, 2) + 108 / Math.pow(1.06, 3);
        assertEquals(at10, BondPricer.price(WARMUP, d(2025,1,15), 0.10).cleanPrice(), 1e-9);
        assertEquals(at6,  BondPricer.price(WARMUP, d(2025,1,15), 0.06).cleanPrice(), 1e-9);
    }

    @Test void parBondPricesAtParOnCouponDate() {
        PriceResult r = BondPricer.price(WARMUP, d(2026,1,15), 0.08);
        assertEquals(100.0, r.cleanPrice(), EPS);
        assertEquals(0.0, r.accruedInterest(), EPS);    // settling on a coupon date: no accrued interest
    }

    @Test void midPeriodAccruedAndFractionalDiscounting() {
        PriceResult r = BondPricer.price(WARMUP, d(2025,7,15), 0.10);
        assertEquals(100 * 0.08 * 181 / 365.0, r.accruedInterest(), EPS);
        double w = 184 / 365.0;
        double expected = 8 / Math.pow(1.1, w) + 8 / Math.pow(1.1, w + 1) + 108 / Math.pow(1.1, w + 2);
        assertEquals(expected, r.dirtyPrice(), EPS);
    }

    @Test void invariants() {
        Bond b = new Bond("I", 100, 0.075, 2, d(2025,3,10), d(2032,9,10), DayCountConvention.THIRTY_360_US);
        LocalDate s = d(2027,5,20);
        double prevPrice = Double.MAX_VALUE;
        for (double y = 0.0; y <= 0.20; y += 0.005) {
            PriceResult r = BondPricer.price(b, s, y);
            assertEquals(r.dirtyPrice(), r.cleanPrice() + r.accruedInterest(), EPS);  // dirty = clean + accrued
            assertTrue(r.accruedInterest() >= 0 && r.accruedInterest() <= b.couponAmount() + EPS);
            assertTrue(r.cleanPrice() < prevPrice, "price must fall as yield rises");
            prevPrice = r.cleanPrice();
        }
    }

    @Test void rejectsBadInputs() {
        assertThrows(IllegalArgumentException.class, () -> BondPricer.price(WARMUP, d(2024,1,1), 0.05));  // before issue
        assertThrows(IllegalArgumentException.class, () -> BondPricer.price(WARMUP, d(2028,1,15), 0.05)); // at maturity
        assertThrows(IllegalArgumentException.class, () -> BondPricer.price(WARMUP, d(2026,1,1), Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> BondPricer.price(WARMUP, d(2026,1,1), -1.5));  // 1 + y/f <= 0
    }
}