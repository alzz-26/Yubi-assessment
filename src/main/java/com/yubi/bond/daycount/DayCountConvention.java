package com.yubi.bond.daycount;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

/**
 * Market rules for turning two dates into a fraction of a year.
 * Each constant carries its own formula, so adding a convention means adding one constant.
 * Used by BondPricer for accrued interest and for the fraction of the current coupon period.
 */
public enum DayCountConvention {

    // Actual days / 360 (money markets, T-bills)
    ACT_360 {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return days(start, end) / 360.0;
        }
    },
    // Actual days / 365, even in leap years (Indian corporate bonds)
    ACT_365F {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return days(start, end) / 365.0;
        }
    },
    // Every month = 30 days, year = 360; US end-of-month rule (Indian G-Secs, US corporates)
    THIRTY_360_US {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return thirty360(start, end, false);
        }
    },
    // Same as 30/360, but day 31 always becomes 30 (Eurobonds)
    THIRTY_E_360 {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return thirty360(start, end, true);
        }
    },
    // Splits the period at each 1 January: days in leap years / 366 + days in other years / 365
    ACT_ACT_ISDA {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            double total = 0.0;
            LocalDate cursor = start;                 // start of the piece being counted
            while (cursor.isBefore(end)) {
                // The piece ends at the next new year or at `end`, whichever comes first
                LocalDate nextJan1 = LocalDate.of(cursor.getYear() + 1, 1, 1);
                LocalDate pieceEnd = nextJan1.isBefore(end) ? nextJan1 : end;
                long days = ChronoUnit.DAYS.between(cursor, pieceEnd);
                int daysInYear = Year.isLeap(cursor.getYear()) ? 366 : 365;
                total += (double) days / daysInYear;
                cursor = pieceEnd;
            }
            return total;
        }
    };

    // Returns the fraction of a year between start and end (0 when the dates are equal).
    // Throws IllegalArgumentException if end is before start.
    public abstract double yearFraction(LocalDate start, LocalDate end);

    // Returns the actual number of calendar days between the dates
    static long days(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end);
    }

    // Rejects null dates and reversed ranges
    private static void check(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new IllegalArgumentException("Dates cannot be null");
        if (end.isBefore(start)) throw new IllegalArgumentException("End date before start date");
    }

    // Shared 30/360 formula. `euro` = true applies the Eurobond rule for day 31 of the end date.
    private static double thirty360(LocalDate start, LocalDate end, boolean euro) {
        int d1 = start.getDayOfMonth(), d2 = end.getDayOfMonth();
        if (d1 == 31) d1 = 30;
        if (d2 == 31 && (euro || d1 >= 30)) d2 = 30;   // US: only when the start day is 30 or 31
        return (360.0 * (end.getYear() - start.getYear())
              + 30.0 * (end.getMonthValue() - start.getMonthValue())
              + (d2 - d1)) / 360.0;
    }
}
