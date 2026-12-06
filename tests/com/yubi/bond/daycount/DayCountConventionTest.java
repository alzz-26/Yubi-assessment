package com.yubi.bond.daycount;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.time.LocalDate;
import static com.yubi.bond.daycount.DayCountConvention.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests each day-count formula against hand-worked dates, plus invariants run for every convention.
 */
class DayCountConventionTest {
    private static final double EPS = 1e-12;
    private static LocalDate d(int y, int m, int day) { return LocalDate.of(y, m, day); }

    @Test void halfYearAcrossConventions() {          // 181 actual days
        assertEquals(0.5, THIRTY_360_US.yearFraction(d(2025,1,15), d(2025,7,15)), EPS);
        assertEquals(181 / 360.0, ACT_360.yearFraction(d(2025,1,15), d(2025,7,15)), EPS);
        assertEquals(181 / 365.0, ACT_365F.yearFraction(d(2025,1,15), d(2025,7,15)), EPS);
    }

    @Test void thirty360UsVsEuroDifferOnDay31() {
        // D1=15 (<30): US keeps D2=31, Euro caps it to 30
        assertEquals(76 / 360.0, THIRTY_360_US.yearFraction(d(2025,1,15), d(2025,3,31)), EPS);
        assertEquals(75 / 360.0, THIRTY_E_360.yearFraction(d(2025,1,15), d(2025,3,31)), EPS);
        // D1=31 → 30, so D2=31 → 30 in both
        assertEquals(60 / 360.0, THIRTY_360_US.yearFraction(d(2025,1,31), d(2025,3,31)), EPS);
    }

    @Test void actActIsdaSplitsAcrossLeapYear() {
        // 2023-07-01 → 2024-01-01: 184 days in a 365-day year; 2024-01-01 → 2024-07-01: 182 days in a 366-day year
        assertEquals(184 / 365.0 + 182 / 366.0, ACT_ACT_ISDA.yearFraction(d(2023,7,1), d(2024,7,1)), EPS);
    }

    @ParameterizedTest @EnumSource(DayCountConvention.class)
    void invariants(DayCountConvention dc) {
        LocalDate a = d(2024,2,10), b = d(2025,5,20);
        assertEquals(0.0, dc.yearFraction(a, a), EPS);                 // same day → 0
        assertTrue(dc.yearFraction(a, b) > 0);                          // forward → positive
        assertThrows(IllegalArgumentException.class, () -> dc.yearFraction(b, a)); // reversed → reject
    }
}