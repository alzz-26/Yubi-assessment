package com.yubi.bond.schedule;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the payment schedule: regular coupons, end-of-month rule, no date drift, short-stub proration, zero coupon.
 */
class ScheduleGeneratorTest {
    private static final double EPS = 1e-9;
    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }
    private static Bond bond(double coupon, int freq, LocalDate issue, LocalDate mat) {
        return new Bond("T", 100, coupon, freq, issue, mat, DayCountConvention.ACT_365F);
    }

    @Test void regularSemiAnnual() {
        List<CashFlow> cf = ScheduleGenerator.cashFlows(bond(0.08, 2, d(2025,1,15), d(2027,1,15)));
        assertEquals(List.of(d(2025,7,15), d(2026,1,15), d(2026,7,15), d(2027,1,15)),
                     cf.stream().map(CashFlow::date).toList());
        assertEquals(4.0,   cf.get(0).amount(), EPS);
        assertEquals(104.0, cf.get(3).amount(), EPS);   // last coupon + face value
    }

    @Test void endOfMonthRuleKeepsMonthEnds() {
        List<LocalDate> dates = ScheduleGenerator.couponDates(bond(0.08, 2, d(2024,12,31), d(2026,12,31)));
        assertEquals(List.of(d(2025,6,30), d(2025,12,31), d(2026,6,30), d(2026,12,31)), dates);
    }

    @Test void noDateDriftOverManyPeriods() {
        List<LocalDate> dates = ScheduleGenerator.couponDates(bond(0.08, 2, d(2024,3,31), d(2027,3,31)));
        assertEquals(6, dates.size());
        dates.stream().filter(x -> x.getMonthValue() == 3)
             .forEach(x -> assertEquals(31, x.getDayOfMonth(), "drifted: " + x));
    }

    @Test void shortFirstStubIsProrated() {
        List<CashFlow> cf = ScheduleGenerator.cashFlows(bond(0.08, 2, d(2025,3,15), d(2027,1,15)));
        assertEquals(d(2025,7,15), cf.get(0).date());
        assertEquals(4.0 * 122 / 181, cf.get(0).amount(), EPS);   // held 122 of 181 days
        assertEquals(4.0, cf.get(1).amount(), EPS);                // later coupons are full
    }

    @Test void zeroCouponPaysOnlyFaceAtMaturity() {
        List<CashFlow> cf = ScheduleGenerator.cashFlows(bond(0.0, 1, d(2025,1,15), d(2030,1,15)));
        assertEquals(100.0, cf.get(cf.size() - 1).amount(), EPS);
        assertEquals(100.0, cf.stream().mapToDouble(CashFlow::amount).sum(), EPS);
    }

    @Test void invariantsDatesIncreaseAndTotalsAddUp() {
        Bond b = bond(0.075, 4, d(2025,2,10), d(2031,11,10));
        List<CashFlow> cf = ScheduleGenerator.cashFlows(b);
        for (int i = 1; i < cf.size(); i++)
            assertTrue(cf.get(i).date().isAfter(cf.get(i - 1).date()), "dates must strictly increase");
        assertEquals(b.maturityDate(), cf.get(cf.size() - 1).date());
        double total = cf.stream().mapToDouble(CashFlow::amount).sum();
        double coupons = total - b.faceValue();
        assertTrue(coupons > 0 && coupons <= b.couponAmount() * cf.size() + EPS,
                   "coupons can't exceed full coupon on every date");
    }
}