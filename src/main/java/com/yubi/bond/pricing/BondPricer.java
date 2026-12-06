package com.yubi.bond.pricing;

import java.time.LocalDate;
import java.util.List;

import com.yubi.bond.Bond;
import com.yubi.bond.daycount.DayCountConvention;
import com.yubi.bond.schedule.CashFlow;
import com.yubi.bond.schedule.ScheduleGenerator;

/**
 * Prices a bond from its yield: dirty price, clean price and accrued interest.
 * Uses ScheduleGenerator for the cash flows and the bond's DayCountConvention.
 * Called by YieldSolver, RiskCalculator, Main and Benchmark.
 */
public class BondPricer {

    // Returns the prices for a trade settling on `settlement` at an annual `yield`
    // compounded `frequency` times a year. Only cash flows strictly after settlement count.
    public static PriceResult price(Bond bond, LocalDate settlement, double yield) {
        if (settlement.isBefore(bond.issueDate()) || !settlement.isBefore(bond.maturityDate()))
            throw new IllegalArgumentException("Settlement must be in [issue, maturity)");
        int f = bond.frequency();
        if (!Double.isFinite(yield) || 1 + yield / f <= 0)
            throw new IllegalArgumentException("Invalid yield: " + yield);

        // Find the first payment the buyer receives
        List<CashFlow> flows = ScheduleGenerator.cashFlows(bond);
        int firstIdx = 0;
        while (!flows.get(firstIdx).date().isAfter(settlement)) firstIdx++;

        // Current coupon period: prev = when interest started accruing (issue date in the first period)
        LocalDate next = flows.get(firstIdx).date();
        LocalDate prev = firstIdx == 0 ? bond.issueDate() : flows.get(firstIdx - 1).date();
        DayCountConvention dc = bond.dayCount();

        // accrued = interest earned by the seller since prev
        // w = fraction of the current period still left (0 < w <= 1)
        double accrued = bond.faceValue() * bond.couponRate() * dc.yearFraction(prev, settlement);
        double w = dc.yearFraction(settlement, next) / dc.yearFraction(prev, next);

        // Discount each remaining payment: the k-th one is (w + k) periods away
        double dirty = 0.0;
        for (int k = 0; firstIdx + k < flows.size(); k++) {
            dirty += flows.get(firstIdx + k).amount() / Math.pow(1 + yield / f, w+k);
        }
        return new PriceResult(dirty, dirty - accrued, accrued);
    }
}
