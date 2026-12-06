package com.yubi.bond;

import org.junit.jupiter.api.Test;

import com.yubi.bond.daycount.DayCountConvention;

import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests Bond validation: valid term sheets are accepted, every invalid field (including NaN and same-day maturity) is rejected.
 */
class BondTest {
    private static final LocalDate ISSUE = LocalDate.of(2025, 1, 15);
    private static final LocalDate MAT   = LocalDate.of(2030, 1, 15);

    @Test void couponPerPeriodIsAnnualCouponDividedByFrequency() {
        Bond b = new Bond("B1", 100, 0.08, 2, ISSUE, MAT, DayCountConvention.ACT_365F);
        assertEquals(4.0, b.couponAmount(), 1e-12);
    }

    @Test void zeroCouponIsAllowed() {
        assertDoesNotThrow(() -> new Bond("Z1", 100, 0.0, 1, ISSUE, MAT, DayCountConvention.ACT_365F));
    }

    @Test void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", -100, 0.08, 2, ISSUE, MAT, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", 100, -0.01, 2, ISSUE, MAT, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", 100, 0.08, 3, ISSUE, MAT, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", 100, 0.08, 2, MAT, ISSUE, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond(" ", 100, 0.08, 2, ISSUE, MAT, DayCountConvention.ACT_365F));
    }

    @Test void rejectsSameDayMaturityAndNaN() {
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", 100, 0.08, 2, ISSUE, ISSUE, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", Double.NaN, 0.08, 2, ISSUE, MAT, DayCountConvention.ACT_365F));
        assertThrows(IllegalArgumentException.class, () -> new Bond("B", 100, Double.NaN, 2, ISSUE, MAT, DayCountConvention.ACT_365F));
    }

    @Test void rejectsNullDayCount() {
        assertThrows(IllegalArgumentException.class, () -> new Bond("Z1", 100, 0.0, 1, ISSUE, MAT, null));
    }
}
