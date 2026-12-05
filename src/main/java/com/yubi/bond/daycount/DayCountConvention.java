package com.yubi.bond.daycount;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

public enum DayCountConvention {

    ACT_360 {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return days(start, end) / 360.0;                       // real days
        }
    },
    ACT_365F {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return days(start, end) / 365.0;
        }
    },
    THIRTY_360_US {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return thirty360(start, end, false);        // true or false: is this the Euro rule?
        }
    },
    THIRTY_E_360 {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            return thirty360(start, end, true);
        }
    },
    ACT_ACT_ISDA {
        @Override public double yearFraction(LocalDate start, LocalDate end) {
            check(start, end);
            double total = 0.0;
            LocalDate cursor = start;
            while (cursor.isBefore(end)) {
                LocalDate nextJan1 = LocalDate.of(cursor.getYear() + 1, 1, 1);
                LocalDate pieceEnd = nextJan1.isBefore(end) ? nextJan1 : end;   // stop at whichever comes first
                long days = ChronoUnit.DAYS.between(cursor, pieceEnd);
                int daysInYear = Year.isLeap(cursor.getYear()) ? 366 : 365;
                total += (double) days / daysInYear;
                cursor = pieceEnd;                                              // move to the next piece
            }
            return total;
        }
    };

    public abstract double yearFraction(LocalDate start, LocalDate end);

    static long days(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end);
    }

    private static void check(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new IllegalArgumentException("Dates cannot be null");
        if (end.isBefore(start)) throw new IllegalArgumentException("End date before start date");
    }

    private static double thirty360(LocalDate start, LocalDate end, boolean euro) {
        int d1 = start.getDayOfMonth(), d2 = end.getDayOfMonth();
        if (d1 == 31) d1 = 30;
        if (d2 == 31 && (euro || d1 >= 30)) d2 = 30;        // US rule: only when d1 >= 30
        return (360.0 * (end.getYear() - start.getYear())
              + 30.0 * (end.getMonthValue() - start.getMonthValue())
              + (d2 - d1)) / 360.0;
    }
}