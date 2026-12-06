package com.yubi.bond.schedule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.yubi.bond.Bond;

public final class ScheduleGenerator {

    private ScheduleGenerator() {
        // Utility class
    }

    public static List<LocalDate> couponDates(Bond bond) {
        return generateDatesWithRegularStart(bond).couponDates();
    }

    public static List<CashFlow> cashFlows(Bond bond) {
        ScheduleDates schedule = generateDatesWithRegularStart(bond);
        List<LocalDate> dates = schedule.couponDates();
        LocalDate regularStart = schedule.regularStart();

        double regularCoupon = (bond.faceValue() * bond.couponRate()) / bond.frequency();
        List<CashFlow> flows = new ArrayList<>(dates.size());

        for (int i = 0; i < dates.size(); i++) {
            LocalDate paymentDate = dates.get(i);
            double amount = regularCoupon;

            if (i == 0 && !regularStart.equals(bond.issueDate())) {
                long heldDays = ChronoUnit.DAYS.between(bond.issueDate(), paymentDate);
                long fullPeriodDays = ChronoUnit.DAYS.between(regularStart, paymentDate);
                amount = regularCoupon * ((double) heldDays / fullPeriodDays);
            }

            if (i == dates.size() - 1) {
                amount += bond.faceValue();
            }

            flows.add(new CashFlow(paymentDate, amount));
        }

        return List.copyOf(flows);
    }

    private static ScheduleDates generateDatesWithRegularStart(Bond bond) {
        LocalDate issueDate = bond.issueDate();
        LocalDate maturity = bond.maturityDate();
        int step = 12 / bond.frequency();

        boolean isEndOfMonth = maturity.equals(maturity.with(TemporalAdjusters.lastDayOfMonth()));

        List<LocalDate> dates = new ArrayList<>();
        LocalDate regularStart = null;
        long k = 0;

        while (true) {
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

        Collections.reverse(dates);
        return new ScheduleDates(List.copyOf(dates), regularStart);
    }

    private record ScheduleDates(List<LocalDate> couponDates, LocalDate regularStart) {
    }
}
