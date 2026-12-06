package com.yubi.bond.schedule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.yubi.bond.Bond;

/**
 * Builds a bond's payment schedule: coupon dates and cash-flow amounts.
 * Dates are generated backward from maturity, so an odd first period (a stub) lands at the start.
 * Called by BondPricer.
 */
public final class ScheduleGenerator {

    // Static helpers only; never instantiated
    private ScheduleGenerator() {
    }

    // Returns the coupon dates after the issue date, in ascending order; the last one is maturity
    public static List<LocalDate> couponDates(Bond bond) {
        return generateDatesWithRegularStart(bond).couponDates();
    }

    // Returns every payment with its amount. The first coupon is prorated if it is a short stub;
    // the last payment includes the face value.
    public static List<CashFlow> cashFlows(Bond bond) {
        ScheduleDates schedule = generateDatesWithRegularStart(bond);
        List<LocalDate> dates = schedule.couponDates();
        LocalDate regularStart = schedule.regularStart();

        double regularCoupon = (bond.faceValue() * bond.couponRate()) / bond.frequency();
        List<CashFlow> flows = new ArrayList<>(dates.size());

        for (int i = 0; i < dates.size(); i++) {
            LocalDate paymentDate = dates.get(i);
            double amount = regularCoupon;

            // Short first stub: pay only for the days the bond existed in that period
            if (i == 0 && !regularStart.equals(bond.issueDate())) {
                long heldDays = ChronoUnit.DAYS.between(bond.issueDate(), paymentDate);
                long fullPeriodDays = ChronoUnit.DAYS.between(regularStart, paymentDate);
                amount = regularCoupon * ((double) heldDays / fullPeriodDays);
            }

            // Maturity: the face value is repaid along with the last coupon
            if (i == dates.size() - 1) {
                amount += bond.faceValue();
            }

            flows.add(new CashFlow(paymentDate, amount));
        }

        return List.copyOf(flows);
    }

    // Walks backward from maturity in steps of (12 / frequency) months.
    // Returns the coupon dates plus regularStart: the first regular date on or before the issue
    // date, i.e. where the first period would have started (needed to prorate a stub).
    private static ScheduleDates generateDatesWithRegularStart(Bond bond) {
        LocalDate issueDate = bond.issueDate();
        LocalDate maturity = bond.maturityDate();
        int step = 12 / bond.frequency();                       // months between coupons

        // End-of-month rule: if maturity is a month end, every coupon date is a month end
        boolean isEndOfMonth = maturity.equals(maturity.with(TemporalAdjusters.lastDayOfMonth()));

        List<LocalDate> dates = new ArrayList<>();
        LocalDate regularStart = null;
        long k = 0;                                             // number of periods back from maturity

        while (true) {
            // Always counted from maturity, never from the previous date, to avoid drift
            // (31 Mar -> 30 Sep -> 30 Mar would lose a day)
            LocalDate candidate = maturity.minusMonths(k * step);
            if (isEndOfMonth) {
                candidate = candidate.with(TemporalAdjusters.lastDayOfMonth());
            }

            if (!candidate.isAfter(issueDate)) {
                regularStart = candidate;
                break;
            }

            dates.add(candidate);
            k++;
        }

        Collections.reverse(dates);                             // collected newest first
        return new ScheduleDates(List.copyOf(dates), regularStart);
    }

    // Two values returned together by generateDatesWithRegularStart
    private record ScheduleDates(List<LocalDate> couponDates, LocalDate regularStart) {
    }
}
